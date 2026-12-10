package com.nirvana.notification.setting.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.nirvana.notification.common.enums.NotificationChannel;
import com.nirvana.notification.setting.dto.response.NotificationSettingsResponse;
import com.nirvana.notification.setting.dto.response.NotificationSettingsResponse.Item;
import com.nirvana.notification.setting.entity.SettingType;
import com.nirvana.notification.setting.entity.UserNotificationSetting;
import com.nirvana.notification.setting.repository.UserNotificationSettingRepository;

import lombok.RequiredArgsConstructor;

// 내 수신 설정 조회 (#10)
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SettingQueryService {

	private final UserNotificationSettingRepository settingRepository;

	// 종류×채널 전체를 돌려준다. 저장된 행이 없는 항목은 켜짐이다
	public NotificationSettingsResponse getMySettings(UUID userUuid) {
		Map<Key, Boolean> saved = settingRepository.findByUserUuid(userUuid.toString()).stream()
			.collect(Collectors.toMap(row -> new Key(row.getSettingType(), row.getChannel()),
				UserNotificationSetting::isEnabled));
		List<Item> items = new ArrayList<>();
		for (SettingType settingType : SettingType.values()) {
			for (NotificationChannel channel : NotificationChannel.values()) {
				boolean locked = UserNotificationSetting.isLocked(settingType, channel);
				boolean enabled = locked || saved.getOrDefault(new Key(settingType, channel), true);
				items.add(new Item(settingType, channel, enabled, !locked));
			}
		}
		return new NotificationSettingsResponse(items);
	}

	private record Key(SettingType settingType, NotificationChannel channel) {
	}
}
