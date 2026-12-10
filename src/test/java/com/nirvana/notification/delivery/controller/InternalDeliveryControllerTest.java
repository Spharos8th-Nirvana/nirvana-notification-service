package com.nirvana.notification.delivery.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import com.nirvana.internalauth.InternalAuthFilter;
import com.nirvana.notification.common.auth.InternalAuthTestSupport;
import com.nirvana.notification.common.exception.BusinessException;
import com.nirvana.notification.common.exception.GlobalExceptionHandler;
import com.nirvana.notification.delivery.dto.response.SendNotificationResponse;
import com.nirvana.notification.delivery.exception.DeliveryErrorCode;
import com.nirvana.notification.delivery.service.DeliveryCommandService;

class InternalDeliveryControllerTest {

	private static final String PATH = "/internal/notifications/send";
	private static final String VALID_BODY = """
		{"typeCode":"AUTH_SIGNUP_CODE","channel":"EMAIL","address":"abcdef@gmail.com",
		 "receiverUuid":null,"variables":{"code":"482913"}}
		""";

	private final DeliveryCommandService service = mock(DeliveryCommandService.class);
	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
		validator.afterPropertiesSet();
		mockMvc = MockMvcBuilders.standaloneSetup(new InternalDeliveryController(service))
			.setControllerAdvice(new GlobalExceptionHandler())
			.addFilters(InternalAuthTestSupport.filter(GlobalExceptionHandler.class))
			.addInterceptors(InternalAuthTestSupport.accountTypeInterceptor())
			.setValidator(validator)
			.build();
	}

	@Test
	void send_정상요청_201() throws Exception {
		given(service.send(any())).willReturn(new SendNotificationResponse("delivery-uuid"));

		mockMvc.perform(post(PATH).with(InternalAuthTestSupport.internalCall())
				.contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.success").value(true))
			.andExpect(jsonPath("$.data.deliveryUuid").value("delivery-uuid"));
	}

	// 0.1.1: /internal/** 는 인증하지 않아 헤더 없이도 호출된다
	@Test
	void send_헤더없음_201() throws Exception {
		given(service.send(any())).willReturn(new SendNotificationResponse("delivery-uuid"));

		mockMvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
			.andExpect(status().isCreated());
	}

	@Test
	void send_틀린시크릿_401() throws Exception {
		mockMvc.perform(post(PATH).header(InternalAuthFilter.INTERNAL_TOKEN, "wrong-secret")
				.contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.error.code").value("INVALID_INTERNAL_TOKEN"));
	}

	@Test
	void send_이메일형식오류_400() throws Exception {
		String body = VALID_BODY.replace("abcdef@gmail.com", "not-an-email");

		mockMvc.perform(post(PATH).with(InternalAuthTestSupport.internalCall())
				.contentType(MediaType.APPLICATION_JSON).content(body))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
			.andExpect(jsonPath("$.error.details[0].field").value("address"));
	}

	@Test
	void send_SMTP실패_503() throws Exception {
		given(service.send(any())).willThrow(new BusinessException(DeliveryErrorCode.EMAIL_DELIVERY_FAILED));

		mockMvc.perform(post(PATH).with(InternalAuthTestSupport.internalCall())
				.contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
			.andExpect(status().isServiceUnavailable())
			.andExpect(jsonPath("$.error.code").value("EMAIL_DELIVERY_FAILED"));
	}
}
