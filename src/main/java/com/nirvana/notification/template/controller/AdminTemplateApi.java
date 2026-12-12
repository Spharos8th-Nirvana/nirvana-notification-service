package com.nirvana.notification.template.controller;

import java.util.UUID;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.nirvana.internalauth.CurrentAccount;
import com.nirvana.notification.common.request.PageQuery;
import com.nirvana.notification.common.response.ApiResponse;
import com.nirvana.notification.common.response.PageResponse;
import com.nirvana.notification.template.dto.request.ChangeTemplateActiveRequest;
import com.nirvana.notification.template.dto.request.CreateTemplateRequest;
import com.nirvana.notification.template.dto.request.TemplateSearchRequest;
import com.nirvana.notification.template.dto.request.UpdateTemplateRequest;
import com.nirvana.notification.template.dto.response.TemplateResponse;

// AdminTemplateController 의 Swagger 문서. 매핑과 파라미터 검증은 컨트롤러에 둔다
@Tag(name = "관리자 알림 템플릿", description = "접근 권한: ADMIN. 알림 템플릿 등록, 조회, 수정, 사용 여부 변경.")
interface AdminTemplateApi {

	@Operation(summary = "템플릿 등록",
		description = "알림 종류·채널별 템플릿을 등록합니다. 같은 종류·채널은 하나만 둡니다.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "템플릿 등록",
			useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
			description = "VALIDATION_FAILED 또는 INVALID_REQUEST"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
			description = "UNAUTHORIZED 또는 INVALID_INTERNAL_TOKEN"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
			description = "FORBIDDEN"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
			description = "DUPLICATE_TEMPLATE 또는 CONFLICT")
	})
	ApiResponse<TemplateResponse> createTemplate(CurrentAccount admin, CreateTemplateRequest request);

	@Operation(summary = "템플릿 목록 조회",
		description = "조건에 맞는 템플릿을 페이지 단위로 조회합니다.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "템플릿 목록",
			useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
			description = "VALIDATION_FAILED 또는 INVALID_REQUEST"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
			description = "UNAUTHORIZED 또는 INVALID_INTERNAL_TOKEN"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
			description = "FORBIDDEN")
	})
	ApiResponse<PageResponse<TemplateResponse>> listTemplates(TemplateSearchRequest condition, PageQuery pageQuery);

	@Operation(summary = "템플릿 상세 조회",
		description = "템플릿 한 건을 조회합니다.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "템플릿 상세",
			useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
			description = "INVALID_REQUEST"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
			description = "UNAUTHORIZED 또는 INVALID_INTERNAL_TOKEN"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
			description = "FORBIDDEN"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
			description = "TEMPLATE_NOT_FOUND")
	})
	ApiResponse<TemplateResponse> getTemplate(UUID templateUuid);

	@Operation(summary = "템플릿 수정",
		description = "템플릿의 제목과 본문을 수정합니다.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "템플릿 수정",
			useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
			description = "VALIDATION_FAILED 또는 INVALID_REQUEST"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
			description = "UNAUTHORIZED 또는 INVALID_INTERNAL_TOKEN"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
			description = "FORBIDDEN"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
			description = "TEMPLATE_NOT_FOUND")
	})
	ApiResponse<TemplateResponse> updateTemplate(CurrentAccount admin, UUID templateUuid, UpdateTemplateRequest request);

	@Operation(summary = "템플릿 사용 여부 변경",
		description = "템플릿을 사용하거나 중지합니다. 중지한 템플릿으로는 알림을 보내지 않습니다.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "사용 여부 변경",
			useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
			description = "VALIDATION_FAILED 또는 INVALID_REQUEST"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
			description = "UNAUTHORIZED 또는 INVALID_INTERNAL_TOKEN"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
			description = "FORBIDDEN"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
			description = "TEMPLATE_NOT_FOUND")
	})
	ApiResponse<TemplateResponse> changeActive(CurrentAccount admin, UUID templateUuid, ChangeTemplateActiveRequest request);
}
