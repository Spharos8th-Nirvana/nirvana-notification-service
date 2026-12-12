package com.nirvana.notification.delivery.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.nirvana.notification.common.response.ApiResponse;
import com.nirvana.notification.delivery.dto.request.SendNotificationRequest;
import com.nirvana.notification.delivery.dto.response.SendNotificationResponse;

// InternalDeliveryController 의 Swagger 문서. 매핑과 파라미터 검증은 컨트롤러에 둔다
@Tag(name = "내부 즉시 발송", description = "접근 권한: 내부 호출. Gateway 에 열지 않습니다.")
interface InternalDeliveryApi {

	@Operation(summary = "알림 즉시 발송",
		description = "템플릿에 값을 넣어 메일을 바로 보냅니다. 지금은 EMAIL 채널만 지원합니다.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "발송 성공",
			useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
			description = "VALIDATION_FAILED, INVALID_REQUEST, UNSUPPORTED_CHANNEL 또는 MISSING_MESSAGE_VARIABLE"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
			description = "INVALID_INTERNAL_TOKEN"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
			description = "TEMPLATE_NOT_AVAILABLE"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "503",
			description = "EMAIL_DELIVERY_FAILED")
	})
	ApiResponse<SendNotificationResponse> send(SendNotificationRequest request);
}
