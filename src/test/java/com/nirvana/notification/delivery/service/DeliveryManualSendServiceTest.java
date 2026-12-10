package com.nirvana.notification.delivery.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;

import com.nirvana.notification.common.enums.NotificationChannel;
import com.nirvana.notification.common.exception.BusinessException;
import com.nirvana.notification.delivery.dto.request.ManualSendRequest;
import com.nirvana.notification.delivery.dto.response.DeliveryResponse;
import com.nirvana.notification.delivery.entity.DeliveryStatus;
import com.nirvana.notification.delivery.entity.NotificationDelivery;
import com.nirvana.notification.delivery.exception.DeliveryErrorCode;
import com.nirvana.notification.delivery.repository.NotificationDeliveryRepository;

@ExtendWith(MockitoExtension.class)
class DeliveryManualSendServiceTest {

	private static final String ADDRESS = "abcdef@gmail.com";
	private static final ManualSendRequest REQUEST =
		new ManualSendRequest(ADDRESS, "(재) 인증 안내", "다시 안내드립니다. 인증번호 123456");

	@Mock
	private EmailSender emailSender;
	@Mock
	private NotificationDeliveryRepository deliveryRepository;
	@InjectMocks
	private DeliveryManualSendService service;

	@Test
	void send_성공하면_관리자가_쓴_내용으로_보내고_마스킹한_주소로_SUCCESS_이력을_남긴다() {
		DeliveryResponse response = service.send(REQUEST, UUID.randomUUID());

		then(emailSender).should().send(ADDRESS, "(재) 인증 안내", "다시 안내드립니다. 인증번호 123456");
		NotificationDelivery saved = savedDelivery();
		assertThat(saved.getStatus()).isEqualTo(DeliveryStatus.SUCCESS);
		assertThat(saved.getTypeCode()).isEqualTo("ADMIN_MANUAL_EMAIL");
		assertThat(saved.getChannel()).isEqualTo(NotificationChannel.EMAIL);
		assertThat(saved.getMaskedAddress()).isEqualTo("ab***@gmail.com");
		assertThat(saved.getSentAt()).isNotNull();
		assertThat(response.status()).isEqualTo(DeliveryStatus.SUCCESS);
	}

	@Test
	void send_본문과_주소_원문은_이력에_남기지_않는다() {
		service.send(REQUEST, UUID.randomUUID());

		NotificationDelivery saved = savedDelivery();
		assertThat(saved.toString()).doesNotContain("123456").doesNotContain(ADDRESS);
		assertThat(saved.getMaskedAddress()).doesNotContain("abcdef");
	}

	@Test
	void send_메일_서버가_실패하면_FAILED_이력을_남기고_503() {
		willThrow(new MailSendException("smtp down " + ADDRESS)).given(emailSender).send(ADDRESS,
			REQUEST.subject(), REQUEST.content());

		assertThatThrownBy(() -> service.send(REQUEST, UUID.randomUUID()))
			.isInstanceOfSatisfying(BusinessException.class,
				e -> assertThat(e.getErrorCode()).isEqualTo(DeliveryErrorCode.EMAIL_DELIVERY_FAILED));

		NotificationDelivery saved = savedDelivery();
		assertThat(saved.getStatus()).isEqualTo(DeliveryStatus.FAILED);
		assertThat(saved.getFailureReason()).isEqualTo("MailSendException").doesNotContain(ADDRESS);
	}

	@Test
	void send_이력_저장이_실패해도_이미_나간_메일의_결과를_돌려준다() {
		willThrow(new IllegalStateException("db down")).given(deliveryRepository).save(org.mockito.ArgumentMatchers.any());

		DeliveryResponse response = service.send(REQUEST, UUID.randomUUID());

		assertThat(response.status()).isEqualTo(DeliveryStatus.SUCCESS);
	}

	private NotificationDelivery savedDelivery() {
		ArgumentCaptor<NotificationDelivery> captor = ArgumentCaptor.forClass(NotificationDelivery.class);
		then(deliveryRepository).should().save(captor.capture());
		return captor.getValue();
	}
}
