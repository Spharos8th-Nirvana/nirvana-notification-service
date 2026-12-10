package com.nirvana.notification.setting.entity;

// DDL ENUM('TRANSACTION', 'REMINDER'). 마케팅 동의는 설정이 아니라 auth 가 원본이다
public enum SettingType {
	// 예약·결제·환불 같은 거래 알림
	TRANSACTION,
	// 기한을 미리 알려 주는 알림 (예: 입금 기한 임박)
	REMINDER
}
