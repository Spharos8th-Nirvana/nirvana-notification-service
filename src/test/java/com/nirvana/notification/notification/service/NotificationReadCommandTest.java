package com.nirvana.notification.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.nirvana.notification.common.exception.BusinessException;
import com.nirvana.notification.notification.dto.response.NotificationResponse;
import com.nirvana.notification.notification.dto.response.ReadAllResponse;
import com.nirvana.notification.notification.entity.Notification;
import com.nirvana.notification.notification.exception.NotificationErrorCode;
import com.nirvana.notification.notification.repository.NotificationRepository;

// 읽음 처리(#8). 이벤트로 알림을 만드는 부분은 NotificationCommandServiceTest
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class NotificationReadCommandTest {

	private static final UUID ME = UUID.randomUUID();

	@Mock
	private NotificationRepository notificationRepository;
	@Mock
	private NotificationReader notificationReader;
	@InjectMocks
	private NotificationCommandService service;

	@Test
	void readNotification_안_읽은_알림을_읽음으로_저장한다() {
		Notification mine = NotificationReaderTest.notification(ME);
		UUID uuid = UUID.fromString(mine.getUuid());
		given(notificationReader.getMyNotification(ME, uuid)).willReturn(mine);
		given(notificationRepository.save(any(Notification.class))).willAnswer(call -> call.getArgument(0));

		NotificationResponse response = service.readNotification(ME, uuid);

		ArgumentCaptor<Notification> saved = ArgumentCaptor.forClass(Notification.class);
		then(notificationRepository).should().save(saved.capture());
		assertThat(saved.getValue().isRead()).isTrue();
		assertThat(response.read()).isTrue();
		assertThat(response.readAt()).isNotNull();
	}

	@Test
	void readNotification_남의_알림이면_예외이고_저장하지_않는다() {
		UUID uuid = UUID.randomUUID();
		given(notificationReader.getMyNotification(ME, uuid))
			.willThrow(new BusinessException(NotificationErrorCode.NOTIFICATION_NOT_FOUND));

		assertThatThrownBy(() -> service.readNotification(ME, uuid)).isInstanceOf(BusinessException.class);
		then(notificationRepository).should(never()).save(any());
	}

	@Test
	void readAllNotifications_내_알림만_바꾸고_바뀐_개수를_돌려준다() {
		given(notificationRepository.markAllRead(org.mockito.ArgumentMatchers.eq(ME.toString()), any()))
			.willReturn(3L);

		ReadAllResponse response = service.readAllNotifications(ME);

		assertThat(response.updatedCount()).isEqualTo(3);
	}
}
