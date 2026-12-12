package com.nirvana.notification.notification.controller;

import java.util.UUID;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.nirvana.internalauth.CurrentAccount;
import com.nirvana.notification.common.request.PageQuery;
import com.nirvana.notification.common.response.ApiResponse;
import com.nirvana.notification.common.response.PageResponse;
import com.nirvana.notification.notification.dto.response.NotificationResponse;
import com.nirvana.notification.notification.dto.response.ReadAllResponse;
import com.nirvana.notification.notification.dto.response.UnreadCountResponse;

// NotificationController 의 Swagger 문서. 매핑과 파라미터 검증은 컨트롤러에 둔다
@Tag(name = "내 알림함", description = "접근 권한: USER·OPERATOR. 로그인한 사람의 앱 알림만 다룹니다.")
interface NotificationApi {

	@Operation(summary = "내 알림 목록 조회",
		description = "로그인한 사람의 알림을 최신순으로 페이지 단위로 조회합니다.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "알림 목록 조회",
			useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
			description = "VALIDATION_FAILED 또는 INVALID_REQUEST"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
			description = "UNAUTHORIZED 또는 INVALID_INTERNAL_TOKEN"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
			description = "FORBIDDEN")
	})
	ApiResponse<PageResponse<NotificationResponse>> listNotifications(CurrentAccount account, PageQuery pageQuery);

	@Operation(summary = "안 읽은 알림 수 조회",
		description = "알림 배지에 표시할 안 읽은 알림 수를 조회합니다.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "안 읽은 알림 수",
			useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
			description = "UNAUTHORIZED 또는 INVALID_INTERNAL_TOKEN"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
			description = "FORBIDDEN")
	})
	ApiResponse<UnreadCountResponse> countUnread(CurrentAccount account);

	@Operation(summary = "알림 상세 조회",
		description = "내 알림 한 건을 조회합니다. 남의 알림은 없는 알림과 같이 응답합니다.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "알림 상세 조회",
			useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
			description = "INVALID_REQUEST"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
			description = "UNAUTHORIZED 또는 INVALID_INTERNAL_TOKEN"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
			description = "FORBIDDEN"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
			description = "NOTIFICATION_NOT_FOUND")
	})
	ApiResponse<NotificationResponse> getNotification(CurrentAccount account, UUID notificationUuid);

	@Operation(summary = "알림 읽음 처리",
		description = "내 알림 한 건을 읽음으로 바꿉니다.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "읽음 처리",
			useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
			description = "INVALID_REQUEST"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
			description = "UNAUTHORIZED 또는 INVALID_INTERNAL_TOKEN"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
			description = "FORBIDDEN"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
			description = "NOTIFICATION_NOT_FOUND")
	})
	ApiResponse<NotificationResponse> readNotification(CurrentAccount account, UUID notificationUuid);

	@Operation(summary = "알림 전체 읽음 처리",
		description = "안 읽은 내 알림을 모두 읽음으로 바꿉니다.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "전체 읽음 처리",
			useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
			description = "UNAUTHORIZED 또는 INVALID_INTERNAL_TOKEN"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
			description = "FORBIDDEN")
	})
	ApiResponse<ReadAllResponse> readAllNotifications(CurrentAccount account);
}
