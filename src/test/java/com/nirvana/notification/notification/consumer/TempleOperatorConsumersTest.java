package com.nirvana.notification.notification.consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;

import java.util.Map;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.nirvana.notification.common.event.EventEnvelope;
import com.nirvana.notification.common.event.EventEnvelopeReader;
import com.nirvana.notification.common.event.InvalidEventException;
import com.nirvana.notification.notification.dto.NotificationContent;
import com.nirvana.notification.notification.entity.NotificationTargetType;
import com.nirvana.notification.notification.service.NotificationCommandService;

import tools.jackson.databind.json.JsonMapper;

// 사찰 운영자에게 가는 두 이벤트(19 사찰 상태 변경, 21 관리자 프로그램 중지)
class TempleOperatorConsumersTest {

	private static final String TEMPLE_STATUS = """
		{"eventId":"e-19","eventType":"TempleStatusChanged","schemaVersion":1,"occurredAt":"2026-12-05T03:00:00Z",
		 "producer":"program-temple-service","traceparent":null,
		 "payload":{"templeUuid":"t-1","beforeStatus":"ACTIVE","status":"INACTIVE","statusChanging":false,
		 "changedByType":"ADMIN","reason":"시설 점검","sourceVersion":4}}
		""";
	private static final String PROGRAM_SUSPENDED = """
		{"eventId":"e-21","eventType":"ProgramAdminSuspended","schemaVersion":1,"occurredAt":"2026-12-05T03:00:00Z",
		 "producer":"program-temple-service","traceparent":null,
		 "payload":{"programUuid":"pg-1","templeUuid":"t-1","reason":null}}
		""";

	private final EventEnvelopeReader reader = new EventEnvelopeReader(JsonMapper.builder().build());
	private final NotificationCommandService service = mock(NotificationCommandService.class);

	@Test
	void templeStatus_바뀐_상태를_한국어로_넣어_사찰_운영자에게_알린다() {
		new TempleStatusConsumer(reader, service).receive(record(TEMPLE_STATUS));

		NotificationContent content = captureContent();
		assertThat(content.typeCode()).isEqualTo("TEMPLE_STATUS_CHANGED");
		assertThat(content.variables()).isEqualTo(Map.of("status", "운영 중지", "reason", "시설 점검"));
		assertThat(content.targetType()).isEqualTo(NotificationTargetType.TEMPLE);
	}

	@Test
	void templeStatus_모르는_상태값이면_형식오류() {
		TempleStatusConsumer consumer = new TempleStatusConsumer(reader, service);

		assertThatThrownBy(() -> consumer.receive(record(TEMPLE_STATUS.replace("\"INACTIVE\"", "\"PAUSED\""))))
			.isInstanceOf(InvalidEventException.class);
	}

	@Test
	void programSuspended_사유가_없으면_없음으로_넣고_프로그램으로_보낸다() {
		new ProgramSuspensionConsumer(reader, service).receive(record(PROGRAM_SUSPENDED));

		NotificationContent content = captureContent();
		assertThat(content.typeCode()).isEqualTo("PROGRAM_ADMIN_SUSPENDED");
		assertThat(content.variables()).isEqualTo(Map.of("reason", "없음"));
		assertThat(content.targetType()).isEqualTo(NotificationTargetType.PROGRAM);
		assertThat(content.targetUuid()).isEqualTo("pg-1");
	}

	private NotificationContent captureContent() {
		ArgumentCaptor<NotificationContent> captor = ArgumentCaptor.forClass(NotificationContent.class);
		then(service).should().notifyTempleOperators(any(EventEnvelope.class), eq("t-1"), captor.capture());
		return captor.getValue();
	}

	private ConsumerRecord<String, String> record(String value) {
		return new ConsumerRecord<>("topic", 0, 0L, "t-1", value);
	}
}
