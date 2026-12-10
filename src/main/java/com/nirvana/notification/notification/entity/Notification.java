package com.nirvana.notification.notification.entity;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 앱 알림함의 알림 한 건 (MongoDB nirvana_notification.notifications, DDL 주석)
// notificationDeliveries.notificationUuid 가 이 문서의 uuid 를 가리킨다
// 시간은 Instant 로 둔다. LocalDateTime 은 Mongo 가 서버 시간대로 바꿔 저장해서 UTC 가 흐트러진다
// 내 알림 목록(최신순)을 쓰는 인덱스. 앱이 뜰 때 자동으로 만든다 (#33, spring.data.mongodb.auto-index-creation)
@CompoundIndex(name = "receiverUuid_createdAt", def = "{ 'receiverUuid': 1, 'createdAt': -1 }")
@Document(collection = "notifications")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Notification {

	// 같은 이벤트·같은 받는 사람이면 항상 같은 값 → 재처리돼도 알림이 두 개 생기지 않는다
	@Id
	private String uuid;

	private String receiverUuid;

	private String typeCode;

	private String title;

	private String content;

	// 앱에서 눌렀을 때 열 화면 (예약·환불·사찰·프로그램)
	private NotificationTargetType targetType;

	private String targetUuid;

	private String sourceEventId;

	// null 이면 읽지 않음 (#8)
	private Instant readAt;

	private Instant createdAt;

	@Builder
	private Notification(String sourceEventId, String receiverUuid, String typeCode, String title, String content,
		NotificationTargetType targetType, String targetUuid) {
		this.uuid = uuidOf(sourceEventId, receiverUuid);
		this.sourceEventId = sourceEventId;
		this.receiverUuid = receiverUuid;
		this.typeCode = typeCode;
		this.title = title;
		this.content = content;
		this.targetType = targetType;
		this.targetUuid = targetUuid;
		this.createdAt = Instant.now();
	}

	// 읽음 처리한다. 이미 읽은 알림은 처음 읽은 시각을 그대로 둔다 (다시 눌러도 시각이 바뀌지 않게)
	public void markRead(Instant now) {
		if (readAt == null) {
			readAt = now;
		}
	}

	public boolean isRead() {
		return readAt != null;
	}

	// 이벤트 id 와 받는 사람으로 uuid 를 만든다. 컨벤션(무작위 uuid)과 다르게 둔 이유는 중복 방지
	// (MySQL processedEvents 와 Mongo 저장이 한 트랜잭션이 아니어서, 재처리 때 같은 문서를 다시 넣지 않게 한다)
	static String uuidOf(String sourceEventId, String receiverUuid) {
		String key = sourceEventId + ":" + receiverUuid;
		return UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8)).toString();
	}
}
