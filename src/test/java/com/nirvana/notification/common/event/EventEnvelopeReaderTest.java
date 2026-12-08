package com.nirvana.notification.common.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import tools.jackson.databind.json.JsonMapper;

class EventEnvelopeReaderTest {

	private static final String VALID = """
		{"eventId":"0b9f2a3e-1111-4222-8333-444455556666","eventType":"MarketingConsentChanged",
		 "schemaVersion":1,"occurredAt":"2026-12-08T01:00:00Z","producer":"auth-service","traceparent":null,
		 "payload":{"userUuid":"u-1","emailAllowed":true,"smsAllowed":false,"sourceVersion":3}}
		""";

	private final EventEnvelopeReader reader = new EventEnvelopeReader(JsonMapper.builder().build());

	@Test
	void readEnvelope_공통_봉투를_읽는다() {
		EventEnvelope envelope = reader.readEnvelope(VALID);

		assertThat(envelope.eventId()).isEqualTo("0b9f2a3e-1111-4222-8333-444455556666");
		assertThat(envelope.eventType()).isEqualTo("MarketingConsentChanged");
		assertThat(envelope.schemaVersion()).isEqualTo(1);
		assertThat(envelope.occurredAt()).isEqualTo(Instant.parse("2026-12-08T01:00:00Z"));
		assertThat(envelope.payload().get("sourceVersion").asLong()).isEqualTo(3);
	}

	@ParameterizedTest
	@ValueSource(strings = {
		"not-json",
		"{}",
		"{\"eventType\":\"X\",\"schemaVersion\":1,\"payload\":{}}",
		"{\"eventId\":\"e\",\"schemaVersion\":1,\"payload\":{}}",
		"{\"eventId\":\"e\",\"eventType\":\"X\",\"payload\":{}}",
		"{\"eventId\":\"e\",\"eventType\":\"X\",\"schemaVersion\":1,\"payload\":null}"
	})
	void readEnvelope_형식이_잘못되면_형식오류(String message) {
		assertThatThrownBy(() -> reader.readEnvelope(message)).isInstanceOf(InvalidEventException.class);
	}

	@Test
	void readEnvelope_빈_메시지면_형식오류() {
		assertThatThrownBy(() -> reader.readEnvelope(null)).isInstanceOf(InvalidEventException.class);
	}

	@Test
	void readPayload_타입이_맞지_않으면_형식오류() {
		EventEnvelope envelope = reader.readEnvelope(VALID.replace("\"sourceVersion\":3", "\"sourceVersion\":\"x\""));

		assertThatThrownBy(() -> reader.readPayload(envelope, SamplePayload.class))
			.isInstanceOf(InvalidEventException.class);
	}

	record SamplePayload(String userUuid, Long sourceVersion) {
	}
}
