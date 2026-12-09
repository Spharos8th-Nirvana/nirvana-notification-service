package com.nirvana.notification.setting.service;

import java.util.Set;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.nirvana.notification.common.enums.NotificationChannel;
import com.nirvana.notification.setting.entity.SettingType;
import com.nirvana.notification.setting.entity.UserNotificationSetting;
import com.nirvana.notification.setting.repository.UserNotificationSettingRepository;

import lombok.RequiredArgsConstructor;

// 이용자가 이 알림을 받기로 했는지 확인한다 (#10). 알림을 만들기 전에 쓴다
// [미구현] 마케팅 동의 사본(marketingConsentReplicas) 확인: 지금은 마케팅 종류의 알림이 없어서, 만들 때 함께 구현한다
@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReceivePolicy {

	// [임의] 알림 종류(typeCode)별 설정 분류. 템플릿 테이블에 분류 칸이 없어 코드에 둔다 (DDL 변경 없이)
	// 기한을 미리 알려 주는 알림만 REMINDER 이고, 나머지는 모두 TRANSACTION 이다. 알림 종류가 늘면 여기에 추가한다
	private static final Set<String> REMINDER_TYPE_CODES = Set.of("VIRTUAL_ACCOUNT_DEPOSIT_DUE_SOON");

	private final UserNotificationSettingRepository settingRepository;

	// 거래 알림의 앱 알림함은 항상 받는다. 그 밖에는 사용자가 끈 항목만 막는다 (행이 없으면 켜짐)
	public boolean isReceivable(String userUuid, String typeCode, NotificationChannel channel) {
		SettingType settingType = settingTypeOf(typeCode);
		if (UserNotificationSetting.isLocked(settingType, channel)) {
			return true;
		}
		return settingRepository.findByUserUuidAndSettingTypeAndChannel(userUuid, settingType, channel)
			.map(UserNotificationSetting::isEnabled)
			.orElse(true);
	}

	static SettingType settingTypeOf(String typeCode) {
		return REMINDER_TYPE_CODES.contains(typeCode) ? SettingType.REMINDER : SettingType.TRANSACTION;
	}
}
