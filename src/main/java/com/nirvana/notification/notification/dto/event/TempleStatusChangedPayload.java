package com.nirvana.notification.notification.dto.event;

import java.util.Map;

import com.nirvana.notification.common.event.EventPayload;
import com.nirvana.notification.common.event.InvalidEventException;
import com.nirvana.notification.notification.dto.NotificationContent;
import com.nirvana.notification.notification.entity.NotificationTargetType;

// 19 TempleStatusChanged (temple → notification, 팀 통합본 4.2). 사찰 운영자들에게 알린다
// [임의] sourceVersion 이 낮으면 무시하는 규칙은 적용하지 않는다. 사찰별 버전을 저장할 테이블이 없고(DDL),
//        알림은 상태를 덮어쓰지 않아 늦게 와도 그 시점의 변경을 알리는 것으로 충분하다
public record TempleStatusChangedPayload(
	String templeUuid,
	String status,
	String reason
) implements TempleOperatorNotificationEvent {

	public static final String EVENT_TYPE = "TempleStatusChanged";
	private static final String TYPE_CODE = "TEMPLE_STATUS_CHANGED";
	// 사찰 상태 값 → 문구 (program-temple TempleStatus)
	private static final Map<String, String> STATUS_LABELS = Map.of(
		"PREPARING", "준비 중",
		"ACTIVE", "운영 중",
		"INACTIVE", "운영 중지",
		"CLOSED", "폐쇄");

	// 사찰과 바뀐 상태가 있는지 확인한다. 모르는 상태 값은 문구를 만들 수 없어 형식 오류
	@Override
	public void validate() {
		if (EventPayload.isBlank(templeUuid) || !STATUS_LABELS.containsKey(status)) {
			throw new InvalidEventException(EVENT_TYPE + " payload is missing required fields");
		}
	}

	// 바뀐 상태와 사유를 문구 값으로 넣는다. 누르면 사찰 화면으로 간다
	@Override
	public NotificationContent toContent() {
		Map<String, String> variables = Map.of(
			"status", STATUS_LABELS.get(status),
			"reason", NotificationValueFormats.orNone(reason));
		return new NotificationContent(TYPE_CODE, variables, NotificationTargetType.TEMPLE, templeUuid);
	}
}
