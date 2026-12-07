package com.nirvana.notification.template.service;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.nirvana.notification.common.exception.BusinessException;
import com.nirvana.notification.template.dto.request.ChangeTemplateActiveRequest;
import com.nirvana.notification.template.dto.request.CreateTemplateRequest;
import com.nirvana.notification.template.dto.request.UpdateTemplateRequest;
import com.nirvana.notification.template.dto.response.TemplateResponse;
import com.nirvana.notification.template.entity.NotificationTemplate;
import com.nirvana.notification.template.exception.TemplateErrorCode;
import com.nirvana.notification.template.repository.NotificationTemplateRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class TemplateCommandService {

	private final NotificationTemplateRepository templateRepository;
	private final TemplateReader templateReader;

	// 동시에 같은 조합을 등록하면 DB 유니크 키가 막고 공통 처리기가 409 로 응답한다
	public TemplateResponse createTemplate(CreateTemplateRequest request, UUID adminUuid) {
		if (templateRepository.existsByTypeCodeAndChannel(request.typeCode(), request.channel())) {
			throw new BusinessException(TemplateErrorCode.DUPLICATE_TEMPLATE);
		}
		NotificationTemplate template = templateRepository.save(request.toEntity(adminUuid.toString()));
		return TemplateResponse.from(template);
	}

	public TemplateResponse updateTemplate(UUID templateUuid, UpdateTemplateRequest request, UUID adminUuid) {
		NotificationTemplate template = templateReader.getTemplate(templateUuid);
		template.changeContent(request.title(), request.content(), adminUuid.toString());
		return TemplateResponse.from(template);
	}

	public TemplateResponse changeActive(UUID templateUuid, ChangeTemplateActiveRequest request, UUID adminUuid) {
		NotificationTemplate template = templateReader.getTemplate(templateUuid);
		template.changeActive(request.active(), adminUuid.toString());
		return TemplateResponse.from(template);
	}
}
