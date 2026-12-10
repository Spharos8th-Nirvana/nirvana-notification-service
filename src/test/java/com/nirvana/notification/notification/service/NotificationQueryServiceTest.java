package com.nirvana.notification.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import com.nirvana.notification.common.request.PageQuery;
import com.nirvana.notification.common.response.PageResponse;
import com.nirvana.notification.notification.dto.response.NotificationResponse;
import com.nirvana.notification.notification.dto.response.UnreadCountResponse;
import com.nirvana.notification.notification.entity.Notification;
import com.nirvana.notification.notification.repository.NotificationRepository;

@ExtendWith(MockitoExtension.class)
class NotificationQueryServiceTest {

	private static final UUID ME = UUID.randomUUID();

	@Mock
	private NotificationRepository notificationRepository;
	@Mock
	private NotificationReader notificationReader;
	@InjectMocks
	private NotificationQueryService service;

	@Test
	void listMyNotifications_내_알림을_최신순으로_읽는다() {
		Notification mine = NotificationReaderTest.notification(ME);
		Page<Notification> page = new PageImpl<>(List.of(mine));
		given(notificationRepository.findByReceiverUuid(eq(ME.toString()), any(Pageable.class))).willReturn(page);

		PageResponse<NotificationResponse> response = service.listMyNotifications(ME, new PageQuery(0, 20));

		ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
		then(notificationRepository).should().findByReceiverUuid(eq(ME.toString()), pageable.capture());
		assertThat(pageable.getValue().getSort()).isEqualTo(Sort.by(Sort.Direction.DESC, "createdAt"));
		assertThat(response.content()).hasSize(1);
		assertThat(response.content().getFirst().read()).isFalse();
	}

	@Test
	void countMyUnread_안_읽은_개수를_돌려준다() {
		given(notificationRepository.countByReceiverUuidAndReadAtIsNull(ME.toString())).willReturn(5L);

		UnreadCountResponse response = service.countMyUnread(ME);

		assertThat(response.unreadCount()).isEqualTo(5);
	}
}
