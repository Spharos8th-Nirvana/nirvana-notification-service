package com.nirvana.notification.setting.service;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.nirvana.notification.common.exception.BusinessException;
import com.nirvana.notification.setting.dto.request.UpdateNotificationSettingsRequest;
import com.nirvana.notification.setting.dto.request.UpdateNotificationSettingsRequest.Item;
import com.nirvana.notification.setting.dto.response.NotificationSettingsResponse;
import com.nirvana.notification.setting.entity.UserNotificationSetting;
import com.nirvana.notification.setting.exception.SettingErrorCode;
import com.nirvana.notification.setting.repository.UserNotificationSettingRepository;

import lombok.RequiredArgsConstructor;

// 내 수신 설정 변경 (#10). 바꾼 항목만 행으로 저장한다
@Service
@RequiredArgsConstructor
@Transactional
public class SettingCommandService {

	private final UserNotificationSettingRepository settingRepository;
	private final SettingQueryService settingQueryService;

	// 요청을 모두 확인한 뒤에 저장한다. 끌 수 없는 항목이 하나라도 있으면 아무것도 바꾸지 않는다
	public NotificationSettingsResponse updateMySettings(UUID userUuid, UpdateNotificationSettingsRequest request) {
		request.settings().forEach(this::validateChangeable);
		request.settings().forEach(item -> apply(userUuid.toString(), item));
		return settingQueryService.getMySettings(userUuid);
	}

	private void validateChangeable(Item item) {
		if (UserNotificationSetting.isLocked(item.settingType(), item.channel())) {
			throw new BusinessException(SettingErrorCode.SETTING_NOT_CHANGEABLE);
		}
	}

	// 행이 있으면 값을 바꾸고, 없으면 끄는 경우에만 만든다 (행이 없는 것이 켜짐이므로)
	private void apply(String userUuid, Item item) {
		settingRepository.findByUserUuidAndSettingTypeAndChannel(userUuid, item.settingType(), item.channel())
			.ifPresentOrElse(
				row -> row.changeEnabled(item.enabled()),
				() -> createIfDisabled(userUuid, item));
	}

	private void createIfDisabled(String userUuid, Item item) {
		if (item.enabled()) {
			return;
		}
		settingRepository.save(UserNotificationSetting.builder()
			.userUuid(userUuid)
			.settingType(item.settingType())
			.channel(item.channel())
			.enabled(false)
			.build());
	}
}
