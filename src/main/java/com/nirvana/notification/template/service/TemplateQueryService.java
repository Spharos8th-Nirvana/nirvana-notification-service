package com.nirvana.notification.template.service;

import java.util.UUID;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.nirvana.notification.common.request.PageQuery;
import com.nirvana.notification.common.response.PageResponse;
import com.nirvana.notification.template.dto.request.TemplateSearchRequest;
import com.nirvana.notification.template.dto.response.TemplateResponse;
import com.nirvana.notification.template.repository.NotificationTemplateRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TemplateQueryService {

	private static final Sort LATEST_FIRST = Sort.by(Sort.Direction.DESC, "id");

	private final NotificationTemplateRepository templateRepository;
	private final TemplateReader templateReader;

	public PageResponse<TemplateResponse> listTemplates(TemplateSearchRequest condition, PageQuery pageQuery) {
		return PageResponse.of(
			templateRepository.search(condition.typeCode(), condition.channel(), condition.active(),
				pageQuery.toPageable(LATEST_FIRST)),
			TemplateResponse::from);
	}

	public TemplateResponse getTemplate(UUID templateUuid) {
		return TemplateResponse.from(templateReader.getTemplate(templateUuid));
	}
}
