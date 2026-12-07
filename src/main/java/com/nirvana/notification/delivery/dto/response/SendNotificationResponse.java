package com.nirvana.notification.delivery.dto.response;

import com.nirvana.notification.delivery.entity.NotificationDelivery;

public record SendNotificationResponse(
	String deliveryUuid
) {

	public static SendNotificationResponse from(NotificationDelivery delivery) {
		return new SendNotificationResponse(delivery.getUuid());
	}
}
