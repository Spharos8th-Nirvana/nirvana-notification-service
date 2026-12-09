package com.nirvana.notification.delivery.exception;

import org.springframework.http.HttpStatus;

import com.nirvana.notification.common.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum DeliveryErrorCode implements ErrorCode {

	UNSUPPORTED_CHANNEL(HttpStatus.BAD_REQUEST, "지원하지 않는 발송 채널입니다."),
	DELIVERY_NOT_FOUND(HttpStatus.NOT_FOUND, "발송 이력을 찾을 수 없습니다."),
	// 이미 도착한 알림은 다시 보내지 않는다 (#9)
	ALREADY_DELIVERED(HttpStatus.CONFLICT, "이미 발송에 성공한 건은 다시 보낼 수 없습니다."),
	// 실패한 앱 알림만 재발송한다. 메일·건너뜀 건은 대상이 아니다 (#9)
	RESEND_NOT_SUPPORTED(HttpStatus.CONFLICT, "다시 보낼 수 없는 발송 건입니다."),
	RESEND_TARGET_MISSING(HttpStatus.CONFLICT, "다시 보낼 알림을 찾을 수 없습니다."),
	// 템플릿이 없거나 사용 중지라 보내지 않았다. 이력에는 SKIPPED 로 남는다 (#6)
	TEMPLATE_NOT_AVAILABLE(HttpStatus.CONFLICT, "사용할 수 있는 알림 템플릿이 없어 보내지 않았습니다."),
	// auth 는 이 응답을 받으면 지금처럼 EMAIL_DELIVERY_FAILED 로 사용자에게 알린다 (#5)
	EMAIL_DELIVERY_FAILED(HttpStatus.SERVICE_UNAVAILABLE, "메일을 보내지 못했습니다. 잠시 후 다시 시도해주세요.");

	private final HttpStatus status;
	private final String message;

	@Override
	public String getCode() {
		return name();
	}
}
