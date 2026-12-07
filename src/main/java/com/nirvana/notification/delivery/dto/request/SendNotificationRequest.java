package com.nirvana.notification.delivery.dto.request;

import java.util.Map;

import com.nirvana.notification.common.enums.NotificationChannel;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// 다른 서비스(auth)가 즉시 발송을 요청하는 값
// [논의 필요] (auth 담당) 요청 형식·알림 종류 이름(typeCode). 아래는 #5 이슈 제안 기준
// - typeCode: 관리자가 등록한 템플릿의 알림 종류 (#6). 예: AUTH_SIGNUP_CODE (가칭)
// - receiverUuid: 가입 전 인증번호는 사용자가 없어 null, 이메일 변경처럼 사용자가 있으면 넣는다
// - variables: 본문에 넣을 값. 인증번호는 {"code": "123456"}. DB·로그에 남기지 않는다
public record SendNotificationRequest(
	@NotBlank @Size(max = 50) String typeCode,
	@NotNull NotificationChannel channel,
	@NotBlank @Email @Size(max = 254) String address,
	@Pattern(regexp = "^[0-9a-fA-F-]{36}$", message = "UUID 형식이 아닙니다.") String receiverUuid,
	@NotNull Map<String, String> variables
) {
}
