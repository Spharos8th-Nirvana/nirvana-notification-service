package com.nirvana.notification.delivery.exception;

import org.springframework.http.HttpStatus;

import com.nirvana.notification.common.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum DeliveryErrorCode implements ErrorCode {

	UNSUPPORTED_NOTIFICATION_TYPE(HttpStatus.BAD_REQUEST, "지원하지 않는 알림 종류입니다."),
	UNSUPPORTED_CHANNEL(HttpStatus.BAD_REQUEST, "지원하지 않는 발송 채널입니다."),
	MISSING_MESSAGE_VARIABLE(HttpStatus.BAD_REQUEST, "본문에 넣을 값이 빠졌습니다."),
	// auth 는 이 응답을 받으면 지금처럼 EMAIL_DELIVERY_FAILED 로 사용자에게 알린다 (#5)
	EMAIL_DELIVERY_FAILED(HttpStatus.SERVICE_UNAVAILABLE, "메일을 보내지 못했습니다. 잠시 후 다시 시도해주세요.");

	private final HttpStatus status;
	private final String message;

	@Override
	public String getCode() {
		return name();
	}
}
