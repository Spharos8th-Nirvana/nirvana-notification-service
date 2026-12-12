package com.nirvana.notification.notification.service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.Supplier;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.nirvana.notification.common.enums.NotificationChannel;
import com.nirvana.notification.common.event.EventDeduplicator;
import com.nirvana.notification.common.event.EventEnvelope;
import com.nirvana.notification.common.exception.BusinessException;
import com.nirvana.notification.delivery.service.DeliveryHistoryRecorder;
import com.nirvana.notification.notification.client.TempleOperatorClient;
import com.nirvana.notification.notification.dto.NotificationContent;
import com.nirvana.notification.notification.dto.event.ReceiverNotice;
import com.nirvana.notification.notification.dto.response.NotificationResponse;
import com.nirvana.notification.notification.dto.response.ReadAllResponse;
import com.nirvana.notification.notification.entity.Notification;
import com.nirvana.notification.notification.repository.NotificationRepository;
import com.nirvana.notification.setting.service.ReceivePolicy;
import com.nirvana.notification.template.entity.NotificationTemplate;
import com.nirvana.notification.template.service.TemplateReader;
import com.nirvana.notification.template.service.TemplateRenderer;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

// 이벤트로 앱 알림을 만들고(#7), 이용자가 읽음 처리한다(#8). 문구는 관리자가 등록한 IN_APP 템플릿을 쓴다 (#6)
// 중복: processedEvents 기록(MySQL 트랜잭션)과 알림 uuid 고정(Mongo)으로 두 번 막는다
// Mongo 저장이 실패하면 예외로 트랜잭션이 되돌려져 Kafka 가 다시 보낸다
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class NotificationCommandService {

	private final EventDeduplicator eventDeduplicator;
	private final TemplateReader templateReader;
	private final TempleOperatorClient templeOperatorClient;
	private final NotificationRepository notificationRepository;
	private final NotificationReader notificationReader;
	private final ReceivePolicy receivePolicy;
	private final DeliveryHistoryRecorder deliveryHistoryRecorder;

	// 내 알림 한 건을 읽음으로 바꾼다 (#8). 남의 알림이면 없는 것과 같은 예외
	public NotificationResponse readNotification(UUID receiverUuid, UUID notificationUuid) {
		Notification notification = notificationReader.getMyNotification(receiverUuid, notificationUuid);
		notification.markRead(Instant.now());
		return NotificationResponse.from(notificationRepository.save(notification));
	}

	// 내 안 읽은 알림을 모두 읽음으로 바꾼다 (#8)
	public ReadAllResponse readAllNotifications(UUID receiverUuid) {
		return ReadAllResponse.of(notificationRepository.markAllRead(receiverUuid.toString(), Instant.now()));
	}

	// 이용자 한 명에게 알림을 만든다 (예약·결제 이벤트)
	// 이용자가 수신 설정을 꺼 둔 알림은 만들지 않고 이력에 SKIPPED 로 남긴다 (#10)
	public void notifyUser(EventEnvelope envelope, String userUuid, NotificationContent content) {
		notifyReceivers(envelope, () -> List.of(userUuid), content,
			receiverUuid -> receivePolicy.isReceivable(receiverUuid, content.typeCode(), NotificationChannel.IN_APP));
	}

	// 사찰 운영자 모두에게 알림을 만든다 (사찰 상태 변경, 관리자 프로그램 중지)
	// 수신 설정은 이용자용이라 운영자 알림에는 적용하지 않는다
	public void notifyTempleOperators(EventEnvelope envelope, String templeUuid, NotificationContent content) {
		notifyReceivers(envelope, () -> templeOperatorClient.listOperatorUuids(templeUuid), content,
			receiverUuid -> true);
	}

	// 받는 사람마다 알림 내용이 다른 이벤트(댓글·답글)에 쓴다. 이벤트는 한 번만 처리하고 사람마다 알림을 만든다
	// 이용자는 수신 설정을 확인하고, 운영자는 확인하지 않는다
	public void notifyEach(EventEnvelope envelope, List<ReceiverNotice> notices) {
		if (!eventDeduplicator.markFirstProcessing(envelope)) {
			log.info("Duplicate event ignored. eventId={} eventType={}", envelope.eventId(), envelope.eventType());
			return;
		}
		for (ReceiverNotice notice : notices) {
			NotificationContent content = notice.content();
			Optional<RenderedText> text = renderText(content);
			if (text.isEmpty()) {
				continue;
			}
			if (!notice.operator()
				&& !receivePolicy.isReceivable(notice.receiverUuid(), content.typeCode(), NotificationChannel.IN_APP)) {
				skipByReceiveSetting(notice.receiverUuid(), content);
				continue;
			}
			insertIfAbsent(newNotification(envelope, notice.receiverUuid(), content, text.get()));
		}
	}

	// 처음 받은 이벤트만, 템플릿이 있을 때만, 받기로 한 사람마다 알림을 저장한다
	// 받는 사람 조회는 중복 확인 뒤에 한다 (이미 처리한 이벤트로 다른 서비스를 부르지 않게)
	private void notifyReceivers(EventEnvelope envelope, Supplier<List<String>> receivers,
		NotificationContent content, Predicate<String> receivable) {
		if (!eventDeduplicator.markFirstProcessing(envelope)) {
			log.info("Duplicate event ignored. eventId={} eventType={}", envelope.eventId(), envelope.eventType());
			return;
		}
		Optional<RenderedText> text = renderText(content);
		if (text.isEmpty()) {
			return;
		}
		for (String receiverUuid : receivers.get()) {
			if (!receivable.test(receiverUuid)) {
				skipByReceiveSetting(receiverUuid, content);
				continue;
			}
			insertIfAbsent(newNotification(envelope, receiverUuid, content, text.get()));
		}
	}

	// 수신 설정이 꺼져 있어 보내지 않았다는 기록을 남긴다. 받는 사람 uuid 는 로그에 쓰지 않는다
	private void skipByReceiveSetting(String receiverUuid, NotificationContent content) {
		log.info("In-app notification skipped: receive setting off. type={}", content.typeCode());
		deliveryHistoryRecorder.recordSkipped(receiverUuid, content.typeCode(), NotificationChannel.IN_APP,
			DeliveryHistoryRecorder.RECEIVE_DISABLED);
	}

	// 앱 알림 템플릿에 값을 넣어 제목·본문을 만든다. 템플릿이 없거나 변수가 맞지 않으면 비어 있다
	// 다시 받아도 결과가 같으므로 재시도하지 않고 처리 완료로 둔다 (#6 과 같은 기준: 템플릿 없으면 보내지 않음)
	private Optional<RenderedText> renderText(NotificationContent content) {
		Optional<NotificationTemplate> template =
			templateReader.findActiveTemplate(content.typeCode(), NotificationChannel.IN_APP);
		if (template.isEmpty()) {
			log.warn("In-app notification skipped: no active template. type={}", content.typeCode());
			return Optional.empty();
		}
		try {
			return Optional.of(new RenderedText(
				TemplateRenderer.render(template.get().getTitle(), content.variables()),
				TemplateRenderer.render(template.get().getContent(), content.variables())));
		} catch (BusinessException e) {
			log.warn("In-app notification skipped: template variable missing. type={}", content.typeCode());
			return Optional.empty();
		}
	}

	// 이벤트·받는 사람마다 하나인 알림 문서를 만든다
	private Notification newNotification(EventEnvelope envelope, String receiverUuid, NotificationContent content,
		RenderedText text) {
		return Notification.builder()
			.sourceEventId(envelope.eventId())
			.receiverUuid(receiverUuid)
			.typeCode(content.typeCode())
			.title(text.title())
			.content(text.body())
			.targetType(content.targetType())
			.targetUuid(content.targetUuid())
			.build();
	}

	// 이전 시도에서 이미 저장된 알림이면 그대로 둔다 (읽음 상태를 덮어쓰지 않게 insert 만 쓴다)
	private void insertIfAbsent(Notification notification) {
		try {
			notificationRepository.insert(notification);
		} catch (DuplicateKeyException e) {
			log.info("Notification already exists. notificationUuid={}", notification.getUuid());
			return;
		}
		// 새로 저장한 알림만 성공으로 남긴다. 재처리로 이미 있던 알림은 이력을 다시 만들지 않는다 (#9)
		deliveryHistoryRecorder.recordSuccess(notification.getUuid(), notification.getReceiverUuid(),
			notification.getTypeCode(), NotificationChannel.IN_APP);
	}

	// 템플릿에 값을 넣은 결과
	private record RenderedText(String title, String body) {
	}
}
