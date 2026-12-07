package com.nirvana.notification.template.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.nirvana.notification.common.enums.NotificationChannel;
import com.nirvana.notification.template.dto.request.ChangeTemplateActiveRequest;
import com.nirvana.notification.template.dto.request.CreateTemplateRequest;
import com.nirvana.notification.template.dto.request.UpdateTemplateRequest;
import com.nirvana.notification.template.dto.response.TemplateResponse;
import com.nirvana.notification.template.entity.NotificationTemplate;
import com.nirvana.notification.template.exception.TemplateErrorCode;
import com.nirvana.notification.template.repository.NotificationTemplateRepository;

@ExtendWith(MockitoExtension.class)
class TemplateCommandServiceTest {

	private static final UUID ADMIN = UUID.randomUUID();
	private static final CreateTemplateRequest CREATE = new CreateTemplateRequest(
		"AUTH_SIGNUP_CODE", NotificationChannel.EMAIL, "NIRVANA 회원가입 인증번호", "인증번호: {{code}}", true);

	@Mock
	private NotificationTemplateRepository templateRepository;
	@Mock
	private TemplateReader templateReader;
	@InjectMocks
	private TemplateCommandService templateCommandService;

	@Test
	void createTemplate_등록한_관리자를_남긴다() {
		given(templateRepository.save(any())).willAnswer(invocation -> invocation.getArgument(0));

		TemplateResponse response = templateCommandService.createTemplate(CREATE, ADMIN);

		assertThat(response.typeCode()).isEqualTo("AUTH_SIGNUP_CODE");
		assertThat(response.active()).isTrue();
		assertThat(response.templateUuid()).isNotBlank();
	}

	@Test
	void createTemplate_같은_종류와_채널이_있으면_409이고_저장하지_않는다() {
		given(templateRepository.existsByTypeCodeAndChannel("AUTH_SIGNUP_CODE", NotificationChannel.EMAIL))
			.willReturn(true);

		assertThatThrownBy(() -> templateCommandService.createTemplate(CREATE, ADMIN))
			.extracting("errorCode").isEqualTo(TemplateErrorCode.DUPLICATE_TEMPLATE);
		then(templateRepository).should(never()).save(any());
	}

	@Test
	void updateTemplate_제목과_본문만_바꾸고_수정한_관리자를_남긴다() {
		NotificationTemplate template = CREATE.toEntity(UUID.randomUUID().toString());
		UUID uuid = UUID.fromString(template.getUuid());
		given(templateReader.getTemplate(uuid)).willReturn(template);

		templateCommandService.updateTemplate(uuid, new UpdateTemplateRequest("새 제목", "새 본문 {{code}}"), ADMIN);

		assertThat(template.getTitle()).isEqualTo("새 제목");
		assertThat(template.getContent()).isEqualTo("새 본문 {{code}}");
		assertThat(template.getTypeCode()).isEqualTo("AUTH_SIGNUP_CODE");
		assertThat(template.getUpdatedBy()).isEqualTo(ADMIN.toString());
	}

	@Test
	void changeActive_사용_중지로_바꾼다() {
		NotificationTemplate template = CREATE.toEntity(UUID.randomUUID().toString());
		UUID uuid = UUID.fromString(template.getUuid());
		given(templateReader.getTemplate(uuid)).willReturn(template);

		TemplateResponse response = templateCommandService.changeActive(uuid, new ChangeTemplateActiveRequest(false),
			ADMIN);

		assertThat(response.active()).isFalse();
		assertThat(template.getUpdatedBy()).isEqualTo(ADMIN.toString());
	}
}
