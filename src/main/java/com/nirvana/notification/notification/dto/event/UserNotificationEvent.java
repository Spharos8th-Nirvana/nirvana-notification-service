package com.nirvana.notification.notification.dto.event;

// 이용자 한 명에게 가는 알림 이벤트 (예약·결제)
public interface UserNotificationEvent extends NotificationEvent {

	// 알림을 받을 회원
	String userUuid();
}
