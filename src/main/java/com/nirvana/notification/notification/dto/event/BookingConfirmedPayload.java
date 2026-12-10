package com.nirvana.notification.notification.dto.event;

import java.util.Map;

import com.nirvana.notification.common.event.EventPayload;
import com.nirvana.notification.common.event.InvalidEventException;
import com.nirvana.notification.notification.dto.NotificationContent;
import com.nirvana.notification.notification.entity.NotificationTargetType;

// 17 BookingConfirmed (booking → notification, 팀 통합본 4.5)
// [논의 필요] (예약 담당) 문구용 프로그램명·입실일 추가 여부 (D-4). 지금은 값 없이 고정 문구
public record BookingConfirmedPayload(
	String bookingUuid,
	String userUuid
) implements UserNotificationEvent {

	public static final String EVENT_TYPE = "BookingConfirmed";
	private static final String TYPE_CODE = "BOOKING_CONFIRMED";

	// 받는 사람과 이동할 예약이 있는지 확인한다
	@Override
	public void validate() {
		if (EventPayload.isBlank(bookingUuid) || EventPayload.isBlank(userUuid)) {
			throw new InvalidEventException(EVENT_TYPE + " payload is missing required fields");
		}
	}

	// 예약 확정 알림 재료를 만든다. 누르면 예약 상세로 간다
	@Override
	public NotificationContent toContent() {
		return new NotificationContent(TYPE_CODE, Map.of(), NotificationTargetType.BOOKING, bookingUuid);
	}
}
