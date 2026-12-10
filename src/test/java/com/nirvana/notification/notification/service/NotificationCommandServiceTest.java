package com.nirvana.notification.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.dao.DuplicateKeyException;

import com.nirvana.notification.common.enums.NotificationChannel;
import com.nirvana.notification.common.event.EventDeduplicator;
import com.nirvana.notification.common.event.EventEnvelope;
import com.nirvana.notification.delivery.service.DeliveryHistoryRecorder;
import com.nirvana.notification.notification.client.TempleOperatorClient;
import com.nirvana.notification.notification.dto.NotificationContent;
import com.nirvana.notification.notification.entity.Notification;
import com.nirvana.notification.notification.entity.NotificationTargetType;
import com.nirvana.notification.notification.repository.NotificationRepository;
import com.nirvana.notification.setting.service.ReceivePolicy;
import com.nirvana.notification.template.entity.NotificationTemplate;
import com.nirvana.notification.template.service.TemplateReader;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class NotificationCommandServiceTest {

	private static final String TYPE = "BOOKING_CANCELED_USER";
	private static final NotificationContent CONTENT = new NotificationContent(TYPE,
		Map.of("refundAmount", "65,000"), NotificationTargetType.BOOKING, "booking-1");

	@Mock
	private EventDeduplicator eventDeduplicator;
	@Mock
	private TemplateReader templateReader;
	@Mock
	private TempleOperatorClient templeOperatorClient;
	@Mock
	private NotificationRepository notificationRepository;
	@Mock
	private ReceivePolicy receivePolicy;
	@Mock
	private DeliveryHistoryRecorder deliveryHistoryRecorder;
	@InjectMocks
	private NotificationCommandService service;

	// processedEvents 의 INSERT IGNORE 처럼, 처음 본 eventId 만 true
	private final Set<String> processedEventIds = new HashSet<>();

	@BeforeEach
	void setUp() {
		given(eventDeduplicator.markFirstProcessing(any()))
			.willAnswer(invocation -> processedEventIds.add(invocation.<EventEnvelope>getArgument(0).eventId()));
		given(templateReader.findActiveTemplate(TYPE, NotificationChannel.IN_APP))
			.willReturn(Optional.of(template("예약이 취소되었습니다. 환불 {{refundAmount}}원")));
		given(receivePolicy.isReceivable(any(), any(), any())).willReturn(true);
	}

	@Test
	void notifyUser_수신_설정을_꺼_둔_이용자는_알림을_만들지_않고_SKIPPED_로_남긴다() {
		given(receivePolicy.isReceivable("user-1", TYPE, NotificationChannel.IN_APP)).willReturn(false);

		service.notifyUser(envelope("e-1"), "user-1", CONTENT);

		then(notificationRepository).should(never()).insert(any(Notification.class));
		then(deliveryHistoryRecorder).should().recordSkipped("user-1", TYPE, NotificationChannel.IN_APP,
			DeliveryHistoryRecorder.RECEIVE_DISABLED);
	}

	@Test
	void notifyTempleOperators_수신_설정과_상관없이_운영자_알림을_만든다() {
		given(receivePolicy.isReceivable(any(), any(), any())).willReturn(false);
		given(templeOperatorClient.listOperatorUuids("temple-1")).willReturn(List.of("op-1"));

		service.notifyTempleOperators(envelope("e-1"), "temple-1", CONTENT);

		captureInserted(1);
		then(deliveryHistoryRecorder).should(never()).recordSkipped(any(), any(), any(), any());
	}

	@Test
	void notifyUser_템플릿에_값을_넣어_알림을_저장한다() {
		service.notifyUser(envelope("e-1"), "user-1", CONTENT);

		Notification saved = captureInserted(1).getFirst();
		assertThat(saved.getReceiverUuid()).isEqualTo("user-1");
		assertThat(saved.getContent()).isEqualTo("예약이 취소되었습니다. 환불 65,000원");
		assertThat(saved.getTargetType()).isEqualTo(NotificationTargetType.BOOKING);
		assertThat(saved.getTargetUuid()).isEqualTo("booking-1");
		assertThat(saved.getReadAt()).isNull();
		then(deliveryHistoryRecorder).should().recordSuccess(saved.getUuid(), "user-1", TYPE, NotificationChannel.IN_APP);
	}

	@Test
	void notifyUser_같은_eventId를_두번_받아도_알림은_하나() {
		service.notifyUser(envelope("e-1"), "user-1", CONTENT);
		service.notifyUser(envelope("e-1"), "user-1", CONTENT);

		captureInserted(1);
	}

	@Test
	void notifyUser_이미_저장된_알림이면_오류없이_넘어간다() {
		willThrow(new DuplicateKeyException("dup")).given(notificationRepository).insert(any(Notification.class));

		service.notifyUser(envelope("e-1"), "user-1", CONTENT);

		captureInserted(1);
		then(deliveryHistoryRecorder).should(never()).recordSuccess(any(), any(), any(), any());
	}

	@Test
	void notifyUser_템플릿이_없으면_알림을_만들지_않는다() {
		given(templateReader.findActiveTemplate(TYPE, NotificationChannel.IN_APP)).willReturn(Optional.empty());

		service.notifyUser(envelope("e-1"), "user-1", CONTENT);

		then(notificationRepository).should(never()).insert(any(Notification.class));
	}

	@Test
	void notifyUser_템플릿_변수에_넣을_값이_없으면_알림을_만들지_않는다() {
		given(templateReader.findActiveTemplate(TYPE, NotificationChannel.IN_APP))
			.willReturn(Optional.of(template("입실일 {{checkInDate}}")));

		service.notifyUser(envelope("e-1"), "user-1", CONTENT);

		then(notificationRepository).should(never()).insert(any(Notification.class));
	}

	@Test
	void notifyTempleOperators_운영자마다_알림을_하나씩_저장한다() {
		given(templeOperatorClient.listOperatorUuids("temple-1")).willReturn(List.of("op-1", "op-2"));

		service.notifyTempleOperators(envelope("e-1"), "temple-1", CONTENT);

		assertThat(captureInserted(2)).extracting(Notification::getReceiverUuid).containsExactly("op-1", "op-2");
	}

	@Test
	void notifyTempleOperators_이미_처리한_이벤트면_운영자를_조회하지_않는다() {
		processedEventIds.add("e-1");

		service.notifyTempleOperators(envelope("e-1"), "temple-1", CONTENT);

		then(templeOperatorClient).should(never()).listOperatorUuids(any());
	}

	private List<Notification> captureInserted(int count) {
		ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
		then(notificationRepository).should(times(count)).insert(captor.capture());
		return captor.getAllValues();
	}

	private NotificationTemplate template(String content) {
		return NotificationTemplate.builder()
			.typeCode(TYPE)
			.channel(NotificationChannel.IN_APP)
			.title("예약 취소")
			.content(content)
			.active(true)
			.createdBy("admin-1")
			.build();
	}

	private EventEnvelope envelope(String eventId) {
		return new EventEnvelope(eventId, "BookingCanceled", 1, null, "booking-payment-service", null, null);
	}
}
