package com.nirvana.notification.common.privacy;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class EmailMaskerTest {

	@ParameterizedTest
	@CsvSource({
		"abcdef@gmail.com, ab***@gmail.com",
		"abc@naver.com, ab***@naver.com",
		"ab@x.com, a***@x.com",
		"a@x.com, a***@x.com",
		"no-at-sign, ***",
		"@x.com, ***"
	})
	void mask_규칙표대로_가린다(String email, String expected) {
		assertThat(EmailMasker.mask(email)).isEqualTo(expected);
	}

	@Test
	void mask_null이면_전부_가린다() {
		assertThat(EmailMasker.mask(null)).isEqualTo("***");
	}

	@Test
	void mask_100자를_넘지_않는다() {
		String email = "abcdef@" + "d".repeat(200) + ".com";

		assertThat(EmailMasker.mask(email)).hasSize(100).startsWith("ab***@");
	}
}
