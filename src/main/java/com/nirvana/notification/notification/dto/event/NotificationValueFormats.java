package com.nirvana.notification.notification.dto.event;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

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

	// 프로그램명·시작일이 이벤트에 없을 때 문구에 대신 넣을 말 [임의]
	private static final String DEFAULT_PROGRAM_TITLE = "프로그램";
	private static final String DEFAULT_START_DATE = "예약 내역에서 확인해 주세요";

	// 선택 값이 없을 때 문구에 빈칸 대신 넣을 말
	public static String orNone(String value) {
		return value == null || value.isBlank() ? "없음" : value;
	}

	// 선택 값인 프로그램명. 없으면 "프로그램" 으로 대신해 문구가 어색해지지 않게 한다 (템플릿은 값이 비면 알림을 못 만든다)
	public static String programTitle(String title) {
		return title == null || title.isBlank() ? DEFAULT_PROGRAM_TITLE : title.strip();
	}

	// 선택 값인 이용 시작일(yyyy-MM-dd). 없거나 날짜 형식이 아니면 안내 문구로 대신한다
	// 꾸밈용 값 때문에 이벤트 전체를 형식 오류(DLT)로 보내지 않으려고 예외를 던지지 않는다
	public static String startDate(String date) {
		if (date == null || date.isBlank()) {
			return DEFAULT_START_DATE;
		}
		try {
			return LocalDate.parse(date.strip()).toString();
		} catch (DateTimeParseException e) {
			return DEFAULT_START_DATE;
		}
	}
}
