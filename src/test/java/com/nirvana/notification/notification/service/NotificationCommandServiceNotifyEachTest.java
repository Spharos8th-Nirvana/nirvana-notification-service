package com.nirvana.notification.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.nirvana.notification.common.enums.NotificationChannel;
import com.nirvana.notification.common.event.EventDeduplicator;
import com.nirvana.notification.common.event.EventEnvelope;
import com.nirvana.notification.delivery.service.DeliveryHistoryRecorder;
import com.nirvana.notification.notification.client.TempleOperatorClient;
import com.nirvana.notification.notification.dto.NotificationContent;
import com.nirvana.notification.notification.dto.event.ReceiverNotice;
import com.nirvana.notification.notification.entity.Notification;
import com.nirvana.notification.notification.entity.NotificationTargetType;
import com.nirvana.notification.notification.repository.NotificationRepository;
import com.nirvana.notification.setting.service.ReceivePolicy;
import com.nirvana.notification.template.entity.NotificationTemplate;
import com.nirvana.notification.template.service.TemplateReader;

// notifyEach: 받는 사람마다 내용이 다른 이벤트(댓글·답글)
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class NotificationCommandServiceNotifyEachTest {

	private static final NotificationContent REPLIED = content("COMMENT_REPLIED");
	private static final NotificationContent COMMENTED = content("POST_COMMENTED");

	@Mock
	private EventDeduplicator eventDeduplicator;
	@Mock
	private TemplateReader templateReader;
	@Mock
	private TempleOperatorClient templeOperatorClient;
	@Mock
	private NotificationRepository notificationRepository;
	@Mock
	private ReceivePolicy receivePolicy;
	@Mock
	private DeliveryHistoryRecorder deliveryHistoryRecorder;
	@InjectMocks
	private NotificationCommandService service;

	private final Set<String> processedEventIds = new HashSet<>();

	@BeforeEach
	void setUp() {
		given(eventDeduplicator.markFirstProcessing(any()))
			.willAnswer(invocation -> processedEventIds.add(invocation.<EventEnvelope>getArgument(0).eventId()));
		given(templateReader.findActiveTemplate("COMMENT_REPLIED", NotificationChannel.IN_APP))
			.willReturn(Optional.of(template("COMMENT_REPLIED", "내 댓글에 답글이 달렸어요")));
		given(templateReader.findActiveTemplate("POST_COMMENTED", NotificationChannel.IN_APP))
			.willReturn(Optional.of(template("POST_COMMENTED", "내 글에 댓글이 달렸어요")));
		given(receivePolicy.isReceivable(any(), any(), any())).willReturn(true);
	}

	@Test
	void notifyEach_받는사람마다_자기_이유의_문구로_알림을_저장한다() {
		service.notifyEach(envelope("e-1"),
			List.of(new ReceiverNotice("u-1", false, REPLIED), new ReceiverNotice("u-2", false, COMMENTED)));

		List<Notification> saved = captureInserted(2);
		assertThat(saved.get(0).getReceiverUuid()).isEqualTo("u-1");
		assertThat(saved.get(0).getContent()).isEqualTo("내 댓글에 답글이 달렸어요");
		assertThat(saved.get(0).getTargetType()).isEqualTo(NotificationTargetType.POST);
		assertThat(saved.get(0).getTargetUuid()).isEqualTo("p-1");
		assertThat(saved.get(1).getReceiverUuid()).isEqualTo("u-2");
		assertThat(saved.get(1).getContent()).isEqualTo("내 글에 댓글이 달렸어요");
	}

	@Test
	void notifyEach_수신_설정을_꺼_둔_이용자는_SKIPPED_로_남기고_다른_사람은_만든다() {
		given(receivePolicy.isReceivable("u-1", "COMMENT_REPLIED", NotificationChannel.IN_APP)).willReturn(false);

		service.notifyEach(envelope("e-1"),
			List.of(new ReceiverNotice("u-1", false, REPLIED), new ReceiverNotice("u-2", false, COMMENTED)));

		assertThat(captureInserted(1).getFirst().getReceiverUuid()).isEqualTo("u-2");
		then(deliveryHistoryRecorder).should().recordSkipped("u-1", "COMMENT_REPLIED", NotificationChannel.IN_APP,
			DeliveryHistoryRecorder.RECEIVE_DISABLED);
	}

	@Test
	void notifyEach_운영자는_수신_설정을_확인하지_않는다() {
		given(receivePolicy.isReceivable(any(), any(), any())).willReturn(false);

		service.notifyEach(envelope("e-1"), List.of(new ReceiverNotice("op-1", true, COMMENTED)));

		captureInserted(1);
		then(receivePolicy).should(never()).isReceivable(any(), any(), any());
	}

	@Test
	void notifyEach_같은_eventId를_두번_받아도_알림은_한번만_만든다() {
		List<ReceiverNotice> notices = List.of(new ReceiverNotice("u-1", false, REPLIED));

		service.notifyEach(envelope("e-1"), notices);
		service.notifyEach(envelope("e-1"), notices);

		captureInserted(1);
	}

	@Test
	void notifyEach_템플릿이_없는_종류는_건너뛰고_나머지는_만든다() {
		given(templateReader.findActiveTemplate("COMMENT_REPLIED", NotificationChannel.IN_APP))
			.willReturn(Optional.empty());

		service.notifyEach(envelope("e-1"),
			List.of(new ReceiverNotice("u-1", false, REPLIED), new ReceiverNotice("u-2", false, COMMENTED)));

		assertThat(captureInserted(1).getFirst().getReceiverUuid()).isEqualTo("u-2");
	}

	private List<Notification> captureInserted(int count) {
		ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
		then(notificationRepository).should(times(count)).insert(captor.capture());
		return captor.getAllValues();
	}

	private static NotificationContent content(String typeCode) {
		return new NotificationContent(typeCode, Map.of(), NotificationTargetType.POST, "p-1");
	}

	private NotificationTemplate template(String typeCode, String content) {
		return NotificationTemplate.builder()
			.typeCode(typeCode)
			.channel(NotificationChannel.IN_APP)
			.title("댓글")
			.content(content)
			.active(true)
			.createdBy("admin-1")
			.build();
	}

	private EventEnvelope envelope(String eventId) {
		return new EventEnvelope(eventId, "CommentCreated", 1, null, "community-service", null, null);
	}
}
