package com.nirvana.notification.notification.dto.event;

// 사찰 운영자들에게 가는 알림 이벤트 (사찰 상태 변경, 관리자 프로그램 중지)
public interface TempleOperatorNotificationEvent extends NotificationEvent {

	// 운영자 목록을 찾을 사찰
	String templeUuid();
}
