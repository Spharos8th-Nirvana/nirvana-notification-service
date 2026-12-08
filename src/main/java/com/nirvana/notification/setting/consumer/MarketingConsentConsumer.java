package com.nirvana.notification.setting.consumer;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.nirvana.notification.common.event.EventEnvelope;
import com.nirvana.notification.common.event.EventEnvelopeReader;
import com.nirvana.notification.common.event.InvalidEventException;
import com.nirvana.notification.setting.dto.event.MarketingConsentChangedPayload;
import com.nirvana.notification.setting.service.MarketingConsentReplicaCommandService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

// auth 의 마케팅 동의 변경 이벤트를 받는다 (토픽 nirvana.auth.marketing-consent-changed, 그룹 notification-marketing-consent)
// 처리 실패는 KafkaErrorHandlingConfig 규칙대로 재시도·DLT
@Slf4j
@Component
@RequiredArgsConstructor
public class MarketingConsentConsumer {

	private final EventEnvelopeReader envelopeReader;
	private final MarketingConsentReplicaCommandService replicaCommandService;

	// 메시지 한 건을 읽어 사본 갱신을 맡긴다. 같은 토픽의 다른 이벤트는 무시하고 커밋한다
	@KafkaListener(topics = "${notification.kafka.marketing-consent.topic}",
		groupId = "${notification.kafka.marketing-consent.group-id}")
	public void receive(ConsumerRecord<String, String> record) {
		EventEnvelope envelope = envelopeReader.readEnvelope(record.value());
		if (!MarketingConsentChangedPayload.EVENT_TYPE.equals(envelope.eventType())) {
			log.debug("Unhandled event type ignored. eventType={}", envelope.eventType());
			return;
		}
		validateSchemaVersion(envelope);
		MarketingConsentChangedPayload payload =
			envelopeReader.readPayload(envelope, MarketingConsentChangedPayload.class);
		payload.validate();
		replicaCommandService.applyConsentChange(envelope, payload);
	}

	// 아는 버전(1)만 처리한다. 모르는 버전은 해석할 수 없으니 형식 오류(DLT)
	private void validateSchemaVersion(EventEnvelope envelope) {
		if (envelope.schemaVersion() != MarketingConsentChangedPayload.SCHEMA_VERSION) {
			throw new InvalidEventException("Unknown schemaVersion " + envelope.schemaVersion());
		}
	}
}
