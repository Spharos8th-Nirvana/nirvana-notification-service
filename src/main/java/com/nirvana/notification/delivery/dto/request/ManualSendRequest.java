package com.nirvana.notification.delivery.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// 관리자가 직접 쓰는 메일 한 통 (#34). 템플릿을 거치지 않는다
// subject 는 줄바꿈을 막는다 (메일 헤더에 다른 값이 끼어드는 것을 방지)
public record ManualSendRequest(
	@NotBlank @Email @Size(max = 254) String address,
	@NotBlank @Size(max = 200) @Pattern(regexp = "^[^\\r\\n]*$", message = "줄바꿈을 쓸 수 없습니다.") String subject,
	@NotBlank @Size(max = 5000) String content
) {
}
