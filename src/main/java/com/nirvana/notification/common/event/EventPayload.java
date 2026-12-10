package com.nirvana.notification.common.event;

// 이벤트별 payload 가 지킬 약속. 처리에 꼭 필요한 값이 빠지면 형식 오류(DLT)로 보낸다
public interface EventPayload {

	// 필수 값이 모두 있는지 확인한다. 없으면 InvalidEventException
	void validate();

	// 값이 없거나 빈칸인지 확인한다 (payload 들이 함께 쓰는 검사)
	static boolean isBlank(String value) {
		return value == null || value.isBlank();
	}
}
