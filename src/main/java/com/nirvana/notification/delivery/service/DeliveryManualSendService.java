package com.nirvana.notification.delivery.service;

import java.util.UUID;

import org.springframework.mail.MailException;
import org.springframework.stereotype.Service;

import com.nirvana.notification.common.enums.NotificationChannel;
import com.nirvana.notification.common.exception.BusinessException;
import com.nirvana.notification.common.privacy.EmailMasker;
import com.nirvana.notification.common.time.UtcDateTimes;
import com.nirvana.notification.delivery.dto.request.ManualSendRequest;
import com.nirvana.notification.delivery.dto.response.DeliveryResponse;
import com.nirvana.notification.delivery.entity.DeliveryStatus;
import com.nirvana.notification.delivery.entity.NotificationDelivery;
import com.nirvana.notification.delivery.exception.DeliveryErrorCode;
import com.nirvana.notification.delivery.repository.NotificationDeliveryRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

// 관리자 메일 수동 발송 (#34): 실패한 메일을 관리자가 내용을 쓰거나 고쳐서 한 번 더 보낸다
// 원래 건을 되살리는 재발송이 아니라 새 메일이다. 결과는 새 이력 행으로 남기고, 주소는 마스킹하며 본문은 저장하지 않는다
// SMTP 대기(최대 5초) 동안 DB 트랜잭션을 잡지 않으려고 @Transactional 을 두지 않는다 (#5 와 같은 이유)
// [논의 필요] (팀) 이력에 보낸 관리자 칸이 없어 로그로만 남긴다. 칸이 필요하면 DDL 변경
@Slf4j
@Service
@RequiredArgsConstructor
public class DeliveryManualSendService {

	// 템플릿 없이 관리자가 쓴 메일을 가리키는 알림 종류
	static final String MANUAL_TYPE_CODE = "ADMIN_MANUAL_EMAIL";

	private final EmailSender emailSender;
	private final NotificationDeliveryRepository deliveryRepository;

	public DeliveryResponse send(ManualSendRequest request, UUID adminUuid) {
		NotificationDelivery delivery = sendEmail(request);
		saveHistory(delivery);
		log.info("Manual email sent by admin. adminUuid={} deliveryUuid={} status={}",
			adminUuid, delivery.getUuid(), delivery.getStatus());

		if (delivery.getStatus() == DeliveryStatus.FAILED) {
			throw new BusinessException(DeliveryErrorCode.EMAIL_DELIVERY_FAILED);
		}
		return DeliveryResponse.from(delivery);
	}

	private NotificationDelivery sendEmail(ManualSendRequest request) {
		try {
			emailSender.send(request.address(), request.subject(), request.content());
			return newDelivery(request, DeliveryStatus.SUCCESS, null);
		} catch (MailException e) {
			// 예외 메시지에 받는 주소가 들어갈 수 있어 종류만 남긴다
			String reason = e.getClass().getSimpleName();
			log.warn("Manual email delivery failed. reason={}", reason);
			return newDelivery(request, DeliveryStatus.FAILED, reason);
		}
	}

	private NotificationDelivery newDelivery(ManualSendRequest request, DeliveryStatus status, String failureReason) {
		return NotificationDelivery.builder()
			.typeCode(MANUAL_TYPE_CODE)
			.maskedAddress(EmailMasker.mask(request.address()))
			.channel(NotificationChannel.EMAIL)
			.status(status)
			.failureReason(failureReason)
			.sentAt(status == DeliveryStatus.SUCCESS ? UtcDateTimes.now() : null)
			.build();
	}

	// 메일은 이미 나갔으므로 이력 저장이 실패해도 발송 결과는 그대로 돌려준다
	private void saveHistory(NotificationDelivery delivery) {
		try {
			deliveryRepository.save(delivery);
		} catch (RuntimeException e) {
			log.error("Failed to save delivery history. deliveryUuid={} status={}",
				delivery.getUuid(), delivery.getStatus(), e);
		}
	}
}
