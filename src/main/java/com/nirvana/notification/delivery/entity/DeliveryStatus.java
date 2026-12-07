package com.nirvana.notification.delivery.entity;

// DDL ENUM('PENDING', 'SUCCESS', 'FAILED', 'SKIPPED'). 즉시 발송(#5)은 SUCCESS·FAILED 만 쓴다
public enum DeliveryStatus {
	PENDING,
	SUCCESS,
	FAILED,
	SKIPPED
}
