package com.nirvana.notification.setting.consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.nirvana.notification.common.event.EventEnvelope;
import com.nirvana.notification.common.event.EventEnvelopeReader;
import com.nirvana.notification.common.event.InvalidEventException;
import com.nirvana.notification.setting.dto.event.MarketingConsentChangedPayload;
import com.nirvana.notification.setting.service.MarketingConsentReplicaCommandService;

import tools.jackson.databind.json.JsonMapper;

class MarketingConsentConsumerTest {

	private static final String TOPIC = "nirvana.auth.marketing-consent-changed";
	private static final String MESSAGE = """
		{"eventId":"0b9f2a3e-1111-4222-8333-444455556666","eventType":"MarketingConsentChanged",
		 "schemaVersion":1,"occurredAt":"2026-12-08T01:00:00Z","producer":"auth-service","traceparent":null,
		 "payload":{"userUuid":"u-1","emailAllowed":true,"smsAllowed":false,"sourceVersion":3}}
		""";

	private final MarketingConsentReplicaCommandService service = mock(MarketingConsentReplicaCommandService.class);
	private final MarketingConsentConsumer consumer =
		new MarketingConsentConsumer(new EventEnvelopeReader(JsonMapper.builder().build()), service);

	@Test
	void receive_동의_변경_이벤트를_사본_갱신에_넘긴다() {
		consumer.receive(record(MESSAGE));

		ArgumentCaptor<MarketingConsentChangedPayload> captor =
			ArgumentCaptor.forClass(MarketingConsentChangedPayload.class);
		then(service).should().applyConsentChange(any(EventEnvelope.class), captor.capture());
		assertThat(captor.getValue())
			.isEqualTo(new MarketingConsentChangedPayload("u-1", true, false, 3L));
	}

	@Test
	void receive_다른_종류의_이벤트는_무시한다() {
		consumer.receive(record(MESSAGE.replace("MarketingConsentChanged", "OtherEvent")));

		then(service).should(never()).applyConsentChange(any(), any());
	}

	@Test
	void receive_모르는_schemaVersion이면_형식오류() {
		assertThatThrownBy(() -> consumer.receive(record(MESSAGE.replace("\"schemaVersion\":1", "\"schemaVersion\":2"))))
			.isInstanceOf(InvalidEventException.class);
		then(service).should(never()).applyConsentChange(any(), any());
	}

	@Test
	void receive_payload에_필수값이_없으면_형식오류() {
		assertThatThrownBy(() -> consumer.receive(record(MESSAGE.replace(",\"sourceVersion\":3", ""))))
			.isInstanceOf(InvalidEventException.class);
		then(service).should(never()).applyConsentChange(any(), any());
	}

	private ConsumerRecord<String, String> record(String value) {
		return new ConsumerRecord<>(TOPIC, 0, 0L, "u-1", value);
	}
}
