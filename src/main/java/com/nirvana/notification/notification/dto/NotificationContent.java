package com.nirvana.notification.notification.dto;

import java.util.Map;

import com.nirvana.notification.notification.entity.NotificationTargetType;

// 이벤트 하나로 만들 알림의 재료: 어떤 템플릿(typeCode)에 어떤 값을 넣고, 누르면 어디로 갈지
public record NotificationContent(
	String typeCode,
	Map<String, String> variables,
	NotificationTargetType targetType,
	String targetUuid
) {
}
