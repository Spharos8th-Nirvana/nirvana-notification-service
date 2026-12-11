package com.nirvana.notification.notification.consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;

import java.util.List;
import java.util.Map;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;

import com.nirvana.notification.common.event.EventEnvelope;
import com.nirvana.notification.common.event.EventEnvelopeReader;
import com.nirvana.notification.common.event.InvalidEventException;
import com.nirvana.notification.notification.dto.event.ReceiverNotice;
import com.nirvana.notification.notification.entity.NotificationTargetType;
import com.nirvana.notification.notification.service.NotificationCommandService;

import tools.jackson.databind.json.JsonMapper;

class CommunityCommentConsumerTest {

	private static final String REPLY = """
		{"eventId":"e-28","eventType":"CommentCreated","schemaVersion":1,"occurredAt":"2026-12-10T03:00:00Z",
		 "producer":"community-service","traceparent":null,
		 "payload":{"commentUuid":"c-1","postUuid":"p-1","boardCode":"FREE","parentCommentUuid":"c-0",
		 "commenterType":"USER","commenterUuid":"u-9",
		 "recipients":[{"recipientType":"USER","recipientUuid":"u-1","reason":"COMMENT_REPLIED"},
		 {"recipientType":"OPERATOR","recipientUuid":"op-1","reason":"POST_COMMENTED"}]}}
		""";

	private final NotificationCommandService service = mock(NotificationCommandService.class);
	private final CommunityCommentConsumer consumer =
		new CommunityCommentConsumer(new EventEnvelopeReader(JsonMapper.builder().build()), service);

	@Test
	void receive_받는사람마다_이유에_맞는_알림을_글로_연결해_만든다() {
		consumer.receive(record(REPLY));

		List<ReceiverNotice> notices = captureNotices();
		assertThat(notices).hasSize(2);
		assertThat(notices.get(0).receiverUuid()).isEqualTo("u-1");
		assertThat(notices.get(0).operator()).isFalse();
		assertThat(notices.get(0).content().typeCode()).isEqualTo("COMMENT_REPLIED");
		assertThat(notices.get(0).content().variables()).isEqualTo(Map.of());
		assertThat(notices.get(0).content().targetType()).isEqualTo(NotificationTargetType.POST);
		assertThat(notices.get(0).content().targetUuid()).isEqualTo("p-1");
		assertThat(notices.get(1).receiverUuid()).isEqualTo("op-1");
		assertThat(notices.get(1).operator()).isTrue();
		assertThat(notices.get(1).content().typeCode()).isEqualTo("POST_COMMENTED");
	}

	@Test
	void receive_원댓글이라_parentCommentUuid가_null이어도_알림을_만든다() {
		consumer.receive(record(REPLY.replace("\"parentCommentUuid\":\"c-0\"", "\"parentCommentUuid\":null")));

		assertThat(captureNotices()).hasSize(2);
	}

	@Test
	void receive_다른_이벤트_종류는_무시한다() {
		consumer.receive(record(REPLY.replace("CommentCreated", "CommentHidden")));

		then(service).should(never()).notifyEach(any(), any());
	}

	@ParameterizedTest
	@CsvSource({
		"'\"postUuid\":\"p-1\",', ''",
		"'\"reason\":\"COMMENT_REPLIED\"', '\"reason\":\"POST_HIDDEN\"'",
		"'\"recipientType\":\"USER\"', '\"recipientType\":\"GUEST\"'",
		"'\"recipientUuid\":\"u-1\"', '\"recipientUuid\":\"\"'",
		"'\"schemaVersion\":1', '\"schemaVersion\":2'"
	})
	void receive_필수값_없음_모르는값_모르는버전이면_형식오류(String from, String to) {
		assertThatThrownBy(() -> consumer.receive(record(REPLY.replace(from, to))))
			.isInstanceOf(InvalidEventException.class);
		then(service).should(never()).notifyEach(any(), any());
	}

	@Test
	void receive_받는_사람이_없으면_형식오류() {
		String empty = REPLY.replaceAll("(?s)\"recipients\":\\[.*\\]\\}\\}", "\"recipients\":[]}}");

		assertThatThrownBy(() -> consumer.receive(record(empty))).isInstanceOf(InvalidEventException.class);
	}

	@SuppressWarnings("unchecked")
	private List<ReceiverNotice> captureNotices() {
		ArgumentCaptor<List<ReceiverNotice>> captor = ArgumentCaptor.forClass(List.class);
		then(service).should().notifyEach(any(EventEnvelope.class), captor.capture());
		return captor.getValue();
	}

	private ConsumerRecord<String, String> record(String value) {
		return new ConsumerRecord<>("nirvana.community.comment-created", 0, 0L, "c-1", value);
	}
}
