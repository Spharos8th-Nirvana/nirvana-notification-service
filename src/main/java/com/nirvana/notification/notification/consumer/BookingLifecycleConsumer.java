package com.nirvana.notification.notification.consumer;

import java.util.Map;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.nirvana.notification.common.event.EventEnvelope;
import com.nirvana.notification.common.event.EventEnvelopeReader;
import com.nirvana.notification.notification.dto.event.BookingCanceledPayload;
import com.nirvana.notification.notification.dto.event.BookingCompletedPayload;
import com.nirvana.notification.notification.dto.event.BookingConfirmedPayload;
import com.nirvana.notification.notification.dto.event.NotificationEvent;
import com.nirvana.notification.notification.dto.event.UserNotificationEvent;
import com.nirvana.notification.notification.service.NotificationCommandService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

// 예약 이벤트로 이용자 알림을 만든다 (토픽 booking-lifecycle, 그룹 notification-booking)
// 같은 토픽에 예약 생성·결제 관련 이벤트(13·15번)도 오므로 쓰는 세 가지 외에는 무시하고 커밋한다
@Slf4j
@Component
@RequiredArgsConstructor
public class BookingLifecycleConsumer {

	private static final Map<String, Class<? extends UserNotificationEvent>> PAYLOAD_TYPES = Map.of(
		BookingCanceledPayload.EVENT_TYPE, BookingCanceledPayload.class,
		BookingConfirmedPayload.EVENT_TYPE, BookingConfirmedPayload.class,
		BookingCompletedPayload.EVENT_TYPE, BookingCompletedPayload.class);

	private final EventEnvelopeReader envelopeReader;
	private final NotificationCommandService notificationCommandService;

	// 메시지 한 건을 읽어 예약 주인에게 알림을 만든다
	@KafkaListener(topics = "${notification.kafka.booking.topic}",
		groupId = "${notification.kafka.booking.group-id}")
	public void receive(ConsumerRecord<String, String> record) {
		EventEnvelope envelope = envelopeReader.readEnvelope(record.value());
		Class<? extends UserNotificationEvent> payloadType = PAYLOAD_TYPES.get(envelope.eventType());
		if (payloadType == null) {
			log.debug("Unhandled event type ignored. eventType={}", envelope.eventType());
			return;
		}
		UserNotificationEvent payload =
			envelopeReader.readValidPayload(envelope, NotificationEvent.SCHEMA_VERSION, payloadType);
		notificationCommandService.notifyUser(envelope, payload.userUuid(), payload.toContent());
	}
}
