package com.nirvana.notification.setting.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.nirvana.internalauth.CurrentAccount;
import com.nirvana.notification.common.response.ApiResponse;
import com.nirvana.notification.setting.dto.request.UpdateNotificationSettingsRequest;
import com.nirvana.notification.setting.dto.response.NotificationSettingsResponse;

// UserNotificationSettingController 의 Swagger 문서. 매핑과 파라미터 검증은 컨트롤러에 둔다
@Tag(name = "알림 수신 설정", description = "접근 권한: USER. 로그인한 이용자의 수신 설정만 다룹니다.")
interface UserNotificationSettingApi {

	@Operation(summary = "내 수신 설정 조회",
		description = "알림 종류·채널별 수신 여부를 조회합니다.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "수신 설정 조회",
			useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
			description = "UNAUTHORIZED 또는 INVALID_INTERNAL_TOKEN"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
			description = "FORBIDDEN")
	})
	ApiResponse<NotificationSettingsResponse> getSettings(CurrentAccount account);

	@Operation(summary = "내 수신 설정 변경",
		description = "보낸 항목의 수신 여부를 바꿉니다. 거래 알림의 앱 알림함은 끌 수 없습니다.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "수신 설정 변경",
			useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
			description = "VALIDATION_FAILED, INVALID_REQUEST 또는 SETTING_NOT_CHANGEABLE"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
			description = "UNAUTHORIZED 또는 INVALID_INTERNAL_TOKEN"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
			description = "FORBIDDEN"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
			description = "CONFLICT")
	})
	ApiResponse<NotificationSettingsResponse> updateSettings(CurrentAccount account, UpdateNotificationSettingsRequest request);
}
