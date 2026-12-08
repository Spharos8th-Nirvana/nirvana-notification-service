package com.nirvana.notification.common.event;

import java.time.Instant;

import tools.jackson.databind.JsonNode;

// 팀 공통 이벤트 봉투 (AUTH-102, 컨벤션 09). 이벤트별 값은 payload 안에만 있다
// traceparent 는 분산 추적을 도입하기 전까지 null 이다
public record EventEnvelope(
	String eventId,
	String eventType,
	Integer schemaVersion,
	Instant occurredAt,
	String producer,
	String traceparent,
	JsonNode payload
) {
}
