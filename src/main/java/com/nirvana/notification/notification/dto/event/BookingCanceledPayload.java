package com.nirvana.notification.notification.dto.event;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import com.nirvana.notification.common.event.EventPayload;
import com.nirvana.notification.common.event.InvalidEventException;
import com.nirvana.notification.notification.dto.NotificationContent;
import com.nirvana.notification.notification.entity.NotificationTargetType;

// 16 BookingCanceled (booking → notification, 팀 통합본 4.4). 알림에 쓰는 값만 확인한다
// 취소 종류마다 문구가 달라 typeCode 를 나눈다: BOOKING_CANCELED_USER / _OPERATOR / _EXPIRED
// [논의 필요] (예약 담당) 사찰 취소 때 운영자 알림용 templeUuid, 문구용 프로그램명·시작일 필드 이름·추가 여부 (D-3)
// 세 값은 선택 필드로 먼저 받고, 없으면 대체 문구를 쓴다. templeUuid 는 아직 쓰지 않는다 [미구현]
public record BookingCanceledPayload(
	String bookingUuid,
	String userUuid,
	String cancelType,
	Long refundAmount,
	Integer refundRate,
	String templeUuid,
	String programTitle,
	String startDate
) implements UserNotificationEvent {

	public static final String EVENT_TYPE = "BookingCanceled";
	private static final String TYPE_CODE_PREFIX = "BOOKING_CANCELED_";
	private static final Set<String> CANCEL_TYPES = Set.of("USER", "OPERATOR", "EXPIRED");

	// 필수 값과 취소 종류 값을 확인한다. 모르는 취소 종류는 문구를 고를 수 없어 형식 오류
	@Override
	public void validate() {
		if (EventPayload.isBlank(bookingUuid) || EventPayload.isBlank(userUuid) || refundAmount == null
			|| !CANCEL_TYPES.contains(cancelType)) {
			throw new InvalidEventException(EVENT_TYPE + " payload is missing required fields");
		}
	}

	// 환불 금액, 프로그램명·시작일(없으면 대체 문구), (있으면) 환불률을 문구 값으로 넣는다. 만료 취소는 환불률이 null 일 수 있다
	@Override
	public NotificationContent toContent() {
		Map<String, String> variables = new HashMap<>();
		variables.put("refundAmount", NotificationValueFormats.amount(refundAmount));
		variables.put("programTitle", NotificationValueFormats.programTitle(programTitle));
		variables.put("startDate", NotificationValueFormats.startDate(startDate));
		if (refundRate != null) {
			variables.put("refundRate", refundRate.toString());
		}
		return new NotificationContent(TYPE_CODE_PREFIX + cancelType, variables, NotificationTargetType.BOOKING,
			bookingUuid);
	}
}
