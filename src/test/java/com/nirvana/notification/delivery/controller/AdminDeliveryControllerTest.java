package com.nirvana.notification.delivery.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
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
import com.nirvana.notification.common.response.PageResponse;
import com.nirvana.notification.delivery.dto.response.DeliveryResponse;
import com.nirvana.notification.delivery.entity.DeliveryStatus;
import com.nirvana.notification.delivery.exception.DeliveryErrorCode;
import com.nirvana.notification.delivery.service.DeliveryAdminCommandService;
import com.nirvana.notification.delivery.service.DeliveryManualSendService;
import com.nirvana.notification.delivery.service.DeliveryQueryService;

class AdminDeliveryControllerTest {

	private static final String PATH = "/api/v1/admin/notification-deliveries";
	private static final UUID ADMIN = UUID.randomUUID();
	private static final String MANUAL_BODY = """
		{"address":"abcdef@gmail.com","subject":"(재) 안내","content":"다시 안내드립니다."}
		""";

	private final DeliveryQueryService queryService = mock(DeliveryQueryService.class);
	private final DeliveryAdminCommandService commandService = mock(DeliveryAdminCommandService.class);
	private final DeliveryManualSendService manualSendService = mock(DeliveryManualSendService.class);
	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
		validator.afterPropertiesSet();
		mockMvc = MockMvcBuilders.standaloneSetup(new AdminDeliveryController(queryService, commandService, manualSendService))
			.setControllerAdvice(new GlobalExceptionHandler())
			.addFilters(InternalAuthTestSupport.filter(GlobalExceptionHandler.class))
			.addInterceptors(InternalAuthTestSupport.accountTypeInterceptor())
			.setCustomArgumentResolvers(InternalAuthTestSupport.loginAccountResolver())
			.setValidator(validator)
			.build();
	}

	@Test
	void listDeliveries_관리자면_목록과_필터를_받는다() throws Exception {
		given(queryService.listDeliveries(any(), any()))
			.willReturn(new PageResponse<>(List.of(response(DeliveryStatus.FAILED)), 0, 20, 1, 1));

		mockMvc.perform(get(PATH + "?status=FAILED&from=2026-12-01T00:00:00Z")
				.with(InternalAuthTestSupport.loginAs(ADMIN, AccountType.ADMIN)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.content[0].status").value("FAILED"));
	}

	@Test
	void listDeliveries_관리자가_아니면_403() throws Exception {
		mockMvc.perform(get(PATH).with(InternalAuthTestSupport.loginAs(UUID.randomUUID(), AccountType.USER)))
			.andExpect(status().isForbidden());
	}

	@Test
	void getDelivery_없으면_404() throws Exception {
		UUID deliveryUuid = UUID.randomUUID();
		given(queryService.getDelivery(deliveryUuid))
			.willThrow(new BusinessException(DeliveryErrorCode.DELIVERY_NOT_FOUND));

		mockMvc.perform(get(PATH + "/" + deliveryUuid).with(InternalAuthTestSupport.loginAs(ADMIN, AccountType.ADMIN)))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.error.code").value("DELIVERY_NOT_FOUND"));
	}

	@Test
	void resend_성공하면_SUCCESS_이력을_돌려준다() throws Exception {
		UUID deliveryUuid = UUID.randomUUID();
		given(commandService.resend(deliveryUuid)).willReturn(response(DeliveryStatus.SUCCESS));

		mockMvc.perform(post(PATH + "/" + deliveryUuid + "/resend")
				.with(InternalAuthTestSupport.loginAs(ADMIN, AccountType.ADMIN)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.status").value("SUCCESS"));
	}

	@Test
	void resend_이미_성공한_건이면_409() throws Exception {
		UUID deliveryUuid = UUID.randomUUID();
		given(commandService.resend(deliveryUuid))
			.willThrow(new BusinessException(DeliveryErrorCode.ALREADY_DELIVERED));

		mockMvc.perform(post(PATH + "/" + deliveryUuid + "/resend")
				.with(InternalAuthTestSupport.loginAs(ADMIN, AccountType.ADMIN)))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.error.code").value("ALREADY_DELIVERED"));
	}

	private DeliveryResponse response(DeliveryStatus status) {
		return new DeliveryResponse(UUID.randomUUID().toString(), UUID.randomUUID().toString(),
			UUID.randomUUID().toString(), "BOOKING_CONFIRMED", null, NotificationChannel.IN_APP, status, null, null,
			null, null);
	}

	@Test
	void manualSend_관리자면_보낸_결과를_돌려준다() throws Exception {
		given(manualSendService.send(any(), eq(ADMIN))).willReturn(response(DeliveryStatus.SUCCESS));

		mockMvc.perform(post(PATH + "/manual-send").with(InternalAuthTestSupport.loginAs(ADMIN, AccountType.ADMIN))
				.contentType(MediaType.APPLICATION_JSON).content(MANUAL_BODY))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.status").value("SUCCESS"));
	}

	@Test
	void manualSend_관리자가_아니면_403() throws Exception {
		mockMvc.perform(post(PATH + "/manual-send")
				.with(InternalAuthTestSupport.loginAs(UUID.randomUUID(), AccountType.USER))
				.contentType(MediaType.APPLICATION_JSON).content(MANUAL_BODY))
			.andExpect(status().isForbidden());
	}

	@Test
	void manualSend_제목에_줄바꿈이_있으면_400() throws Exception {
		String body = MANUAL_BODY.replace("(재) 안내", "(재)\\n안내");

		mockMvc.perform(post(PATH + "/manual-send").with(InternalAuthTestSupport.loginAs(ADMIN, AccountType.ADMIN))
				.contentType(MediaType.APPLICATION_JSON).content(body))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.error.details[0].field").value("subject"));
	}

	@Test
	void manualSend_메일이_실패하면_503() throws Exception {
		given(manualSendService.send(any(), eq(ADMIN)))
			.willThrow(new BusinessException(DeliveryErrorCode.EMAIL_DELIVERY_FAILED));

		mockMvc.perform(post(PATH + "/manual-send").with(InternalAuthTestSupport.loginAs(ADMIN, AccountType.ADMIN))
				.contentType(MediaType.APPLICATION_JSON).content(MANUAL_BODY))
			.andExpect(status().isServiceUnavailable())
			.andExpect(jsonPath("$.error.code").value("EMAIL_DELIVERY_FAILED"));
	}
}
