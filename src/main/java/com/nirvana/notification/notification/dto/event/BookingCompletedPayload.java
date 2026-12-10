package com.nirvana.notification.notification.dto.event;

import java.util.Map;

import com.nirvana.notification.common.event.EventPayload;
import com.nirvana.notification.common.event.InvalidEventException;
import com.nirvana.notification.notification.dto.NotificationContent;
import com.nirvana.notification.notification.entity.NotificationTargetType;

// 18 BookingCompleted (booking → notification, 팀 통합본 4.5). 이용완료(예약완료 아님)
// 사찰·프로그램·회차 uuid 도 오지만 알림 문구에는 쓰지 않는다
public record BookingCompletedPayload(
	String bookingUuid,
	String userUuid
) implements UserNotificationEvent {

	public static final String EVENT_TYPE = "BookingCompleted";
	private static final String TYPE_CODE = "BOOKING_COMPLETED";

	// 받는 사람과 이동할 예약이 있는지 확인한다
	@Override
	public void validate() {
		if (EventPayload.isBlank(bookingUuid) || EventPayload.isBlank(userUuid)) {
			throw new InvalidEventException(EVENT_TYPE + " payload is missing required fields");
		}
	}

	// 이용완료 알림 재료를 만든다. 누르면 예약 상세로 간다 (후기 작성 안내는 템플릿 문구로)
	@Override
	public NotificationContent toContent() {
		return new NotificationContent(TYPE_CODE, Map.of(), NotificationTargetType.BOOKING, bookingUuid);
	}
}
