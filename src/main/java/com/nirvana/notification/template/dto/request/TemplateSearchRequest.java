package com.nirvana.notification.template.dto.request;

import com.nirvana.notification.common.enums.NotificationChannel;

import jakarta.validation.constraints.Size;

// 관리자 목록 검색 조건. 값이 없는 조건은 건너뛴다
public record TemplateSearchRequest(
	@Size(max = 50) String typeCode,
	NotificationChannel channel,
	Boolean active
) {
}
