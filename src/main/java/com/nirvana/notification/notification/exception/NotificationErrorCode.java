package com.nirvana.notification.notification.exception;

import org.springframework.http.HttpStatus;

import com.nirvana.notification.common.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum NotificationErrorCode implements ErrorCode {

	// 없는 알림과 남의 알림을 같은 응답으로 돌려, 다른 사람 알림의 존재 여부를 알 수 없게 한다
	NOTIFICATION_NOT_FOUND(HttpStatus.NOT_FOUND, "알림을 찾을 수 없습니다.");

	private final HttpStatus status;
	private final String message;

	@Override
	public String getCode() {
		return name();
	}
}
