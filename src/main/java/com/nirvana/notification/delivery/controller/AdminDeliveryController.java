package com.nirvana.notification.delivery.controller;

import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.nirvana.internalauth.AccountType;
import com.nirvana.internalauth.RequireAccountType;
import com.nirvana.notification.common.request.PageQuery;
import com.nirvana.notification.common.response.ApiResponse;
import com.nirvana.notification.common.response.PageResponse;
import com.nirvana.notification.delivery.dto.request.DeliverySearchRequest;
import com.nirvana.notification.delivery.dto.response.DeliveryResponse;
import com.nirvana.notification.delivery.service.DeliveryAdminCommandService;
import com.nirvana.notification.delivery.service.DeliveryQueryService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 플랫폼 관리자: 발송 이력 조회·재발송 (#9)
// [권한] ADMIN 계정 유형은 @RequireAccountType 으로 확인한다. 관리자 세부 역할은 아직 확인하지 않는다
@RequireAccountType(AccountType.ADMIN)
@RestController
@RequestMapping("/api/v1/admin/notification-deliveries")
@RequiredArgsConstructor
public class AdminDeliveryController {

	private final DeliveryQueryService deliveryQueryService;
	private final DeliveryAdminCommandService deliveryAdminCommandService;

	@GetMapping
	public ApiResponse<PageResponse<DeliveryResponse>> listDeliveries(
		@Valid @ModelAttribute DeliverySearchRequest condition,
		@Valid @ModelAttribute PageQuery pageQuery) {
		return ApiResponse.success(deliveryQueryService.listDeliveries(condition, pageQuery));
	}

	@GetMapping("/{deliveryUuid}")
	public ApiResponse<DeliveryResponse> getDelivery(@PathVariable UUID deliveryUuid) {
		return ApiResponse.success(deliveryQueryService.getDelivery(deliveryUuid));
	}

	@PostMapping("/{deliveryUuid}/resend")
	public ApiResponse<DeliveryResponse> resend(@PathVariable UUID deliveryUuid) {
		return ApiResponse.success(deliveryAdminCommandService.resend(deliveryUuid));
	}
}
