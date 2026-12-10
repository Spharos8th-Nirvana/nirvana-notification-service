package com.nirvana.notification.delivery.service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.nirvana.notification.common.request.PageQuery;
import com.nirvana.notification.common.response.PageResponse;
import com.nirvana.notification.delivery.dto.request.DeliverySearchRequest;
import com.nirvana.notification.delivery.dto.response.DeliveryResponse;
import com.nirvana.notification.delivery.repository.NotificationDeliveryRepository;

import lombok.RequiredArgsConstructor;

// 관리자 발송 이력 조회 (#9)
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DeliveryQueryService {

	private static final Sort LATEST_FIRST = Sort.by(Sort.Direction.DESC, "id");

	private final NotificationDeliveryRepository deliveryRepository;
	private final DeliveryReader deliveryReader;

	public PageResponse<DeliveryResponse> listDeliveries(DeliverySearchRequest condition, PageQuery pageQuery) {
		return PageResponse.of(
			deliveryRepository.search(condition.status(), condition.typeCode(), condition.channel(),
				toUtc(condition.from()), toUtc(condition.to()), pageQuery.toPageable(LATEST_FIRST)),
			DeliveryResponse::from);
	}

	public DeliveryResponse getDelivery(UUID deliveryUuid) {
		return DeliveryResponse.from(deliveryReader.getDelivery(deliveryUuid));
	}

	// DATETIME 칸은 UTC 로 저장하므로 같은 기준으로 맞춘다
	private LocalDateTime toUtc(Instant instant) {
		return instant == null ? null : LocalDateTime.ofInstant(instant, ZoneOffset.UTC);
	}
}
