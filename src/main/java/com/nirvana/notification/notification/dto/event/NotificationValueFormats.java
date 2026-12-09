package com.nirvana.notification.notification.dto.event;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

// 알림 문구에 넣을 값을 사람이 읽는 모양으로 바꾼다
// 시각은 사용자가 보는 한국 시간으로 쓴다 (저장·이벤트는 UTC, 문구만 KST)
public final class NotificationValueFormats {

	private static final ZoneId KOREA = ZoneId.of("Asia/Seoul");
	private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(KOREA);

	private NotificationValueFormats() {
	}

	// 금액을 천 단위 쉼표로 쓴다. 예: 65000 → "65,000"
	public static String amount(long amount) {
		return "%,d".formatted(amount);
	}

	// UTC 시각을 한국 시간 "yyyy-MM-dd HH:mm" 으로 쓴다
	public static String koreaDateTime(Instant instant) {
		return DATE_TIME.format(instant);
	}

	// 선택 값이 없을 때 문구에 빈칸 대신 넣을 말
	public static String orNone(String value) {
		return value == null || value.isBlank() ? "없음" : value;
	}
}
