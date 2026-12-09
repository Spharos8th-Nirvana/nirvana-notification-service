package com.nirvana.notification.delivery.dto.response;

import java.time.Instant;

import com.nirvana.notification.common.enums.NotificationChannel;
import com.nirvana.notification.common.time.UtcDateTimes;
import com.nirvana.notification.delivery.entity.DeliveryStatus;
import com.nirvana.notification.delivery.entity.NotificationDelivery;

// 관리자용 발송 이력. 받는 주소는 마스킹된 값만 있고 본문은 없다
public record DeliveryResponse(
	String deliveryUuid,
	String notificationUuid,
	String receiverUuid,
	String typeCode,
	String maskedAddress,
	NotificationChannel channel,
	DeliveryStatus status,
	String failureReason,
	Instant sentAt,
	Instant createdAt,
	Instant updatedAt
) {

	public static DeliveryResponse from(NotificationDelivery delivery) {
		return new DeliveryResponse(
			delivery.getUuid(),
			delivery.getNotificationUuid(),
			delivery.getReceiverUuid(),
			delivery.getTypeCode(),
			delivery.getMaskedAddress(),
			delivery.getChannel(),
			delivery.getStatus(),
			delivery.getFailureReason(),
			UtcDateTimes.toInstant(delivery.getSentAt()),
			UtcDateTimes.toInstant(delivery.getCreatedAt()),
			UtcDateTimes.toInstant(delivery.getUpdatedAt()));
	}
}
