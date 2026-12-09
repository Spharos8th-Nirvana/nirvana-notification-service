package com.nirvana.notification.setting.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.nirvana.notification.common.enums.NotificationChannel;
import com.nirvana.notification.setting.entity.SettingType;
import com.nirvana.notification.setting.entity.UserNotificationSetting;
import com.nirvana.notification.setting.repository.UserNotificationSettingRepository;

@ExtendWith(MockitoExtension.class)
class ReceivePolicyTest {

	private static final String USER = "user-1";
	private static final String REMINDER = "VIRTUAL_ACCOUNT_DEPOSIT_DUE_SOON";
	private static final String TRANSACTION = "BOOKING_CONFIRMED";

	@Mock
	private UserNotificationSettingRepository settingRepository;
	@InjectMocks
	private ReceivePolicy policy;

	@ParameterizedTest
	@CsvSource({
		"VIRTUAL_ACCOUNT_DEPOSIT_DUE_SOON, REMINDER",
		"BOOKING_CONFIRMED, TRANSACTION",
		"REFUND_SUCCEEDED, TRANSACTION",
		"UNKNOWN_TYPE, TRANSACTION"
	})
	void settingTypeOf_알림_종류별_분류(String typeCode, SettingType expected) {
		assertThat(ReceivePolicy.settingTypeOf(typeCode)).isEqualTo(expected);
	}

	@Test
	void isReceivable_설정_행이_없으면_켜짐() {
		given(settingRepository.findByUserUuidAndSettingTypeAndChannel(USER, SettingType.REMINDER,
			NotificationChannel.IN_APP)).willReturn(Optional.empty());

		assertThat(policy.isReceivable(USER, REMINDER, NotificationChannel.IN_APP)).isTrue();
	}

	@Test
	void isReceivable_리마인더를_꺼_두면_받지_않는다() {
		given(settingRepository.findByUserUuidAndSettingTypeAndChannel(USER, SettingType.REMINDER,
			NotificationChannel.IN_APP)).willReturn(Optional.of(setting(SettingType.REMINDER, false)));

		assertThat(policy.isReceivable(USER, REMINDER, NotificationChannel.IN_APP)).isFalse();
	}

	@Test
	void isReceivable_거래_알림의_앱_알림함은_항상_받고_설정을_읽지_않는다() {
		assertThat(policy.isReceivable(USER, TRANSACTION, NotificationChannel.IN_APP)).isTrue();

		then(settingRepository).should(never()).findByUserUuidAndSettingTypeAndChannel(any(), any(), any());
	}

	private UserNotificationSetting setting(SettingType type, boolean enabled) {
		return UserNotificationSetting.builder().userUuid(USER).settingType(type)
			.channel(NotificationChannel.IN_APP).enabled(enabled).build();
	}
}
