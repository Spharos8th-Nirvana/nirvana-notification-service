package com.nirvana.notification.notification.entity;

// 알림을 눌렀을 때 앱이 열 대상. targetUuid 와 함께 쓴다
// [임의] 화면 경로는 프론트가 정하므로 종류와 uuid 만 넘긴다
public enum NotificationTargetType {
	BOOKING,
	REFUND,
	TEMPLE,
	PROGRAM,
	POST
}
