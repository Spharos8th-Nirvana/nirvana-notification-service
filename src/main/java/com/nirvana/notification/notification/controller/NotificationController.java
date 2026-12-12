package com.nirvana.notification.notification.controller;

import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.nirvana.internalauth.AccountType;
import com.nirvana.internalauth.CurrentAccount;
import com.nirvana.internalauth.LoginAccount;
import com.nirvana.internalauth.RequireAccountType;
import com.nirvana.notification.common.request.PageQuery;
import com.nirvana.notification.common.response.ApiResponse;
import com.nirvana.notification.common.response.PageResponse;
import com.nirvana.notification.notification.dto.response.NotificationResponse;
import com.nirvana.notification.notification.dto.response.ReadAllResponse;
import com.nirvana.notification.notification.dto.response.UnreadCountResponse;
import com.nirvana.notification.notification.service.NotificationCommandService;
import com.nirvana.notification.notification.service.NotificationQueryService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 내 앱 알림함: 이용자와 사찰 운영자가 같은 주소로 자기 알림만 본다 (#8)
// 이용자·운영자 둘 다 쓰는 API 라 User·Operator 접두사를 붙이지 않았다. 관리자는 알림함이 없다
@RequireAccountType({AccountType.USER, AccountType.OPERATOR})
@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationController implements NotificationApi {

	private final NotificationQueryService queryService;
	private final NotificationCommandService commandService;

	@GetMapping
	public ApiResponse<PageResponse<NotificationResponse>> listNotifications(
		@LoginAccount CurrentAccount account,
		@Valid @ModelAttribute PageQuery pageQuery) {
		return ApiResponse.success(queryService.listMyNotifications(account.accountId(), pageQuery));
	}

	@GetMapping("/unread-count")
	public ApiResponse<UnreadCountResponse> countUnread(@LoginAccount CurrentAccount account) {
		return ApiResponse.success(queryService.countMyUnread(account.accountId()));
	}

	@GetMapping("/{notificationUuid}")
	public ApiResponse<NotificationResponse> getNotification(
		@LoginAccount CurrentAccount account,
		@PathVariable UUID notificationUuid) {
		return ApiResponse.success(queryService.getMyNotification(account.accountId(), notificationUuid));
	}

	@PatchMapping("/{notificationUuid}/read")
	public ApiResponse<NotificationResponse> readNotification(
		@LoginAccount CurrentAccount account,
		@PathVariable UUID notificationUuid) {
		return ApiResponse.success(commandService.readNotification(account.accountId(), notificationUuid));
	}

	@PatchMapping("/read-all")
	public ApiResponse<ReadAllResponse> readAllNotifications(@LoginAccount CurrentAccount account) {
		return ApiResponse.success(commandService.readAllNotifications(account.accountId()));
	}
}
