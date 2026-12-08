package com.nirvana.notification.common.event;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class KafkaErrorHandlingConfigTest {

	@Test
	void deadLetterTopic_그룹_이름으로_DLT_이름을_만든다() {
		assertThat(KafkaErrorHandlingConfig.deadLetterTopic("notification-marketing-consent"))
			.isEqualTo("nirvana.dlt.notification-marketing-consent");
	}
}
