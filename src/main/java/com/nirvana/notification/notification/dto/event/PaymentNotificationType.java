package com.nirvana.notification.notification.dto.event;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;

import com.nirvana.notification.common.event.EventPayload;
import com.nirvana.notification.common.event.InvalidEventException;
import com.nirvana.notification.notification.dto.NotificationContent;
import com.nirvana.notification.notification.entity.NotificationTargetType;

// 8~12 결제·환불 알림 종류 (팀 통합본 4.3 표)
// eventType 과 typeCode 를 같은 이름 규칙(대문자 스네이크)으로 맞췄다
// 8·9 는 입금 기한이 있고 예약 화면으로, 10~12 는 환불 uuid 가 있고 환불 화면으로 간다
public enum PaymentNotificationType {

	VIRTUAL_ACCOUNT_ISSUED("VirtualAccountIssued", false),
	VIRTUAL_ACCOUNT_DEPOSIT_DUE_SOON("VirtualAccountDepositDueSoon", false),
	REFUND_ACCOUNT_REQUESTED("RefundAccountRequested", true),
	REFUND_SUCCEEDED("RefundSucceeded", true),
	REFUND_FAILED("RefundFailed", true);

	private final String eventType;
	private final boolean refund;

	PaymentNotificationType(String eventType, boolean refund) {
		this.eventType = eventType;
		this.refund = refund;
	}

	// 봉투의 eventType 으로 종류를 찾는다. 모르는 이벤트면 비어 있다(무시하고 커밋)
	public static Optional<PaymentNotificationType> fromEventType(String eventType) {
		return Arrays.stream(values())
			.filter(type -> type.eventType.equals(eventType))
			.findFirst();
	}

	// 환불 알림은 환불 uuid, 입금 알림은 입금 기한이 있어야 문구·이동 대상을 만들 수 있다
	void validate(PaymentNotificationPayload payload) {
		boolean missing = refund ? EventPayload.isBlank(payload.refundUuid()) : payload.dueDate() == null;
		if (missing) {
			throw new InvalidEventException(eventType + " payload is missing required fields");
		}
	}

	// 금액(과 입금 기한)을 문구 값으로 넣고 이동 대상을 정한다
	NotificationContent toContent(PaymentNotificationPayload payload) {
		String amount = NotificationValueFormats.amount(payload.amount());
		if (refund) {
			return new NotificationContent(name(), Map.of("amount", amount), NotificationTargetType.REFUND,
				payload.refundUuid());
		}
		Map<String, String> variables = Map.of(
			"amount", amount,
			"dueDate", NotificationValueFormats.koreaDateTime(payload.dueDate()));
		return new NotificationContent(name(), variables, NotificationTargetType.BOOKING, payload.bookingUuid());
	}
}
