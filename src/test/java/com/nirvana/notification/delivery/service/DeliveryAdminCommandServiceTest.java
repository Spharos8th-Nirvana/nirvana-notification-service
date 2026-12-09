package com.nirvana.notification.delivery.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.nirvana.notification.common.enums.NotificationChannel;
import com.nirvana.notification.common.exception.BusinessException;
import com.nirvana.notification.delivery.dto.response.DeliveryResponse;
import com.nirvana.notification.delivery.entity.DeliveryStatus;
import com.nirvana.notification.delivery.entity.NotificationDelivery;
import com.nirvana.notification.delivery.exception.DeliveryErrorCode;
import com.nirvana.notification.delivery.repository.NotificationDeliveryRepository;
import com.nirvana.notification.notification.service.NotificationReader;

@ExtendWith(MockitoExtension.class)
class DeliveryAdminCommandServiceTest {

	private static final String NOTIFICATION_UUID = UUID.randomUUID().toString();

	@Mock
	private DeliveryReader deliveryReader;
	@Mock
	private NotificationDeliveryRepository deliveryRepository;
	@Mock
	private NotificationReader notificationReader;
	@InjectMocks
	private DeliveryAdminCommandService service;

	@Test
	void resend_실패한_앱_알림은_알림이_있으면_SUCCESS로_바뀐다() {
		NotificationDelivery delivery = delivery(DeliveryStatus.FAILED, NOTIFICATION_UUID, "MongoException");
		givenDelivery(delivery);
		given(deliveryRepository.existsByNotificationUuidAndStatus(NOTIFICATION_UUID, DeliveryStatus.SUCCESS))
			.willReturn(false);
		given(notificationReader.exists(NOTIFICATION_UUID)).willReturn(true);

		DeliveryResponse response = service.resend(UUID.fromString(delivery.getUuid()));

		assertThat(response.status()).isEqualTo(DeliveryStatus.SUCCESS);
		assertThat(response.failureReason()).isNull();
		assertThat(response.sentAt()).isNotNull();
	}

	@Test
	void resend_이미_성공한_건은_재발송되지_않는다() {
		NotificationDelivery delivery = delivery(DeliveryStatus.SUCCESS, NOTIFICATION_UUID, null);
		givenDelivery(delivery);

		assertThatThrownBy(() -> service.resend(UUID.fromString(delivery.getUuid())))
			.isInstanceOfSatisfying(BusinessException.class,
				e -> assertThat(e.getErrorCode()).isEqualTo(DeliveryErrorCode.ALREADY_DELIVERED));
		assertThat(delivery.getStatus()).isEqualTo(DeliveryStatus.SUCCESS);
	}

	@Test
	void resend_같은_알림에_성공_이력이_이미_있으면_재발송되지_않는다() {
		NotificationDelivery delivery = delivery(DeliveryStatus.FAILED, NOTIFICATION_UUID, "MongoException");
		givenDelivery(delivery);
		given(deliveryRepository.existsByNotificationUuidAndStatus(NOTIFICATION_UUID, DeliveryStatus.SUCCESS))
			.willReturn(true);

		assertThatThrownBy(() -> service.resend(UUID.fromString(delivery.getUuid())))
			.isInstanceOfSatisfying(BusinessException.class,
				e -> assertThat(e.getErrorCode()).isEqualTo(DeliveryErrorCode.ALREADY_DELIVERED));
		assertThat(delivery.getStatus()).isEqualTo(DeliveryStatus.FAILED);
	}

	@ParameterizedTest
	@EnumSource(value = DeliveryStatus.class, names = {"PENDING", "SKIPPED"})
	void resend_실패가_아닌_건은_재발송_대상이_아니다(DeliveryStatus status) {
		NotificationDelivery delivery = delivery(status, NOTIFICATION_UUID, null);
		givenDelivery(delivery);

		assertThatThrownBy(() -> service.resend(UUID.fromString(delivery.getUuid())))
			.isInstanceOfSatisfying(BusinessException.class,
				e -> assertThat(e.getErrorCode()).isEqualTo(DeliveryErrorCode.RESEND_NOT_SUPPORTED));
	}

	@Test
	void resend_메일_이력은_앱_알림에_연결되지_않아_재발송되지_않는다() {
		NotificationDelivery delivery = delivery(DeliveryStatus.FAILED, null, "MailSendException");
		givenDelivery(delivery);

		assertThatThrownBy(() -> service.resend(UUID.fromString(delivery.getUuid())))
			.isInstanceOfSatisfying(BusinessException.class,
				e -> assertThat(e.getErrorCode()).isEqualTo(DeliveryErrorCode.RESEND_NOT_SUPPORTED));
		assertThat(delivery.getStatus()).isEqualTo(DeliveryStatus.FAILED);
	}

	@Test
	void resend_알림_문서가_없으면_재발송되지_않는다() {
		NotificationDelivery delivery = delivery(DeliveryStatus.FAILED, NOTIFICATION_UUID, "MongoException");
		givenDelivery(delivery);
		given(deliveryRepository.existsByNotificationUuidAndStatus(NOTIFICATION_UUID, DeliveryStatus.SUCCESS))
			.willReturn(false);
		given(notificationReader.exists(NOTIFICATION_UUID)).willReturn(false);

		assertThatThrownBy(() -> service.resend(UUID.fromString(delivery.getUuid())))
			.isInstanceOfSatisfying(BusinessException.class,
				e -> assertThat(e.getErrorCode()).isEqualTo(DeliveryErrorCode.RESEND_TARGET_MISSING));
		assertThat(delivery.getStatus()).isEqualTo(DeliveryStatus.FAILED);
	}

	private void givenDelivery(NotificationDelivery delivery) {
		given(deliveryReader.getDelivery(UUID.fromString(delivery.getUuid()))).willReturn(delivery);
	}

	private NotificationDelivery delivery(DeliveryStatus status, String notificationUuid, String failureReason) {
		return NotificationDelivery.builder()
			.notificationUuid(notificationUuid)
			.receiverUuid(UUID.randomUUID().toString())
			.typeCode("BOOKING_CONFIRMED")
			.channel(NotificationChannel.IN_APP)
			.status(status)
			.failureReason(failureReason)
			.build();
	}
}
