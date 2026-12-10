package com.nirvana.notification.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.nirvana.notification.common.exception.BusinessException;
import com.nirvana.notification.notification.entity.Notification;
import com.nirvana.notification.notification.entity.NotificationTargetType;
import com.nirvana.notification.notification.exception.NotificationErrorCode;
import com.nirvana.notification.notification.repository.NotificationRepository;

@ExtendWith(MockitoExtension.class)
class NotificationReaderTest {

	private static final UUID ME = UUID.randomUUID();
	private static final UUID NOTIFICATION = UUID.randomUUID();

	@Mock
	private NotificationRepository notificationRepository;
	@InjectMocks
	private NotificationReader reader;

	@Test
	void getMyNotification_내_알림이면_돌려준다() {
		Notification mine = notification(ME);
		given(notificationRepository.findByUuidAndReceiverUuid(NOTIFICATION.toString(), ME.toString()))
			.willReturn(Optional.of(mine));

		assertThat(reader.getMyNotification(ME, NOTIFICATION)).isSameAs(mine);
	}

	@Test
	void getMyNotification_남의_알림이거나_없으면_없는_알림_예외() {
		UUID other = UUID.randomUUID();
		given(notificationRepository.findByUuidAndReceiverUuid(NOTIFICATION.toString(), other.toString()))
			.willReturn(Optional.empty());

		assertThatThrownBy(() -> reader.getMyNotification(other, NOTIFICATION))
			.isInstanceOfSatisfying(BusinessException.class,
				e -> assertThat(e.getErrorCode()).isEqualTo(NotificationErrorCode.NOTIFICATION_NOT_FOUND));
	}

	static Notification notification(UUID receiverUuid) {
		return Notification.builder()
			.sourceEventId(UUID.randomUUID().toString())
			.receiverUuid(receiverUuid.toString())
			.typeCode("BOOKING_CONFIRMED")
			.title("예약 확정")
			.content("예약이 확정되었습니다.")
			.targetType(NotificationTargetType.BOOKING)
			.targetUuid(UUID.randomUUID().toString())
			.build();
	}
}
