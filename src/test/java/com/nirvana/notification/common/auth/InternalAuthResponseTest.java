package com.nirvana.notification.common.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import com.nirvana.internalauth.AccountType;
import com.nirvana.internalauth.InternalAuthFilter;
import com.nirvana.internalauth.RequireAccountType;
import com.nirvana.notification.common.exception.GlobalExceptionHandler;

// 내부 인증 실패가 500 이 아니라 401·403 공통 오류 형식으로 나가는지 확인 (#14)
class InternalAuthResponseTest {

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.standaloneSetup(new TestController())
			.setControllerAdvice(new GlobalExceptionHandler())
			.addFilters(InternalAuthTestSupport.filter(GlobalExceptionHandler.class))
			.addInterceptors(InternalAuthTestSupport.accountTypeInterceptor())
			.build();
	}

	// 0.1.1: /internal/** 는 인증하지 않아 헤더가 없어도 지나간다 (게이트웨이가 internal 경로를 라우팅하지 않는다)
	@Test
	void 내부API_헤더없음_200() throws Exception {
		mockMvc.perform(post("/internal/test"))
			.andExpect(status().isOk());
	}

	// 헤더가 하나라도 있으면 값이 맞아야 한다. 틀린 시크릿은 401
	@Test
	void 내부API_틀린시크릿_401() throws Exception {
		mockMvc.perform(post("/internal/test").header(InternalAuthFilter.INTERNAL_TOKEN, "wrong-secret"))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.success").value(false))
			.andExpect(jsonPath("$.error.code").value("INVALID_INTERNAL_TOKEN"));
	}

	@Test
	void 내부API_시크릿있음_200() throws Exception {
		mockMvc.perform(post("/internal/test").with(InternalAuthTestSupport.internalCall()))
			.andExpect(status().isOk());
	}

	@Test
	void 보호API_비로그인_401() throws Exception {
		mockMvc.perform(get("/api/v1/test/admin"))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
	}

	@Test
	void 보호API_다른계정유형_403() throws Exception {
		mockMvc.perform(get("/api/v1/test/admin")
				.with(InternalAuthTestSupport.loginAs(UUID.randomUUID(), AccountType.USER)))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
	}

	@RestController
	static class TestController {

		@PostMapping("/internal/test")
		void internal() {
		}

		@RequireAccountType(AccountType.ADMIN)
		@GetMapping("/api/v1/test/admin")
		void adminOnly() {
		}
	}
}
