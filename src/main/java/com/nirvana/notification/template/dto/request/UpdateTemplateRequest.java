package com.nirvana.notification.template.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// 알림 종류·채널은 바꿀 수 없다. 바꾸려면 새로 등록한다
public record UpdateTemplateRequest(
	@NotBlank @Size(max = 200) String title,
	@NotBlank @Size(max = 10000) String content
) {
}
