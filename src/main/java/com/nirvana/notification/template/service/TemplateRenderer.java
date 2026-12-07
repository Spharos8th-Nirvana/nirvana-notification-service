package com.nirvana.notification.template.service;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.nirvana.notification.common.exception.BusinessException;
import com.nirvana.notification.template.exception.TemplateErrorCode;

// 본문 변수는 {{이름}} 으로 쓴다 (#6). 예: "인증번호: {{code}}"
// 넣을 값이 없으면 빈 칸이 든 메일이 나가지 않도록 발송 전에 막는다
public final class TemplateRenderer {

	private static final Pattern VARIABLE = Pattern.compile("\\{\\{\\s*([A-Za-z0-9_]+)\\s*}}");

	private TemplateRenderer() {
	}

	public static String render(String text, Map<String, String> variables) {
		Matcher matcher = VARIABLE.matcher(text);
		return matcher.replaceAll(match -> Matcher.quoteReplacement(valueOf(match.group(1), variables)));
	}

	private static String valueOf(String name, Map<String, String> variables) {
		String value = variables.get(name);
		if (value == null || value.isBlank()) {
			throw new BusinessException(TemplateErrorCode.MISSING_MESSAGE_VARIABLE);
		}
		return value;
	}
}
