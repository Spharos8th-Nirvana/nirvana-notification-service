package com.nirvana.notification.setting.dto.request;

import java.util.List;

import com.nirvana.notification.common.enums.NotificationChannel;
import com.nirvana.notification.setting.entity.SettingType;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

// 바꿀 항목만 보낸다. 보내지 않은 항목은 그대로 둔다
public record UpdateNotificationSettingsRequest(
	@NotEmpty @Valid List<Item> settings
) {

	public record Item(
		@NotNull SettingType settingType,
		@NotNull NotificationChannel channel,
		@NotNull Boolean enabled
	) {
	}
}
