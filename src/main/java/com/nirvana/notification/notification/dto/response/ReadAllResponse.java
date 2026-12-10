package com.nirvana.notification.notification.dto.response;

// 전체 읽음으로 이번에 바뀐 알림 수 (이미 읽은 알림은 세지 않는다)
public record ReadAllResponse(long updatedCount) {

	public static ReadAllResponse of(long updatedCount) {
		return new ReadAllResponse(updatedCount);
	}
}
