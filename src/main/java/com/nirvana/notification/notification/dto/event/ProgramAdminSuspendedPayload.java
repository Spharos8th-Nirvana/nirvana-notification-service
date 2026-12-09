package com.nirvana.notification.notification.dto.event;

import java.util.Map;

import com.nirvana.notification.common.event.EventPayload;
import com.nirvana.notification.common.event.InvalidEventException;
import com.nirvana.notification.notification.dto.NotificationContent;
import com.nirvana.notification.notification.entity.NotificationTargetType;

// 21 ProgramAdminSuspended (program → notification, 팀 통합본 4.6). 관리자가 프로그램을 중지하면 사찰 운영자들에게 알린다
public record ProgramAdminSuspendedPayload(
	String programUuid,
	String templeUuid,
	String reason
) implements TempleOperatorNotificationEvent {

	public static final String EVENT_TYPE = "ProgramAdminSuspended";
	private static final String TYPE_CODE = "PROGRAM_ADMIN_SUSPENDED";

	// 프로그램과 운영자를 찾을 사찰이 있는지 확인한다
	@Override
	public void validate() {
		if (EventPayload.isBlank(programUuid) || EventPayload.isBlank(templeUuid)) {
			throw new InvalidEventException(EVENT_TYPE + " payload is missing required fields");
		}
	}

	// 중지 사유를 문구 값으로 넣는다. 누르면 프로그램 화면으로 간다
	@Override
	public NotificationContent toContent() {
		return new NotificationContent(TYPE_CODE, Map.of("reason", NotificationValueFormats.orNone(reason)),
			NotificationTargetType.PROGRAM, programUuid);
	}
}
