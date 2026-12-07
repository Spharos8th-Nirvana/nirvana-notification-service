package com.nirvana.notification.template.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.nirvana.notification.template.exception.TemplateErrorCode;

class TemplateRendererTest {

	private static final Map<String, String> VARIABLES = Map.of("code", "482913", "name", "홍길동");

	@ParameterizedTest
	@CsvSource(delimiter = '|', value = {
		"인증번호: {{code}}|인증번호: 482913",
		"{{ code }} 입니다|482913 입니다",
		"{{name}}님 {{code}}|홍길동님 482913",
		"변수 없음|변수 없음",
		"{code} 는 변수가 아니다|{code} 는 변수가 아니다"
	})
	void render_규칙표대로_변수를_채운다(String text, String expected) {
		assertThat(TemplateRenderer.render(text, VARIABLES)).isEqualTo(expected);
	}

	@Test
	void render_값에_특수문자가_있어도_그대로_넣는다() {
		assertThat(TemplateRenderer.render("{{code}}", Map.of("code", "$1\\a"))).isEqualTo("$1\\a");
	}

	@Test
	void render_넣을_값이_없으면_400() {
		assertThatThrownBy(() -> TemplateRenderer.render("{{missing}}", VARIABLES))
			.extracting("errorCode").isEqualTo(TemplateErrorCode.MISSING_MESSAGE_VARIABLE);
	}

	@Test
	void render_넣을_값이_빈칸이면_400() {
		assertThatThrownBy(() -> TemplateRenderer.render("{{code}}", Map.of("code", " ")))
			.extracting("errorCode").isEqualTo(TemplateErrorCode.MISSING_MESSAGE_VARIABLE);
	}
}
