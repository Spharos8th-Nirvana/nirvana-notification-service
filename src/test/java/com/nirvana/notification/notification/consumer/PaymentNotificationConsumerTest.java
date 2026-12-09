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

class PaymentNotificationConsumerTest {

	private static final String ISSUED = """
		{"eventId":"e-8","eventType":"VirtualAccountIssued","schemaVersion":1,"occurredAt":"2026-12-05T03:00:00Z",
		 "producer":"booking-payment-service","traceparent":null,
		 "payload":{"userUuid":"u-1","bookingUuid":"b-1","paymentUuid":"p-1","amount":130000,
		 "dueDate":"2026-12-05T05:30:00Z"}}
		""";
	private static final String REFUND = """
		{"eventId":"e-11","eventType":"RefundSucceeded","schemaVersion":1,"occurredAt":"2026-12-05T03:00:00Z",
		 "producer":"booking-payment-service","traceparent":null,
		 "payload":{"userUuid":"u-1","bookingUuid":"b-1","paymentUuid":"p-1","refundUuid":"r-1","amount":65000,
		 "refundType":"USER_CANCEL"}}
		""";

	private final NotificationCommandService service = mock(NotificationCommandService.class);
	private final PaymentNotificationConsumer consumer =
		new PaymentNotificationConsumer(new EventEnvelopeReader(JsonMapper.builder().build()), service);

	@Test
	void receive_가상계좌_발급이면_금액과_한국시간_입금기한을_넣고_예약으로_보낸다() {
		consumer.receive(record(ISSUED));

		NotificationContent content = captureContent();
		assertThat(content.typeCode()).isEqualTo("VIRTUAL_ACCOUNT_ISSUED");
		assertThat(content.variables()).isEqualTo(Map.of("amount", "130,000", "dueDate", "2026-12-05 14:30"));
		assertThat(content.targetType()).isEqualTo(NotificationTargetType.BOOKING);
		assertThat(content.targetUuid()).isEqualTo("b-1");
	}

	@ParameterizedTest
	@CsvSource({
		"RefundAccountRequested, REFUND_ACCOUNT_REQUESTED",
		"RefundSucceeded, REFUND_SUCCEEDED",
		"RefundFailed, REFUND_FAILED"
	})
	void receive_환불_알림은_환불화면으로_보낸다(String eventType, String typeCode) {
		consumer.receive(record(REFUND.replace("RefundSucceeded", eventType)));

		NotificationContent content = captureContent();
		assertThat(content.typeCode()).isEqualTo(typeCode);
		assertThat(content.variables()).isEqualTo(Map.of("amount", "65,000"));
		assertThat(content.targetType()).isEqualTo(NotificationTargetType.REFUND);
		assertThat(content.targetUuid()).isEqualTo("r-1");
	}

	@Test
	void receive_입금기한_임박도_입금기한을_넣는다() {
		consumer.receive(record(ISSUED.replace("VirtualAccountIssued", "VirtualAccountDepositDueSoon")));

		assertThat(captureContent().typeCode()).isEqualTo("VIRTUAL_ACCOUNT_DEPOSIT_DUE_SOON");
	}

	@Test
	void receive_모르는_결제_이벤트는_무시한다() {
		consumer.receive(record(ISSUED.replace("VirtualAccountIssued", "PaymentSucceeded")));

		then(service).should(never()).notifyUser(any(), any(), any());
	}

	@Test
	void receive_환불_알림에_환불uuid가_없으면_형식오류() {
		assertThatThrownBy(() -> consumer.receive(record(REFUND.replace("\"refundUuid\":\"r-1\",", ""))))
			.isInstanceOf(InvalidEventException.class);
	}

	@Test
	void receive_입금_알림에_입금기한이_없으면_형식오류() {
		assertThatThrownBy(() -> consumer.receive(record(ISSUED.replace(",\n \"dueDate\":\"2026-12-05T05:30:00Z\"", "")
			.replace(",\"dueDate\":\"2026-12-05T05:30:00Z\"", ""))))
			.isInstanceOf(InvalidEventException.class);
	}

	private NotificationContent captureContent() {
		ArgumentCaptor<NotificationContent> captor = ArgumentCaptor.forClass(NotificationContent.class);
		then(service).should().notifyUser(any(EventEnvelope.class), eq("u-1"), captor.capture());
		return captor.getValue();
	}

	private ConsumerRecord<String, String> record(String value) {
		return new ConsumerRecord<>("nirvana.payment.virtual-account-issued", 0, 0L, "b-1", value);
	}
}
