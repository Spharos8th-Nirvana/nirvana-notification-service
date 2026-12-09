package com.nirvana.notification.delivery.service;

import org.springframework.stereotype.Component;

import com.nirvana.notification.common.enums.NotificationChannel;
import com.nirvana.notification.common.time.UtcDateTimes;
import com.nirvana.notification.delivery.entity.DeliveryStatus;
import com.nirvana.notification.delivery.entity.NotificationDelivery;
import com.nirvana.notification.delivery.repository.NotificationDeliveryRepository;

import lombok.RequiredArgsConstructor;

// 앱 알림의 발송 결과(성공·건너뜀)를 발송 이력에 남긴다. 다른 기능(notification)은 이 클래스로만 이력을 쓴다
// 호출한 쪽 트랜잭션에 함께 묶인다
@Component
@RequiredArgsConstructor
public class DeliveryHistoryRecorder {

	// 수신 설정이 꺼져 있어서 보내지 않은 경우의 사유 (DDL 주석: SKIPPED = 템플릿 없음·비활성·수신 거부)
	public static final String RECEIVE_DISABLED = "RECEIVE_DISABLED";

	private final NotificationDeliveryRepository deliveryRepository;

	// 앱 알림이 저장된 것을 성공으로 남긴다 (#9). 알림 저장과 같은 트랜잭션에 묶인다
	public void recordSuccess(String notificationUuid, String receiverUuid, String typeCode,
		NotificationChannel channel) {
		deliveryRepository.save(NotificationDelivery.builder()
			.notificationUuid(notificationUuid)
			.receiverUuid(receiverUuid)
			.typeCode(typeCode)
			.channel(channel)
			.status(DeliveryStatus.SUCCESS)
			.sentAt(UtcDateTimes.now())
			.build());
	}

	public void recordSkipped(String receiverUuid, String typeCode, NotificationChannel channel, String reason) {
		deliveryRepository.save(NotificationDelivery.builder()
			.receiverUuid(receiverUuid)
			.typeCode(typeCode)
			.channel(channel)
			.status(DeliveryStatus.SKIPPED)
			.failureReason(reason)
			.build());
	}
}
