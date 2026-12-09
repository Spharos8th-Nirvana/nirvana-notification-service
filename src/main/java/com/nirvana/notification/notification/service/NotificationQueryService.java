package com.nirvana.notification.notification.service;

import java.util.UUID;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import com.nirvana.notification.common.request.PageQuery;
import com.nirvana.notification.common.response.PageResponse;
import com.nirvana.notification.notification.dto.response.NotificationResponse;
import com.nirvana.notification.notification.dto.response.UnreadCountResponse;
import com.nirvana.notification.notification.repository.NotificationRepository;

import lombok.RequiredArgsConstructor;

// 내 알림함 조회 (#8). MongoDB 만 읽어서 @Transactional 을 붙이지 않는다
@Service
@RequiredArgsConstructor
public class NotificationQueryService {

	private static final Sort LATEST_FIRST = Sort.by(Sort.Direction.DESC, "createdAt");

	private final NotificationRepository notificationRepository;
	private final NotificationReader notificationReader;

	public PageResponse<NotificationResponse> listMyNotifications(UUID receiverUuid, PageQuery pageQuery) {
		return PageResponse.of(
			notificationRepository.findByReceiverUuid(receiverUuid.toString(), pageQuery.toPageable(LATEST_FIRST)),
			NotificationResponse::from);
	}

	public NotificationResponse getMyNotification(UUID receiverUuid, UUID notificationUuid) {
		return NotificationResponse.from(notificationReader.getMyNotification(receiverUuid, notificationUuid));
	}

	public UnreadCountResponse countMyUnread(UUID receiverUuid) {
		return UnreadCountResponse.of(
			notificationRepository.countByReceiverUuidAndReadAtIsNull(receiverUuid.toString()));
	}
}
