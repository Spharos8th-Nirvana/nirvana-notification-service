package com.nirvana.notification.common.request;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

// 목록 API 공통 페이지 조건. ?page=0&size=20 (program-temple 과 같은 규칙)
public record PageQuery(
	@Min(0) Integer page,
	@Min(1) @Max(MAX_SIZE) Integer size
) {

	public static final int DEFAULT_PAGE = 0;
	public static final int DEFAULT_SIZE = 20;
	public static final int MAX_SIZE = 100;

	public PageQuery {
		page = page == null ? DEFAULT_PAGE : page;
		size = size == null ? DEFAULT_SIZE : size;
	}

	public Pageable toPageable(Sort sort) {
		return PageRequest.of(page, size, sort);
	}
}
