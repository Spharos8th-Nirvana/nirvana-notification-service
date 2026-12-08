package com.nirvana.notification.common.event;

// 형식이 잘못된 이벤트 (JSON 아님·필수 값 누락·모르는 schemaVersion)
// 다시 받아도 결과가 같으므로 재시도 없이 바로 DLT 로 보낸다 (Kafka 통합본 실패 처리)
public class InvalidEventException extends RuntimeException {

	// 무엇이 잘못됐는지 메시지로 남긴다. 개인정보(이메일 등)는 넣지 않는다
	public InvalidEventException(String message) {
		super(message);
	}
}
