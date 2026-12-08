package com.nirvana.notification.common.event;

import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

// Kafka 메시지(문자열)를 공통 봉투와 이벤트별 payload 로 바꾼다
// 형식이 잘못되면 InvalidEventException 을 던져 DLT 로 보낸다
@Component
@RequiredArgsConstructor
public class EventEnvelopeReader {

	private final ObjectMapper objectMapper;

	// 메시지를 봉투로 읽는다. 중복 처리·분기에 꼭 필요한 eventId·eventType·schemaVersion·payload 가 없으면 형식 오류
	public EventEnvelope readEnvelope(String message) {
		EventEnvelope envelope = parse(message);
		if (isBlank(envelope.eventId()) || isBlank(envelope.eventType()) || envelope.schemaVersion() == null
			|| envelope.payload() == null || envelope.payload().isNull()) {
			throw new InvalidEventException("Envelope is missing required fields");
		}
		return envelope;
	}

	// 봉투의 payload 를 이벤트별 타입으로 바꾼다
	public <T> T readPayload(EventEnvelope envelope, Class<T> payloadType) {
		try {
			return objectMapper.treeToValue(envelope.payload(), payloadType);
		} catch (JacksonException e) {
			throw new InvalidEventException("Payload is not " + payloadType.getSimpleName());
		}
	}

	// JSON 이 아니면 형식 오류로 바꾼다
	private EventEnvelope parse(String message) {
		if (message == null) {
			throw new InvalidEventException("Message is empty");
		}
		try {
			return objectMapper.readValue(message, EventEnvelope.class);
		} catch (JacksonException e) {
			throw new InvalidEventException("Message is not an event envelope");
		}
	}

	// 값이 없거나 빈칸인지 확인한다
	private boolean isBlank(String value) {
		return value == null || value.isBlank();
	}
}
