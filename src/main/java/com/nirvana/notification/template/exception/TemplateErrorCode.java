package com.nirvana.notification.template.exception;

import org.springframework.http.HttpStatus;

import com.nirvana.notification.common.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum TemplateErrorCode implements ErrorCode {

	TEMPLATE_NOT_FOUND(HttpStatus.NOT_FOUND, "템플릿을 찾을 수 없습니다."),
	DUPLICATE_TEMPLATE(HttpStatus.CONFLICT, "같은 알림 종류·채널의 템플릿이 이미 있습니다."),
	MISSING_MESSAGE_VARIABLE(HttpStatus.BAD_REQUEST, "본문에 넣을 값이 빠졌습니다.");

	private final HttpStatus status;
	private final String message;

	@Override
	public String getCode() {
		return name();
	}
}
