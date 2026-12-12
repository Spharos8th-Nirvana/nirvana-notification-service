package com.nirvana.notification.setting.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.nirvana.internalauth.AccountType;
import com.nirvana.internalauth.CurrentAccount;
import com.nirvana.internalauth.LoginAccount;
import com.nirvana.internalauth.RequireAccountType;
import com.nirvana.notification.common.response.ApiResponse;
import com.nirvana.notification.setting.dto.request.UpdateNotificationSettingsRequest;
import com.nirvana.notification.setting.dto.response.NotificationSettingsResponse;
import com.nirvana.notification.setting.service.SettingCommandService;
import com.nirvana.notification.setting.service.SettingQueryService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 이용자: 내 알림 수신 설정 (#10)
// [논의 필요] (팀) 운영자 알림 수신 설정 필요 여부. 지금은 이용자만 쓰고, 운영자 알림은 설정과 무관하게 항상 만든다
@RequireAccountType(AccountType.USER)
@RestController
@RequestMapping("/api/v1/notification-settings")
@RequiredArgsConstructor
public class UserNotificationSettingController implements UserNotificationSettingApi {

	private final SettingQueryService queryService;
	private final SettingCommandService commandService;

	@GetMapping
	public ApiResponse<NotificationSettingsResponse> getSettings(@LoginAccount CurrentAccount account) {
		return ApiResponse.success(queryService.getMySettings(account.accountId()));
	}

	@PatchMapping
	public ApiResponse<NotificationSettingsResponse> updateSettings(
		@LoginAccount CurrentAccount account,
		@Valid @RequestBody UpdateNotificationSettingsRequest request) {
		return ApiResponse.success(commandService.updateMySettings(account.accountId(), request));
	}
}
