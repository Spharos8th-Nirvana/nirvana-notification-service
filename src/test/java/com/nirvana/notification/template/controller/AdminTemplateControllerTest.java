package com.nirvana.notification.template.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import com.nirvana.internalauth.AccountType;
import com.nirvana.notification.common.auth.InternalAuthTestSupport;
import com.nirvana.notification.common.enums.NotificationChannel;
import com.nirvana.notification.common.exception.BusinessException;
import com.nirvana.notification.common.exception.GlobalExceptionHandler;
import com.nirvana.notification.template.dto.response.TemplateResponse;
import com.nirvana.notification.template.exception.TemplateErrorCode;
import com.nirvana.notification.template.service.TemplateCommandService;
import com.nirvana.notification.template.service.TemplateQueryService;

class AdminTemplateControllerTest {

	private static final String PATH = "/api/v1/admin/notification-templates";
	private static final UUID ADMIN = UUID.randomUUID();
	private static final String CREATE_BODY = """
		{"typeCode":"AUTH_SIGNUP_CODE","channel":"EMAIL","title":"NIRVANA 회원가입 인증번호",
		 "content":"인증번호: {{code}}","active":true}
		""";

	private final TemplateCommandService commandService = mock(TemplateCommandService.class);
	private final TemplateQueryService queryService = mock(TemplateQueryService.class);
	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
		validator.afterPropertiesSet();
		mockMvc = MockMvcBuilders.standaloneSetup(new AdminTemplateController(commandService, queryService))
			.setControllerAdvice(new GlobalExceptionHandler())
			.addFilters(InternalAuthTestSupport.filter(GlobalExceptionHandler.class))
			.addInterceptors(InternalAuthTestSupport.accountTypeInterceptor())
			.setCustomArgumentResolvers(InternalAuthTestSupport.loginAccountResolver())
			.setValidator(validator)
			.build();
	}

	@Test
	void createTemplate_관리자면_201() throws Exception {
		given(commandService.createTemplate(any(), eq(ADMIN))).willReturn(response(true));

		mockMvc.perform(post(PATH).with(InternalAuthTestSupport.loginAs(ADMIN, AccountType.ADMIN))
				.contentType(MediaType.APPLICATION_JSON).content(CREATE_BODY))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.data.typeCode").value("AUTH_SIGNUP_CODE"));
	}

	@Test
	void createTemplate_관리자가_아니면_403() throws Exception {
		mockMvc.perform(post(PATH).with(InternalAuthTestSupport.loginAs(UUID.randomUUID(), AccountType.USER))
				.contentType(MediaType.APPLICATION_JSON).content(CREATE_BODY))
			.andExpect(status().isForbidden());
	}

	@Test
	void createTemplate_같은_종류와_채널이면_409() throws Exception {
		given(commandService.createTemplate(any(), eq(ADMIN)))
			.willThrow(new BusinessException(TemplateErrorCode.DUPLICATE_TEMPLATE));

		mockMvc.perform(post(PATH).with(InternalAuthTestSupport.loginAs(ADMIN, AccountType.ADMIN))
				.contentType(MediaType.APPLICATION_JSON).content(CREATE_BODY))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.error.code").value("DUPLICATE_TEMPLATE"));
	}

	@Test
	void createTemplate_제목이_비면_400() throws Exception {
		String body = CREATE_BODY.replace("NIRVANA 회원가입 인증번호", "");

		mockMvc.perform(post(PATH).with(InternalAuthTestSupport.loginAs(ADMIN, AccountType.ADMIN))
				.contentType(MediaType.APPLICATION_JSON).content(body))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.error.details[0].field").value("title"));
	}

	@Test
	void changeActive_사용_중지() throws Exception {
		UUID templateUuid = UUID.randomUUID();
		given(commandService.changeActive(eq(templateUuid), any(), eq(ADMIN))).willReturn(response(false));

		mockMvc.perform(patch(PATH + "/" + templateUuid + "/active")
				.with(InternalAuthTestSupport.loginAs(ADMIN, AccountType.ADMIN))
				.contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.active").value(false));
	}

	private TemplateResponse response(boolean active) {
		return new TemplateResponse(UUID.randomUUID().toString(), "AUTH_SIGNUP_CODE", NotificationChannel.EMAIL,
			"NIRVANA 회원가입 인증번호", "인증번호: {{code}}", active, null, null);
	}
}
