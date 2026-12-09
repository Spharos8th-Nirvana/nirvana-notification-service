package com.nirvana.notification.delivery.service;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.nirvana.notification.common.exception.BusinessException;
import com.nirvana.notification.delivery.entity.NotificationDelivery;
import com.nirvana.notification.delivery.exception.DeliveryErrorCode;
import com.nirvana.notification.delivery.repository.NotificationDeliveryRepository;

import lombok.RequiredArgsConstructor;

// 발송 이력 한 건을 찾는다. 없으면 예외 (#9)
@Component
@RequiredArgsConstructor
public class DeliveryReader {

	private final NotificationDeliveryRepository deliveryRepository;

	public NotificationDelivery getDelivery(UUID deliveryUuid) {
		return deliveryRepository.findByUuid(deliveryUuid.toString())
			.orElseThrow(() -> new BusinessException(DeliveryErrorCode.DELIVERY_NOT_FOUND));
	}
}
