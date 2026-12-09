package com.nirvana.notification.notification.entity;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import org.junit.jupiter.api.Test;

class NotificationTest {

	@Test
	void markRead_처음_읽으면_읽은_시각이_생긴다() {
		Notification notification = newNotification();

		notification.markRead(Instant.parse("2026-12-09T03:00:00Z"));

		assertThat(notification.isRead()).isTrue();
		assertThat(notification.getReadAt()).isEqualTo(Instant.parse("2026-12-09T03:00:00Z"));
	}

	@Test
	void markRead_이미_읽었으면_처음_읽은_시각을_유지한다() {
		Notification notification = newNotification();
		notification.markRead(Instant.parse("2026-12-09T03:00:00Z"));

		notification.markRead(Instant.parse("2026-12-09T04:00:00Z"));

		assertThat(notification.getReadAt()).isEqualTo(Instant.parse("2026-12-09T03:00:00Z"));
	}

	@Test
	void isRead_읽기_전에는_false() {
		assertThat(newNotification().isRead()).isFalse();
	}

	private Notification newNotification() {
		return Notification.builder()
			.sourceEventId("e-1")
			.receiverUuid("user-1")
			.typeCode("BOOKING_CONFIRMED")
			.title("예약 확정")
			.content("예약이 확정되었습니다.")
			.targetType(NotificationTargetType.BOOKING)
			.targetUuid("booking-1")
			.build();
	}

	@Test
	void uuidOf_같은_이벤트와_받는_사람이면_같은_uuid() {
		assertThat(Notification.uuidOf("e-1", "user-1")).isEqualTo(Notification.uuidOf("e-1", "user-1"));
	}

	@Test
	void uuidOf_받는_사람이_다르면_다른_uuid() {
		assertThat(Notification.uuidOf("e-1", "op-1")).isNotEqualTo(Notification.uuidOf("e-1", "op-2"));
	}

	@Test
	void uuidOf_DDL_칸에_맞는_36자() {
		assertThat(Notification.uuidOf("e-1", "user-1")).hasSize(36);
	}
}
