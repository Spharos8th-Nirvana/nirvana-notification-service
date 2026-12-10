package com.nirvana.notification.delivery.service;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.nirvana.notification.common.exception.BusinessException;
import com.nirvana.notification.common.time.UtcDateTimes;
import com.nirvana.notification.delivery.dto.response.DeliveryResponse;
import com.nirvana.notification.delivery.entity.DeliveryStatus;
import com.nirvana.notification.delivery.entity.NotificationDelivery;
import com.nirvana.notification.delivery.exception.DeliveryErrorCode;
import com.nirvana.notification.delivery.repository.NotificationDeliveryRepository;
import com.nirvana.notification.notification.service.NotificationReader;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

// 관리자 재발송 (#9)
// 앱 알림은 MongoDB 에 문서가 저장되면 도착한 것이다. FAILED 로 남은 이력은 그 문서가 있는지 확인해 SUCCESS 로 바로잡는다
// 메일은 받는 주소 원문과 본문을 저장하지 않아서 다시 보낼 수 없다 (12/09 결정: 앱 알림만 재발송)
// [MVP 이후] 메일 재발송은 받는 주소·변수 저장(DDL 변경)이 필요해 이번 범위에서 뺐다
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class DeliveryAdminCommandService {

	private final DeliveryReader deliveryReader;
	private final NotificationDeliveryRepository deliveryRepository;
	private final NotificationReader notificationReader;

	public DeliveryResponse resend(UUID deliveryUuid) {
		NotificationDelivery delivery = deliveryReader.getDelivery(deliveryUuid);
		validateResendable(delivery);
		delivery.markDelivered(UtcDateTimes.now());
		log.info("Delivery resent. deliveryUuid={} type={}", delivery.getUuid(), delivery.getTypeCode());
		return DeliveryResponse.from(delivery);
	}

	// 이미 도착한 건은 다시 보내지 않는다. 같은 알림에 SUCCESS 이력이 따로 있어도 마찬가지 (중복 도착 방지)
	private void validateResendable(NotificationDelivery delivery) {
		if (delivery.getStatus() == DeliveryStatus.SUCCESS) {
			throw new BusinessException(DeliveryErrorCode.ALREADY_DELIVERED);
		}
		if (delivery.getStatus() != DeliveryStatus.FAILED || delivery.getNotificationUuid() == null) {
			throw new BusinessException(DeliveryErrorCode.RESEND_NOT_SUPPORTED);
		}
		if (deliveryRepository.existsByNotificationUuidAndStatus(delivery.getNotificationUuid(),
			DeliveryStatus.SUCCESS)) {
			throw new BusinessException(DeliveryErrorCode.ALREADY_DELIVERED);
		}
		if (!notificationReader.exists(delivery.getNotificationUuid())) {
			throw new BusinessException(DeliveryErrorCode.RESEND_TARGET_MISSING);
		}
	}
}
