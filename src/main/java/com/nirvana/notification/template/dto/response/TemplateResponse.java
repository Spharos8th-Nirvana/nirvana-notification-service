package com.nirvana.notification.template.dto.response;

import java.time.Instant;

import com.nirvana.notification.common.enums.NotificationChannel;
import com.nirvana.notification.common.time.UtcDateTimes;
import com.nirvana.notification.template.entity.NotificationTemplate;

public record TemplateResponse(
	String templateUuid,
	String typeCode,
	NotificationChannel channel,
	String title,
	String content,
	boolean active,
	Instant createdAt,
	Instant updatedAt
) {

	public static TemplateResponse from(NotificationTemplate template) {
		return new TemplateResponse(
			template.getUuid(),
			template.getTypeCode(),
			template.getChannel(),
			template.getTitle(),
			template.getContent(),
			template.isActive(),
			UtcDateTimes.toInstant(template.getCreatedAt()),
			UtcDateTimes.toInstant(template.getUpdatedAt()));
	}
}
