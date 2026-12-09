package com.nirvana.notification.setting.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import com.nirvana.internalauth.AccountType;
import com.nirvana.notification.common.auth.InternalAuthTestSupport;
import com.nirvana.notification.common.enums.NotificationChannel;
import com.nirvana.notification.common.exception.BusinessException;
import com.nirvana.notification.common.exception.GlobalExceptionHandler;
import com.nirvana.notification.setting.dto.response.NotificationSettingsResponse;
import com.nirvana.notification.setting.entity.SettingType;
import com.nirvana.notification.setting.exception.SettingErrorCode;
import com.nirvana.notification.setting.service.SettingCommandService;
import com.nirvana.notification.setting.service.SettingQueryService;

class UserNotificationSettingControllerTest {

	private static final String PATH = "/api/v1/notification-settings";
	private static final UUID USER = UUID.randomUUID();
	private static final String BODY = """
		{"settings":[{"settingType":"REMINDER","channel":"IN_APP","enabled":false}]}
		""";

	private final SettingQueryService queryService = mock(SettingQueryService.class);
	private final SettingCommandService commandService = mock(SettingCommandService.class);
	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
		validator.afterPropertiesSet();
		mockMvc = MockMvcBuilders.standaloneSetup(new UserNotificationSettingController(queryService, commandService))
			.setControllerAdvice(new GlobalExceptionHandler())
			.addFilters(InternalAuthTestSupport.filter(GlobalExceptionHandler.class))
			.addInterceptors(InternalAuthTestSupport.accountTypeInterceptor())
			.setCustomArgumentResolvers(InternalAuthTestSupport.loginAccountResolver())
			.setValidator(validator)
			.build();
	}

	@Test
	void getSettings_이용자는_내_설정_200() throws Exception {
		given(queryService.getMySettings(USER)).willReturn(response(false));

		mockMvc.perform(get(PATH).with(InternalAuthTestSupport.loginAs(USER, AccountType.USER)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.settings[0].settingType").value("REMINDER"))
			.andExpect(jsonPath("$.data.settings[0].enabled").value(false));
	}

	@Test
	void getSettings_운영자는_403() throws Exception {
		mockMvc.perform(get(PATH).with(InternalAuthTestSupport.loginAs(USER, AccountType.OPERATOR)))
			.andExpect(status().isForbidden());
	}

	@Test
	void updateSettings_바꾼_항목을_저장하고_200() throws Exception {
		given(commandService.updateMySettings(eq(USER), any())).willReturn(response(false));

		mockMvc.perform(patch(PATH).with(InternalAuthTestSupport.loginAs(USER, AccountType.USER))
				.contentType(MediaType.APPLICATION_JSON).content(BODY))
			.andExpect(status().isOk());
	}

	@Test
	void updateSettings_거래_앱_알림함을_끄면_400() throws Exception {
		given(commandService.updateMySettings(eq(USER), any()))
			.willThrow(new BusinessException(SettingErrorCode.SETTING_NOT_CHANGEABLE));

		mockMvc.perform(patch(PATH).with(InternalAuthTestSupport.loginAs(USER, AccountType.USER))
				.contentType(MediaType.APPLICATION_JSON).content(BODY))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.error.code").value("SETTING_NOT_CHANGEABLE"));
	}

	@Test
	void updateSettings_항목이_비어_있으면_400() throws Exception {
		mockMvc.perform(patch(PATH).with(InternalAuthTestSupport.loginAs(USER, AccountType.USER))
				.contentType(MediaType.APPLICATION_JSON).content("{\"settings\":[]}"))
			.andExpect(status().isBadRequest());
	}

	@Test
	void updateSettings_모르는_종류면_400() throws Exception {
		String body = BODY.replace("REMINDER", "MARKETING");

		mockMvc.perform(patch(PATH).with(InternalAuthTestSupport.loginAs(USER, AccountType.USER))
				.contentType(MediaType.APPLICATION_JSON).content(body))
			.andExpect(status().isBadRequest());
	}

	private NotificationSettingsResponse response(boolean enabled) {
		return new NotificationSettingsResponse(List.of(
			new NotificationSettingsResponse.Item(SettingType.REMINDER, NotificationChannel.IN_APP, enabled, true)));
	}
}
