package com.nirvana.notification.notification.consumer;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.nirvana.notification.common.event.EventEnvelope;
import com.nirvana.notification.common.event.EventEnvelopeReader;
import com.nirvana.notification.notification.dto.event.NotificationEvent;
import com.nirvana.notification.notification.dto.event.TempleStatusChangedPayload;
import com.nirvana.notification.notification.service.NotificationCommandService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

// 사찰 운영 상태 변경으로 운영자 알림을 만든다 (토픽 temple-status-changed, 그룹 notification-temple)
@Slf4j
@Component
@RequiredArgsConstructor
public class TempleStatusConsumer {

	private final EventEnvelopeReader envelopeReader;
	private final NotificationCommandService notificationCommandService;

	// 메시지 한 건을 읽어 그 사찰 운영자들에게 알림을 만든다
	@KafkaListener(topics = "${notification.kafka.temple.topic}",
		groupId = "${notification.kafka.temple.group-id}")
	public void receive(ConsumerRecord<String, String> record) {
		EventEnvelope envelope = envelopeReader.readEnvelope(record.value());
		if (!TempleStatusChangedPayload.EVENT_TYPE.equals(envelope.eventType())) {
			log.debug("Unhandled event type ignored. eventType={}", envelope.eventType());
			return;
		}
		TempleStatusChangedPayload payload = envelopeReader.readValidPayload(envelope,
			NotificationEvent.SCHEMA_VERSION, TempleStatusChangedPayload.class);
		notificationCommandService.notifyTempleOperators(envelope, payload.templeUuid(), payload.toContent());
	}
}
