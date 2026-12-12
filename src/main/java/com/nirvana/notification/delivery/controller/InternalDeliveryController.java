package com.nirvana.notification.delivery.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.nirvana.notification.common.response.ApiResponse;
import com.nirvana.notification.delivery.dto.request.SendNotificationRequest;
import com.nirvana.notification.delivery.dto.response.SendNotificationResponse;
import com.nirvana.notification.delivery.service.DeliveryCommandService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 서비스 간 즉시 발송. Gateway 에 열지 않는다 (컨벤션 07 /internal/**)
// 공통 내부 인증 필터가 X-Internal-Token 을 확인한다 (#14)
// [MVP 이후] 부르는 서비스 허용 목록(auth). 공통 시크릿 방식이라 지금은 호출 서비스를 구분할 수 없다
@RestController
@RequiredArgsConstructor
public class InternalDeliveryController implements InternalDeliveryApi {

	private final DeliveryCommandService deliveryCommandService;

	@PostMapping("/internal/notifications/send")
	@ResponseStatus(HttpStatus.CREATED)
	public ApiResponse<SendNotificationResponse> send(@Valid @RequestBody SendNotificationRequest request) {
		return ApiResponse.success(deliveryCommandService.send(request));
	}
}
