package com.nirvana.notification.delivery.service;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;

import com.nirvana.notification.common.exception.BusinessException;
import com.nirvana.notification.delivery.exception.DeliveryErrorCode;

// 템플릿 관리(#6) 전까지 쓰는 기본 문구. auth 의 현재 메일 문구와 같게 둔다 (#5)
// [논의 필요] (auth 담당) 알림 종류 이름. 아래 typeCode 는 가칭
public enum DefaultEmailMessage {

	SIGNUP_CODE("AUTH_SIGNUP_CODE", "NIRVANA 회원가입 인증번호"),
	PASSWORD_RESET_CODE("AUTH_PASSWORD_RESET_CODE", "NIRVANA 비밀번호 재설정 인증번호"),
	EMAIL_CHANGE_CODE("AUTH_EMAIL_CHANGE_CODE", "NIRVANA 이메일 변경 인증번호");

	private static final String CODE_VARIABLE = "code";
	private static final String VERIFICATION_BODY = "인증번호: %s\n5분 이내에 입력해주세요.";

	private final String typeCode;
	private final String subject;

	DefaultEmailMessage(String typeCode, String subject) {
		this.typeCode = typeCode;
		this.subject = subject;
	}

	public static Optional<DefaultEmailMessage> find(String typeCode) {
		return Arrays.stream(values())
			.filter(message -> message.typeCode.equals(typeCode))
			.findFirst();
	}

	public String getSubject() {
		return subject;
	}

	public String renderBody(Map<String, String> variables) {
		String code = variables.get(CODE_VARIABLE);
		if (code == null || code.isBlank()) {
			throw new BusinessException(DeliveryErrorCode.MISSING_MESSAGE_VARIABLE);
		}
		return VERIFICATION_BODY.formatted(code);
	}
}
