package com.nirvana.notification.notification.service;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.nirvana.notification.common.exception.BusinessException;
import com.nirvana.notification.notification.entity.Notification;
import com.nirvana.notification.notification.exception.NotificationErrorCode;
import com.nirvana.notification.notification.repository.NotificationRepository;

import lombok.RequiredArgsConstructor;

// 내 알림 한 건을 찾는다. 없거나 남의 알림이면 같은 예외 (#8)
@Component
@RequiredArgsConstructor
public class NotificationReader {

	private final NotificationRepository notificationRepository;

	// 알림 문서가 저장돼 있는지 본다. 발송 재확인에 쓴다 (#9)
	public boolean exists(String notificationUuid) {
		return notificationRepository.existsById(notificationUuid);
	}

	public Notification getMyNotification(UUID receiverUuid, UUID notificationUuid) {
		return notificationRepository
			.findByUuidAndReceiverUuid(notificationUuid.toString(), receiverUuid.toString())
			.orElseThrow(() -> new BusinessException(NotificationErrorCode.NOTIFICATION_NOT_FOUND));
	}
}
