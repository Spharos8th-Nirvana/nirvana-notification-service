package com.nirvana.notification.notification.consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;

import java.util.Map;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;

import com.nirvana.notification.common.event.EventEnvelope;
import com.nirvana.notification.common.event.EventEnvelopeReader;
import com.nirvana.notification.common.event.InvalidEventException;
import com.nirvana.notification.notification.dto.NotificationContent;
import com.nirvana.notification.notification.entity.NotificationTargetType;
import com.nirvana.notification.notification.service.NotificationCommandService;

import tools.jackson.databind.json.JsonMapper;

class BookingLifecycleConsumerTest {

	private static final String CANCELED = """
		{"eventId":"e-16","eventType":"BookingCanceled","schemaVersion":1,"occurredAt":"2026-12-05T03:00:00Z",
		 "producer":"booking-payment-service","traceparent":null,
		 "payload":{"bookingUuid":"b-1","userUuid":"u-1","cancelType":"USER","paymentUuid":"p-1",
		 "refundAmount":65000,"refundRate":50,"cancelRequestKey":"CANCEL:b-1"}}
		""";
	private static final String COMPLETED = """
		{"eventId":"e-18","eventType":"BookingCompleted","schemaVersion":1,"occurredAt":"2026-12-05T03:00:00Z",
		 "producer":"booking-payment-service","traceparent":null,
		 "payload":{"bookingUuid":"b-1","userUuid":"u-1","templeUuid":"t-1","programUuid":"pg-1",
		 "scheduleUuid":"s-1","completedAt":"2026-12-05T03:00:00Z"}}
		""";

	private final NotificationCommandService service = mock(NotificationCommandService.class);
	private final BookingLifecycleConsumer consumer =
		new BookingLifecycleConsumer(new EventEnvelopeReader(JsonMapper.builder().build()), service);

	@Test
	void receive_예약취소면_예약주인에게_취소종류별_알림을_만든다() {
		consumer.receive(record(CANCELED));

		NotificationContent content = captureContent();
		assertThat(content.typeCode()).isEqualTo("BOOKING_CANCELED_USER");
		assertThat(content.variables()).isEqualTo(Map.of("refundAmount", "65,000", "refundRate", "50",
			"programTitle", "프로그램", "startDate", "예약 내역에서 확인해 주세요"));
		assertThat(content.targetType()).isEqualTo(NotificationTargetType.BOOKING);
		assertThat(content.targetUuid()).isEqualTo("b-1");
	}

	@Test
	void receive_만료취소는_환불률이_없어도_알림을_만든다() {
		consumer.receive(record(CANCELED.replace("\"USER\"", "\"EXPIRED\"")
			.replace("\"refundAmount\":65000,\"refundRate\":50", "\"refundAmount\":0,\"refundRate\":null")));

		NotificationContent content = captureContent();
		assertThat(content.typeCode()).isEqualTo("BOOKING_CANCELED_EXPIRED");
		assertThat(content.variables()).isEqualTo(Map.of("refundAmount", "0",
			"programTitle", "프로그램", "startDate", "예약 내역에서 확인해 주세요"));
	}

	@Test
	void receive_이용완료면_문구에_쓰지_않는_값이_있어도_알림을_만든다() {
		consumer.receive(record(COMPLETED));

		assertThat(captureContent().typeCode()).isEqualTo("BOOKING_COMPLETED");
	}

	@Test
	void receive_예약확정_알림을_만든다() {
		consumer.receive(record(COMPLETED.replace("BookingCompleted", "BookingConfirmed")));

		assertThat(captureContent().typeCode()).isEqualTo("BOOKING_CONFIRMED");
	}


	@Test
	void receive_예약확정에_프로그램명과_시작일이_있으면_문구_값으로_넣는다() {
		consumer.receive(record(COMPLETED.replace("BookingCompleted", "BookingConfirmed")
			.replace("\"programUuid\":\"pg-1\",", "\"programTitle\":\"템플스테이 1박 2일\",\"startDate\":\"2026-12-20\",")));

		assertThat(captureContent().variables())
			.isEqualTo(Map.of("programTitle", "템플스테이 1박 2일", "startDate", "2026-12-20"));
	}

	@Test
	void receive_예약확정에_프로그램명과_시작일이_없으면_대체_문구를_넣는다() {
		consumer.receive(record(COMPLETED.replace("BookingCompleted", "BookingConfirmed")));
		assertThat(captureContent().variables())
			.isEqualTo(Map.of("programTitle", "프로그램", "startDate", "예약 내역에서 확인해 주세요"));
	}

	@Test
	void receive_예약취소에_프로그램명과_시작일이_있으면_문구_값으로_넣는다() {
		consumer.receive(record(CANCELED.replace("\"refundRate\":50,", "\"refundRate\":50,\"templeUuid\":\"t-1\","
			+ "\"programTitle\":\"명상 체험\",\"startDate\":\"2026-12-21\",")));

		assertThat(captureContent().variables()).containsEntry("programTitle", "명상 체험")
			.containsEntry("startDate", "2026-12-21").containsEntry("refundAmount", "65,000");
	}

	@Test
	void receive_시작일_형식이_틀려도_알림은_만들고_대체_문구를_넣는다() {
		consumer.receive(record(COMPLETED.replace("BookingCompleted", "BookingConfirmed")
			.replace("\"programUuid\":\"pg-1\",", "\"startDate\":\"내일\",")));

		assertThat(captureContent().variables()).containsEntry("startDate", "예약 내역에서 확인해 주세요");
	}
	@Test
	void receive_쓰지_않는_예약_이벤트는_무시한다() {
		consumer.receive(record(CANCELED.replace("BookingCanceled", "BookingPlaced")));

		then(service).should(never()).notifyUser(any(), any(), any());
	}

	@ParameterizedTest
	@CsvSource({
		"'\"userUuid\":\"u-1\",', ''",
		"'\"cancelType\":\"USER\"', '\"cancelType\":\"ADMIN\"'",
		"'\"schemaVersion\":1', '\"schemaVersion\":2'"
	})
	void receive_필수값_없음_모르는값_모르는버전이면_형식오류(String from, String to) {
		assertThatThrownBy(() -> consumer.receive(record(CANCELED.replace(from, to))))
			.isInstanceOf(InvalidEventException.class);
		then(service).should(never()).notifyUser(any(), any(), any());
	}

	private NotificationContent captureContent() {
		ArgumentCaptor<NotificationContent> captor = ArgumentCaptor.forClass(NotificationContent.class);
		then(service).should().notifyUser(any(EventEnvelope.class), eq("u-1"), captor.capture());
		return captor.getValue();
	}

	private ConsumerRecord<String, String> record(String value) {
		return new ConsumerRecord<>("nirvana.booking.booking-lifecycle", 0, 0L, "b-1", value);
	}
}
