package com.nirvana.notification.notification.consumer;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.nirvana.notification.common.event.EventEnvelope;
import com.nirvana.notification.common.event.EventEnvelopeReader;
import com.nirvana.notification.notification.dto.event.NotificationEvent;
import com.nirvana.notification.notification.dto.event.ProgramAdminSuspendedPayload;
import com.nirvana.notification.notification.service.NotificationCommandService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

// 관리자 프로그램 중지로 운영자 알림을 만든다 (토픽 program-admin-suspended, 그룹 notification-program)
@Slf4j
@Component
@RequiredArgsConstructor
public class ProgramSuspensionConsumer {

	private final EventEnvelopeReader envelopeReader;
	private final NotificationCommandService notificationCommandService;

	// 메시지 한 건을 읽어 프로그램이 속한 사찰의 운영자들에게 알림을 만든다
	@KafkaListener(topics = "${notification.kafka.program.topic}",
		groupId = "${notification.kafka.program.group-id}")
	public void receive(ConsumerRecord<String, String> record) {
		EventEnvelope envelope = envelopeReader.readEnvelope(record.value());
		if (!ProgramAdminSuspendedPayload.EVENT_TYPE.equals(envelope.eventType())) {
			log.debug("Unhandled event type ignored. eventType={}", envelope.eventType());
			return;
		}
		ProgramAdminSuspendedPayload payload = envelopeReader.readValidPayload(envelope,
			NotificationEvent.SCHEMA_VERSION, ProgramAdminSuspendedPayload.class);
		notificationCommandService.notifyTempleOperators(envelope, payload.templeUuid(), payload.toContent());
	}
}
