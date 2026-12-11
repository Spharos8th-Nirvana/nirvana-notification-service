package com.nirvana.notification.notification.consumer;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.nirvana.notification.common.event.EventEnvelope;
import com.nirvana.notification.common.event.EventEnvelopeReader;
import com.nirvana.notification.notification.dto.event.CommentCreatedPayload;
import com.nirvana.notification.notification.dto.event.NotificationEvent;
import com.nirvana.notification.notification.service.NotificationCommandService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

// 커뮤니티 댓글·답글 이벤트로 "내 글에 댓글", "내 댓글에 답글" 알림을 만든다 (토픽 comment-created, 그룹 notification-community)
@Slf4j
@Component
@RequiredArgsConstructor
public class CommunityCommentConsumer {

	private final EventEnvelopeReader envelopeReader;
	private final NotificationCommandService notificationCommandService;

	// 메시지 한 건을 읽어 커뮤니티가 정한 받는 사람마다 알림을 만든다
	@KafkaListener(topics = "${notification.kafka.community.topic}",
		groupId = "${notification.kafka.community.group-id}")
	public void receive(ConsumerRecord<String, String> record) {
		EventEnvelope envelope = envelopeReader.readEnvelope(record.value());
		if (!CommentCreatedPayload.EVENT_TYPE.equals(envelope.eventType())) {
			log.debug("Unhandled event type ignored. eventType={}", envelope.eventType());
			return;
		}
		CommentCreatedPayload payload = envelopeReader.readValidPayload(envelope,
			NotificationEvent.SCHEMA_VERSION, CommentCreatedPayload.class);
		notificationCommandService.notifyEach(envelope, payload.toNotices());
	}
}
