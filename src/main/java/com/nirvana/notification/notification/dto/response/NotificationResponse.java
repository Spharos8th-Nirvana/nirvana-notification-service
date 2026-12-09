package com.nirvana.notification.notification.dto.response;

import java.time.Instant;

import com.nirvana.notification.notification.entity.Notification;
import com.nirvana.notification.notification.entity.NotificationTargetType;

public record NotificationResponse(
	String notificationUuid,
	String typeCode,
	String title,
	String content,
	NotificationTargetType targetType,
	String targetUuid,
	boolean read,
	Instant readAt,
	Instant createdAt
) {

	public static NotificationResponse from(Notification notification) {
		return new NotificationResponse(
			notification.getUuid(),
			notification.getTypeCode(),
			notification.getTitle(),
			notification.getContent(),
			notification.getTargetType(),
			notification.getTargetUuid(),
			notification.isRead(),
			notification.getReadAt(),
			notification.getCreatedAt());
	}
}
