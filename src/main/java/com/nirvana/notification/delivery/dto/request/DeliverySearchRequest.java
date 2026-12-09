package com.nirvana.notification.delivery.dto.request;

import java.time.Instant;

import org.springframework.format.annotation.DateTimeFormat;

import com.nirvana.notification.common.enums.NotificationChannel;
import com.nirvana.notification.delivery.entity.DeliveryStatus;

import jakarta.validation.constraints.Size;

// 관리자 발송 이력 검색 조건. 값이 없는 조건은 건너뛴다
// from·to 는 ISO 8601 시각(예: 2026-12-01T00:00:00Z). from 이상 to 미만
public record DeliverySearchRequest(
	DeliveryStatus status,
	@Size(max = 50) String typeCode,
	NotificationChannel channel,
	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to
) {
}
