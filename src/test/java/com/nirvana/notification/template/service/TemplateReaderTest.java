package com.nirvana.notification.template.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.nirvana.notification.common.enums.NotificationChannel;
import com.nirvana.notification.template.entity.NotificationTemplate;
import com.nirvana.notification.template.exception.TemplateErrorCode;
import com.nirvana.notification.template.repository.NotificationTemplateRepository;

@ExtendWith(MockitoExtension.class)
class TemplateReaderTest {

	private static final String TYPE = "AUTH_SIGNUP_CODE";

	@Mock
	private NotificationTemplateRepository templateRepository;
	@InjectMocks
	private TemplateReader templateReader;

	@Test
	void findActiveTemplate_사용중인_템플릿을_돌려준다() {
		NotificationTemplate template = template(true);
		given(templateRepository.findByTypeCodeAndChannel(TYPE, NotificationChannel.EMAIL))
			.willReturn(Optional.of(template));

		assertThat(templateReader.findActiveTemplate(TYPE, NotificationChannel.EMAIL)).contains(template);
	}

	@Test
	void findActiveTemplate_사용중지된_템플릿은_없는_것으로_본다() {
		given(templateRepository.findByTypeCodeAndChannel(TYPE, NotificationChannel.EMAIL))
			.willReturn(Optional.of(template(false)));

		assertThat(templateReader.findActiveTemplate(TYPE, NotificationChannel.EMAIL)).isEmpty();
	}

	@Test
	void getTemplate_없으면_404() {
		UUID uuid = UUID.randomUUID();
		given(templateRepository.findByUuid(uuid.toString())).willReturn(Optional.empty());

		assertThatThrownBy(() -> templateReader.getTemplate(uuid))
			.extracting("errorCode").isEqualTo(TemplateErrorCode.TEMPLATE_NOT_FOUND);
	}

	private NotificationTemplate template(boolean active) {
		return NotificationTemplate.builder()
			.typeCode(TYPE)
			.channel(NotificationChannel.EMAIL)
			.title("제목")
			.content("인증번호: {{code}}")
			.active(active)
			.createdBy(UUID.randomUUID().toString())
			.build();
	}
}
