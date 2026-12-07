package com.nirvana.notification.delivery.entity;

// DDL ENUM('IN_APP', 'EMAIL', 'SMS'). 템플릿(#6)·수신 설정(#10)도 쓰게 되면 common 으로 올린다
public enum NotificationChannel {
	IN_APP,
	EMAIL,
	SMS
}
