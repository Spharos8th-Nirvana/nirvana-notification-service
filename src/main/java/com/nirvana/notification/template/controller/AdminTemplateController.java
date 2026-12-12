package com.nirvana.notification.template.controller;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.nirvana.internalauth.AccountType;
import com.nirvana.internalauth.CurrentAccount;
import com.nirvana.internalauth.LoginAccount;
import com.nirvana.internalauth.RequireAccountType;
import com.nirvana.notification.common.request.PageQuery;
import com.nirvana.notification.common.response.ApiResponse;
import com.nirvana.notification.common.response.PageResponse;
import com.nirvana.notification.template.dto.request.ChangeTemplateActiveRequest;
import com.nirvana.notification.template.dto.request.CreateTemplateRequest;
import com.nirvana.notification.template.dto.request.TemplateSearchRequest;
import com.nirvana.notification.template.dto.request.UpdateTemplateRequest;
import com.nirvana.notification.template.dto.response.TemplateResponse;
import com.nirvana.notification.template.service.TemplateCommandService;
import com.nirvana.notification.template.service.TemplateQueryService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 플랫폼 관리자: 알림 템플릿 관리 (#6)
// [권한] ADMIN 계정 유형은 @RequireAccountType 으로 확인한다. 관리자 세부 역할은 아직 확인하지 않는다
@RequireAccountType(AccountType.ADMIN)
@RestController
@RequestMapping("/api/v1/admin/notification-templates")
@RequiredArgsConstructor
public class AdminTemplateController implements AdminTemplateApi {

	private final TemplateCommandService templateCommandService;
	private final TemplateQueryService templateQueryService;

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public ApiResponse<TemplateResponse> createTemplate(
		@LoginAccount CurrentAccount admin,
		@Valid @RequestBody CreateTemplateRequest request) {
		return ApiResponse.success(templateCommandService.createTemplate(request, admin.accountId()));
	}

	@GetMapping
	public ApiResponse<PageResponse<TemplateResponse>> listTemplates(
		@Valid @ModelAttribute TemplateSearchRequest condition,
		@Valid @ModelAttribute PageQuery pageQuery) {
		return ApiResponse.success(templateQueryService.listTemplates(condition, pageQuery));
	}

	@GetMapping("/{templateUuid}")
	public ApiResponse<TemplateResponse> getTemplate(@PathVariable UUID templateUuid) {
		return ApiResponse.success(templateQueryService.getTemplate(templateUuid));
	}

	@PutMapping("/{templateUuid}")
	public ApiResponse<TemplateResponse> updateTemplate(
		@LoginAccount CurrentAccount admin,
		@PathVariable UUID templateUuid,
		@Valid @RequestBody UpdateTemplateRequest request) {
		return ApiResponse.success(templateCommandService.updateTemplate(templateUuid, request, admin.accountId()));
	}

	@PatchMapping("/{templateUuid}/active")
	public ApiResponse<TemplateResponse> changeActive(
		@LoginAccount CurrentAccount admin,
		@PathVariable UUID templateUuid,
		@Valid @RequestBody ChangeTemplateActiveRequest request) {
		return ApiResponse.success(templateCommandService.changeActive(templateUuid, request, admin.accountId()));
	}
}
