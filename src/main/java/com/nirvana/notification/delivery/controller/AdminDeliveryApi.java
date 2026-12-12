package com.nirvana.notification.delivery.controller;

import java.util.UUID;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.nirvana.internalauth.CurrentAccount;
import com.nirvana.notification.common.request.PageQuery;
import com.nirvana.notification.common.response.ApiResponse;
import com.nirvana.notification.common.response.PageResponse;
import com.nirvana.notification.delivery.dto.request.DeliverySearchRequest;
import com.nirvana.notification.delivery.dto.request.ManualSendRequest;
import com.nirvana.notification.delivery.dto.response.DeliveryResponse;

// AdminDeliveryController 의 Swagger 문서. 매핑과 파라미터 검증은 컨트롤러에 둔다
@Tag(name = "관리자 발송 이력", description = "접근 권한: ADMIN. 알림 발송 이력 조회, 재발송, 메일 수동 발송.")
interface AdminDeliveryApi {

	@Operation(summary = "발송 이력 목록 조회",
		description = "상태·알림 종류·채널·기간(from 이상 to 이하, UTC)으로 발송 이력을 조회합니다.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "발송 이력 목록",
			useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
			description = "VALIDATION_FAILED 또는 INVALID_REQUEST"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
			description = "UNAUTHORIZED 또는 INVALID_INTERNAL_TOKEN"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
			description = "FORBIDDEN")
	})
	ApiResponse<PageResponse<DeliveryResponse>> listDeliveries(DeliverySearchRequest condition, PageQuery pageQuery);

	@Operation(summary = "발송 이력 상세 조회",
		description = "발송 이력 한 건을 조회합니다.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "발송 이력 상세",
			useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
			description = "INVALID_REQUEST"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
			description = "UNAUTHORIZED 또는 INVALID_INTERNAL_TOKEN"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
			description = "FORBIDDEN"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
			description = "DELIVERY_NOT_FOUND")
	})
	ApiResponse<DeliveryResponse> getDelivery(UUID deliveryUuid);

	@Operation(summary = "앱 알림 재발송",
		description = "실패한 앱 알림만 다시 처리합니다. 메일은 수동 발송을 사용합니다.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "재발송 처리",
			useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
			description = "INVALID_REQUEST"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
			description = "UNAUTHORIZED 또는 INVALID_INTERNAL_TOKEN"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
			description = "FORBIDDEN"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
			description = "DELIVERY_NOT_FOUND"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
			description = "ALREADY_DELIVERED, RESEND_NOT_SUPPORTED 또는 RESEND_TARGET_MISSING")
	})
	ApiResponse<DeliveryResponse> resend(UUID deliveryUuid);

	@Operation(summary = "메일 수동 발송",
		description = "관리자가 받는 주소·제목·본문을 입력해 새 메일을 보냅니다. 새 발송 이력이 남습니다.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "메일 발송",
			useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
			description = "VALIDATION_FAILED 또는 INVALID_REQUEST"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
			description = "UNAUTHORIZED 또는 INVALID_INTERNAL_TOKEN"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
			description = "FORBIDDEN"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "503",
			description = "EMAIL_DELIVERY_FAILED")
	})
	ApiResponse<DeliveryResponse> manualSend(CurrentAccount admin, ManualSendRequest request);
}
