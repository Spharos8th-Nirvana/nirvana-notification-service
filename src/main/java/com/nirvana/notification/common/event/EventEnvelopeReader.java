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
		if (EventPayload.isBlank(envelope.eventId()) || EventPayload.isBlank(envelope.eventType())
			|| envelope.schemaVersion() == null || envelope.payload() == null || envelope.payload().isNull()) {
			throw new InvalidEventException("Envelope is missing required fields");
		}
		return envelope;
	}

	// 봉투의 버전을 확인하고 payload 를 읽어 필수 값까지 확인한다. 소비자가 한 줄로 쓰게 묶었다
	public <T extends EventPayload> T readValidPayload(EventEnvelope envelope, int schemaVersion,
		Class<T> payloadType) {
		validateSchemaVersion(envelope, schemaVersion);
		T payload = readPayload(envelope, payloadType);
		payload.validate();
		return payload;
	}

	// 아는 버전만 처리한다. 모르는 버전은 해석할 수 없으니 형식 오류(DLT)
	public void validateSchemaVersion(EventEnvelope envelope, int schemaVersion) {
		if (envelope.schemaVersion() != schemaVersion) {
			throw new InvalidEventException("Unknown schemaVersion " + envelope.schemaVersion());
		}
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
}
