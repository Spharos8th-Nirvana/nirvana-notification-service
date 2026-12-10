package com.nirvana.notification.setting.exception;

import org.springframework.http.HttpStatus;

import com.nirvana.notification.common.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum SettingErrorCode implements ErrorCode {

	SETTING_NOT_CHANGEABLE(HttpStatus.BAD_REQUEST, "거래 알림의 앱 알림함은 끌 수 없습니다.");

	private final HttpStatus status;
	private final String message;

	@Override
	public String getCode() {
		return name();
	}
}
