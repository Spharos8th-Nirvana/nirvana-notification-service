package com.nirvana.notification.notification.dto.event;

import java.util.List;
import java.util.Map;
import java.util.Set;

import com.nirvana.notification.common.event.EventPayload;
import com.nirvana.notification.common.event.InvalidEventException;
import com.nirvana.notification.notification.dto.NotificationContent;
import com.nirvana.notification.notification.entity.NotificationTargetType;

// 28 CommentCreated (community → notification, 토픽 nirvana.community.comment-created, 키 commentUuid)
// 받는 사람은 커뮤니티가 정해서 recipients 에 담아 보낸다 (작성자 본인·ADMIN 제외, 같은 사람은 한 번)
// 댓글 작성자의 닉네임은 오지 않아 문구에 쓰지 않는다. boardCode·parentCommentUuid 등도 문구에 쓰지 않는다
public record CommentCreatedPayload(
	String commentUuid,
	String postUuid,
	String boardCode,
	String parentCommentUuid,
	String commenterType,
	String commenterUuid,
	List<Recipient> recipients
) implements EventPayload {

	public static final String EVENT_TYPE = "CommentCreated";
	static final String RECIPIENT_USER = "USER";
	static final String RECIPIENT_OPERATOR = "OPERATOR";
	private static final Set<String> REASONS = Set.of("POST_COMMENTED", "COMMENT_REPLIED");

	// 받는 사람 한 명과 받는 이유
	public record Recipient(String recipientType, String recipientUuid, String reason) {
	}

	// 이동할 글과 받는 사람이 있는지, 각 받는 사람의 값이 알려진 것인지 확인한다
	@Override
	public void validate() {
		if (EventPayload.isBlank(commentUuid) || EventPayload.isBlank(postUuid) || recipients == null
			|| recipients.isEmpty()) {
			throw new InvalidEventException(EVENT_TYPE + " payload is missing required fields");
		}
		for (Recipient recipient : recipients) {
			if (recipient == null || EventPayload.isBlank(recipient.recipientUuid())
				|| !isKnownType(recipient.recipientType()) || typeCodeOf(recipient.reason()) == null) {
				throw new InvalidEventException(EVENT_TYPE + " payload has an invalid recipient");
			}
		}
	}

	// 받는 사람마다 이유에 맞는 알림 재료를 만든다. 누르면 댓글이 달린 글로 간다
	public List<ReceiverNotice> toNotices() {
		return recipients.stream()
			.map(recipient -> new ReceiverNotice(recipient.recipientUuid(),
				RECIPIENT_OPERATOR.equals(recipient.recipientType()),
				new NotificationContent(typeCodeOf(recipient.reason()), Map.of(), NotificationTargetType.POST,
					postUuid)))
			.toList();
	}

	private static boolean isKnownType(String recipientType) {
		return RECIPIENT_USER.equals(recipientType) || RECIPIENT_OPERATOR.equals(recipientType);
	}

	// [임의] 이유(reason)와 같은 이름을 알림 종류(typeCode)로 쓴다. 모르는 이유면 null
	private static String typeCodeOf(String reason) {
		return REASONS.contains(reason) ? reason : null;
	}
}
