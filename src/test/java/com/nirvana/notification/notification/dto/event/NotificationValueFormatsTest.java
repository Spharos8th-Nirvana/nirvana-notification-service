package com.nirvana.notification.notification.dto.event;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class NotificationValueFormatsTest {

	@Test
	void programTitle_값이_있으면_앞뒤_공백만_지우고_쓴다() {
		assertThat(NotificationValueFormats.programTitle("  템플스테이 1박 2일 ")).isEqualTo("템플스테이 1박 2일");
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = {"", "   "})
	void programTitle_없거나_비어_있으면_대체_문구(String input) {
		assertThat(NotificationValueFormats.programTitle(input)).isEqualTo("프로그램");
	}

	@ParameterizedTest
	@CsvSource({"2026-12-20, 2026-12-20", "' 2026-01-05 ', 2026-01-05"})
	void startDate_날짜면_yyyy_MM_dd_로_쓴다(String input, String expected) {
		assertThat(NotificationValueFormats.startDate(input)).isEqualTo(expected);
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = {"", "  ", "내일", "2026-13-40", "20261220", "2026-12-20T10:00:00"})
	void startDate_없거나_날짜_형식이_아니면_대체_문구(String input) {
		assertThat(NotificationValueFormats.startDate(input)).isEqualTo("예약 내역에서 확인해 주세요");
	}
}
