package com.nirvana.notification.notification.consumer;

import java.util.Optional;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.nirvana.notification.common.event.EventEnvelope;
import com.nirvana.notification.common.event.EventEnvelopeReader;
import com.nirvana.notification.notification.dto.event.NotificationEvent;
import com.nirvana.notification.notification.dto.event.PaymentNotificationPayload;
import com.nirvana.notification.notification.dto.event.PaymentNotificationType;
import com.nirvana.notification.notification.service.NotificationCommandService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

// 결제·환불 이벤트(8~12)로 이용자 알림을 만든다 (그룹 notification-payment 하나가 토픽 5개를 구독)
// 토픽·봉투·payload 는 협의가 끝난 팀 통합본 4.3 기준이다. 발행 쪽도 같은 문서로 맞춘다 (12/09 확인)
@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentNotificationConsumer {

	private final EventEnvelopeReader envelopeReader;
	private final NotificationCommandService notificationCommandService;

	// 메시지 한 건을 읽어 결제한 회원에게 알림을 만든다. 모르는 eventType 은 무시하고 커밋한다
	@KafkaListener(topics = {
		"${notification.kafka.payment.virtual-account-issued-topic}",
		"${notification.kafka.payment.deposit-due-soon-topic}",
		"${notification.kafka.payment.refund-account-requested-topic}",
		"${notification.kafka.payment.refund-succeeded-topic}",
		"${notification.kafka.payment.refund-failed-topic}"},
		groupId = "${notification.kafka.payment.group-id}")
	public void receive(ConsumerRecord<String, String> record) {
		EventEnvelope envelope = envelopeReader.readEnvelope(record.value());
		Optional<PaymentNotificationType> type = PaymentNotificationType.fromEventType(envelope.eventType());
		if (type.isEmpty()) {
			log.debug("Unhandled event type ignored. eventType={}", envelope.eventType());
			return;
		}
		envelopeReader.validateSchemaVersion(envelope, NotificationEvent.SCHEMA_VERSION);
		PaymentNotificationPayload payload = envelopeReader
			.readPayload(envelope, PaymentNotificationPayload.class)
			.withType(type.get());
		payload.validate();
		notificationCommandService.notifyUser(envelope, payload.userUuid(), payload.toContent());
	}
}
