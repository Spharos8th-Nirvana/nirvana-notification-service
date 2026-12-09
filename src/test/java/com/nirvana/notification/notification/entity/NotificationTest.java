package com.nirvana.notification.notification.entity;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class NotificationTest {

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
