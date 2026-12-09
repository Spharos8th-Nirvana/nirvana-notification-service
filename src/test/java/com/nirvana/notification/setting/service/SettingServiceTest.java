package com.nirvana.notification.setting.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.nirvana.notification.common.enums.NotificationChannel;
import com.nirvana.notification.common.exception.BusinessException;
import com.nirvana.notification.setting.dto.request.UpdateNotificationSettingsRequest;
import com.nirvana.notification.setting.dto.request.UpdateNotificationSettingsRequest.Item;
import com.nirvana.notification.setting.dto.response.NotificationSettingsResponse;
import com.nirvana.notification.setting.entity.SettingType;
import com.nirvana.notification.setting.entity.UserNotificationSetting;
import com.nirvana.notification.setting.exception.SettingErrorCode;
import com.nirvana.notification.setting.repository.UserNotificationSettingRepository;


class SettingServiceTest {

	private static final UUID USER = UUID.randomUUID();

	private final UserNotificationSettingRepository settingRepository = mock(UserNotificationSettingRepository.class);
	private final SettingQueryService queryService = new SettingQueryService(settingRepository);
	private final SettingCommandService commandService = new SettingCommandService(settingRepository, queryService);

	@BeforeEach
	void setUp() {
		given(settingRepository.findByUserUuid(USER.toString())).willReturn(List.of());
		given(settingRepository.findByUserUuidAndSettingTypeAndChannel(any(), any(), any()))
			.willReturn(Optional.empty());
	}

	@Test
	void getMySettings_행이_없으면_모두_켜짐이고_거래_앱_알림함만_변경_불가() {
		NotificationSettingsResponse response = queryService.getMySettings(USER);

		assertThat(response.settings()).hasSize(6);
		assertThat(response.settings()).allMatch(NotificationSettingsResponse.Item::enabled);
		assertThat(response.settings()).filteredOn(item -> !item.changeable()).singleElement()
			.satisfies(item -> {
				assertThat(item.settingType()).isEqualTo(SettingType.TRANSACTION);
				assertThat(item.channel()).isEqualTo(NotificationChannel.IN_APP);
			});
	}

	@Test
	void getMySettings_저장된_꺼짐을_보여_준다() {
		given(settingRepository.findByUserUuid(USER.toString())).willReturn(List.of(row(SettingType.REMINDER,
			NotificationChannel.EMAIL, false)));

		NotificationSettingsResponse response = queryService.getMySettings(USER);

		assertThat(response.settings()).filteredOn(item -> item.settingType() == SettingType.REMINDER
			&& item.channel() == NotificationChannel.EMAIL).singleElement()
			.satisfies(item -> assertThat(item.enabled()).isFalse());
	}

	@Test
	void updateMySettings_행이_없는데_끄면_행을_만든다() {
		commandService.updateMySettings(USER, request(item(SettingType.REMINDER, NotificationChannel.IN_APP, false)));

		ArgumentCaptor<UserNotificationSetting> saved = ArgumentCaptor.forClass(UserNotificationSetting.class);
		then(settingRepository).should().save(saved.capture());
		assertThat(saved.getValue().getUserUuid()).isEqualTo(USER.toString());
		assertThat(saved.getValue().isEnabled()).isFalse();
	}

	@Test
	void updateMySettings_행이_없는데_켜면_저장하지_않는다() {
		commandService.updateMySettings(USER, request(item(SettingType.REMINDER, NotificationChannel.IN_APP, true)));

		then(settingRepository).should(never()).save(any());
	}

	@Test
	void updateMySettings_행이_있으면_값만_바꾼다() {
		UserNotificationSetting existing = row(SettingType.REMINDER, NotificationChannel.SMS, false);
		given(settingRepository.findByUserUuidAndSettingTypeAndChannel(USER.toString(), SettingType.REMINDER,
			NotificationChannel.SMS)).willReturn(Optional.of(existing));

		commandService.updateMySettings(USER, request(item(SettingType.REMINDER, NotificationChannel.SMS, true)));

		assertThat(existing.isEnabled()).isTrue();
		then(settingRepository).should(never()).save(any());
	}

	@Test
	void updateMySettings_거래_앱_알림함을_끄면_거절하고_다른_항목도_바꾸지_않는다() {
		UpdateNotificationSettingsRequest request = request(
			item(SettingType.REMINDER, NotificationChannel.EMAIL, false),
			item(SettingType.TRANSACTION, NotificationChannel.IN_APP, false));

		assertThatThrownBy(() -> commandService.updateMySettings(USER, request))
			.isInstanceOfSatisfying(BusinessException.class,
				e -> assertThat(e.getErrorCode()).isEqualTo(SettingErrorCode.SETTING_NOT_CHANGEABLE));
		then(settingRepository).should(never()).save(any());
	}

	private UpdateNotificationSettingsRequest request(Item... items) {
		return new UpdateNotificationSettingsRequest(List.of(items));
	}

	private Item item(SettingType type, NotificationChannel channel, boolean enabled) {
		return new Item(type, channel, enabled);
	}

	private UserNotificationSetting row(SettingType type, NotificationChannel channel, boolean enabled) {
		return UserNotificationSetting.builder().userUuid(USER.toString()).settingType(type).channel(channel)
			.enabled(enabled).build();
	}
}
