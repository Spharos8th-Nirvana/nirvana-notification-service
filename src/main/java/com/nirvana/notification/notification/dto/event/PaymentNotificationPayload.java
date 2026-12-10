package com.nirvana.notification.notification.dto.event;

import java.time.Instant;

import com.nirvana.notification.common.event.EventPayload;
import com.nirvana.notification.common.event.InvalidEventException;
import com.nirvana.notification.notification.dto.NotificationContent;

// 8~12 결제·환불 알림 이벤트의 payload (payment → notification, 팀 통합본 4.3)
// 다섯 이벤트가 같은 필드 묶음을 나눠 쓴다. 이벤트마다 다른 필수 값·문구는 PaymentNotificationType 이 정한다
// 은행·계좌번호·예금주는 이벤트에 없다(K-18). 문구는 이 필드만으로 만든다
public record PaymentNotificationPayload(
	PaymentNotificationType type,
	String userUuid,
	String bookingUuid,
	String refundUuid,
	Long amount,
	Instant dueDate
) implements UserNotificationEvent {

	// 다섯 이벤트 모두에 있는 값과, 이 이벤트에만 필요한 값(입금 기한·환불 uuid)을 확인한다
	@Override
	public void validate() {
		if (type == null || EventPayload.isBlank(userUuid) || EventPayload.isBlank(bookingUuid) || amount == null) {
			throw new InvalidEventException("Payment notification payload is missing required fields");
		}
		type.validate(this);
	}

	// 이벤트 종류에 맞는 문구 재료를 만든다
	@Override
	public NotificationContent toContent() {
		return type.toContent(this);
	}

	// 봉투의 eventType 으로 종류를 붙인다. payload 안에는 종류가 없어서 소비자가 채운다
	public PaymentNotificationPayload withType(PaymentNotificationType type) {
		return new PaymentNotificationPayload(type, userUuid, bookingUuid, refundUuid, amount, dueDate);
	}
}
