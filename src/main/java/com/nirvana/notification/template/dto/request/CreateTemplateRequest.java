package com.nirvana.notification.template.dto.request;

import com.nirvana.notification.common.enums.NotificationChannel;
import com.nirvana.notification.template.entity.NotificationTemplate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// 본문 변수는 {{이름}} 으로 쓴다. 예: "인증번호: {{code}}"
public record CreateTemplateRequest(
	@NotBlank @Size(max = 50) String typeCode,
	@NotNull NotificationChannel channel,
	@NotBlank @Size(max = 200) String title,
	@NotBlank @Size(max = 10000) String content,
	@NotNull Boolean active
) {

	public NotificationTemplate toEntity(String createdBy) {
		return NotificationTemplate.builder()
			.typeCode(typeCode)
			.channel(channel)
			.title(title)
			.content(content)
			.active(active)
			.createdBy(createdBy)
			.build();
	}
}
