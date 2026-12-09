package com.nirvana.notification.notification.controller;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import com.nirvana.internalauth.AccountType;
import com.nirvana.notification.common.auth.InternalAuthTestSupport;
import com.nirvana.notification.common.exception.BusinessException;
import com.nirvana.notification.common.exception.GlobalExceptionHandler;
import com.nirvana.notification.common.request.PageQuery;
import com.nirvana.notification.common.response.PageResponse;
import com.nirvana.notification.notification.dto.response.NotificationResponse;
import com.nirvana.notification.notification.dto.response.ReadAllResponse;
import com.nirvana.notification.notification.dto.response.UnreadCountResponse;
import com.nirvana.notification.notification.entity.NotificationTargetType;
import com.nirvana.notification.notification.exception.NotificationErrorCode;
import com.nirvana.notification.notification.service.NotificationCommandService;
import com.nirvana.notification.notification.service.NotificationQueryService;

class NotificationControllerTest {

	private static final String PATH = "/api/v1/notifications";
	private static final UUID ME = UUID.randomUUID();

	private final NotificationQueryService queryService = mock(NotificationQueryService.class);
	private final NotificationCommandService commandService = mock(NotificationCommandService.class);
	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
		validator.afterPropertiesSet();
		mockMvc = MockMvcBuilders.standaloneSetup(new NotificationController(queryService, commandService))
			.setControllerAdvice(new GlobalExceptionHandler())
			.addFilters(InternalAuthTestSupport.filter(GlobalExceptionHandler.class))
			.addInterceptors(InternalAuthTestSupport.accountTypeInterceptor())
			.setCustomArgumentResolvers(InternalAuthTestSupport.loginAccountResolver())
			.setValidator(validator)
			.build();
	}

	@Test
	void listNotifications_이용자는_내_알림_목록_200() throws Exception {
		given(queryService.listMyNotifications(ME, new PageQuery(null, null)))
			.willReturn(new PageResponse<>(List.of(response(false)), 0, 20, 1, 1));

		mockMvc.perform(get(PATH).with(InternalAuthTestSupport.loginAs(ME, AccountType.USER)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.content[0].typeCode").value("BOOKING_CONFIRMED"))
			.andExpect(jsonPath("$.data.content[0].read").value(false));
	}

	@Test
	void listNotifications_운영자도_자기_알림을_본다() throws Exception {
		given(queryService.listMyNotifications(ME, new PageQuery(null, null)))
			.willReturn(new PageResponse<>(List.of(), 0, 20, 0, 0));

		mockMvc.perform(get(PATH).with(InternalAuthTestSupport.loginAs(ME, AccountType.OPERATOR)))
			.andExpect(status().isOk());
	}

	@Test
	void listNotifications_관리자는_403() throws Exception {
		mockMvc.perform(get(PATH).with(InternalAuthTestSupport.loginAs(ME, AccountType.ADMIN)))
			.andExpect(status().isForbidden());
	}

	@Test
	void listNotifications_로그인_정보가_없으면_401() throws Exception {
		mockMvc.perform(get(PATH).with(InternalAuthTestSupport.internalCall()))
			.andExpect(status().isUnauthorized());
	}

	@Test
	void listNotifications_size가_너무_크면_400() throws Exception {
		mockMvc.perform(get(PATH + "?size=101").with(InternalAuthTestSupport.loginAs(ME, AccountType.USER)))
			.andExpect(status().isBadRequest());
	}

	@Test
	void countUnread_안_읽은_개수_200() throws Exception {
		given(queryService.countMyUnread(ME)).willReturn(new UnreadCountResponse(4));

		mockMvc.perform(get(PATH + "/unread-count").with(InternalAuthTestSupport.loginAs(ME, AccountType.USER)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.unreadCount").value(4));
	}

	@Test
	void getNotification_남의_알림이면_404() throws Exception {
		UUID notificationUuid = UUID.randomUUID();
		given(queryService.getMyNotification(ME, notificationUuid))
			.willThrow(new BusinessException(NotificationErrorCode.NOTIFICATION_NOT_FOUND));

		mockMvc.perform(get(PATH + "/" + notificationUuid)
				.with(InternalAuthTestSupport.loginAs(ME, AccountType.USER)))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.error.code").value("NOTIFICATION_NOT_FOUND"));
	}

	@Test
	void getNotification_uuid_형식이_아니면_400() throws Exception {
		mockMvc.perform(get(PATH + "/abc").with(InternalAuthTestSupport.loginAs(ME, AccountType.USER)))
			.andExpect(status().isBadRequest());
	}

	@Test
	void readNotification_읽음_처리_200() throws Exception {
		UUID notificationUuid = UUID.randomUUID();
		given(commandService.readNotification(ME, notificationUuid)).willReturn(response(true));

		mockMvc.perform(patch(PATH + "/" + notificationUuid + "/read")
				.with(InternalAuthTestSupport.loginAs(ME, AccountType.USER)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.read").value(true));
	}

	@Test
	void readNotification_남의_알림이면_404() throws Exception {
		UUID notificationUuid = UUID.randomUUID();
		given(commandService.readNotification(ME, notificationUuid))
			.willThrow(new BusinessException(NotificationErrorCode.NOTIFICATION_NOT_FOUND));

		mockMvc.perform(patch(PATH + "/" + notificationUuid + "/read")
				.with(InternalAuthTestSupport.loginAs(ME, AccountType.USER)))
			.andExpect(status().isNotFound());
	}

	@Test
	void readAllNotifications_전체_읽음_200() throws Exception {
		given(commandService.readAllNotifications(ME)).willReturn(new ReadAllResponse(3));

		mockMvc.perform(patch(PATH + "/read-all").with(InternalAuthTestSupport.loginAs(ME, AccountType.USER)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.updatedCount").value(3));
	}

	private NotificationResponse response(boolean read) {
		return new NotificationResponse(UUID.randomUUID().toString(), "BOOKING_CONFIRMED", "예약 확정",
			"예약이 확정되었습니다.", NotificationTargetType.BOOKING, UUID.randomUUID().toString(), read,
			read ? Instant.now() : null, Instant.now());
	}
}
