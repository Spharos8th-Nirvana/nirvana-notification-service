package com.nirvana.notification.template.service;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.nirvana.notification.common.enums.NotificationChannel;
import com.nirvana.notification.common.exception.BusinessException;
import com.nirvana.notification.template.entity.NotificationTemplate;
import com.nirvana.notification.template.exception.TemplateErrorCode;
import com.nirvana.notification.template.repository.NotificationTemplateRepository;

import lombok.RequiredArgsConstructor;

// 템플릿 한 건을 찾는다. 발송(delivery)도 이 Reader 로만 템플릿을 읽는다
@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TemplateReader {

	private final NotificationTemplateRepository templateRepository;

	public NotificationTemplate getTemplate(UUID templateUuid) {
		return templateRepository.findByUuid(templateUuid.toString())
			.orElseThrow(() -> new BusinessException(TemplateErrorCode.TEMPLATE_NOT_FOUND));
	}

	// 사용 중지된 템플릿은 없는 것으로 본다. 발송하지 않고 이력에 SKIPPED 를 남긴다 (#6)
	public Optional<NotificationTemplate> findActiveTemplate(String typeCode, NotificationChannel channel) {
		return templateRepository.findByTypeCodeAndChannel(typeCode, channel)
			.filter(NotificationTemplate::isActive);
	}
}
