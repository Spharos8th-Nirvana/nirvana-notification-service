package com.nirvana.notification.setting.dto.response;

import java.util.List;

import com.nirvana.notification.common.enums.NotificationChannel;
import com.nirvana.notification.setting.entity.SettingType;

// 종류×채널 전체 목록. 바꾼 적 없는 항목은 켜짐으로 보여 준다
public record NotificationSettingsResponse(List<Item> settings) {

	// changeable 이 false 면 끌 수 없는 항목이다 (거래 알림의 앱 알림함)
	public record Item(SettingType settingType, NotificationChannel channel, boolean enabled, boolean changeable) {
	}
}
