package com.nirvana.notification.delivery.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;

import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import com.nirvana.notification.common.exception.BusinessException;
import com.nirvana.notification.delivery.dto.request.SendNotificationRequest;
import com.nirvana.notification.delivery.dto.response.SendNotificationResponse;
import com.nirvana.notification.delivery.entity.DeliveryStatus;
import com.nirvana.notification.delivery.entity.NotificationChannel;
import com.nirvana.notification.delivery.entity.NotificationDelivery;
import com.nirvana.notification.delivery.exception.DeliveryErrorCode;
import com.nirvana.notification.delivery.repository.NotificationDeliveryRepository;

@ExtendWith(MockitoExtension.class)
class DeliveryCommandServiceTest {

	private static final String CODE = "482913";
	private static final String ADDRESS = "abcdef@gmail.com";

	@Mock
	private JavaMailSender mailSender;
	@Mock
	private NotificationDeliveryRepository deliveryRepository;

	private DeliveryCommandService service;

	@BeforeEach
	void setUp() {
		service = new DeliveryCommandService(mailSender, deliveryRepository, "sender@example.com");
	}

	@Test
	void send_성공하면_마스킹한_주소로_SUCCESS_이력을_남기고_인증번호는_저장하지_않는다() {
		SendNotificationResponse response = service.send(request("AUTH_SIGNUP_CODE"));

		NotificationDelivery saved = savedDelivery();
		assertThat(saved.getStatus()).isEqualTo(DeliveryStatus.SUCCESS);
		assertThat(saved.getMaskedAddress()).isEqualTo("ab***@gmail.com");
		assertThat(saved.getNotificationUuid()).isNull();
		assertThat(saved.getSentAt()).isNotNull();
		assertThat(saved.getFailureReason()).isNull();
		assertThat(saved).hasNoNullFieldsOrPropertiesExcept(
			"id", "notificationUuid", "receiverUuid", "failureReason", "createdAt", "updatedAt");
		// 이력의 문자열 칸 어디에도 인증번호가 없다
		assertThat(java.util.List.of(saved.getUuid(), saved.getTypeCode(), saved.getMaskedAddress()))
			.noneMatch(value -> value.contains(CODE));
		assertThat(response.deliveryUuid()).isEqualTo(saved.getUuid());
	}

	@Test
	void send_메일에는_auth와_같은_제목과_본문이_들어간다() {
		service.send(request("AUTH_PASSWORD_RESET_CODE"));

		ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
		then(mailSender).should().send(captor.capture());
		SimpleMailMessage mail = captor.getValue();
		assertThat(mail.getTo()).containsExactly(ADDRESS);
		assertThat(mail.getSubject()).isEqualTo("NIRVANA 비밀번호 재설정 인증번호");
		assertThat(mail.getText()).isEqualTo("인증번호: " + CODE + "\n5분 이내에 입력해주세요.");
	}

	@Test
	void send_SMTP_실패면_FAILED_이력을_남기고_503() {
		willThrow(new MailSendException("smtp down " + ADDRESS)).given(mailSender).send(any(SimpleMailMessage.class));

		assertThatThrownBy(() -> service.send(request("AUTH_SIGNUP_CODE")))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(DeliveryErrorCode.EMAIL_DELIVERY_FAILED);

		NotificationDelivery saved = savedDelivery();
		assertThat(saved.getStatus()).isEqualTo(DeliveryStatus.FAILED);
		assertThat(saved.getSentAt()).isNull();
		// 예외 메시지(주소 포함)는 남기지 않고 종류만
		assertThat(saved.getFailureReason()).isEqualTo("MailSendException");
	}

	@Test
	void send_이력저장이_실패해도_메일이_나갔으면_성공으로_응답() {
		given(deliveryRepository.save(any())).willThrow(new IllegalStateException("db down"));

		SendNotificationResponse response = service.send(request("AUTH_SIGNUP_CODE"));

		assertThat(response.deliveryUuid()).isNotBlank();
	}

	@Test
	void send_모르는_알림종류면_400이고_메일을_보내지_않는다() {
		assertThatThrownBy(() -> service.send(request("UNKNOWN_TYPE")))
			.extracting("errorCode").isEqualTo(DeliveryErrorCode.UNSUPPORTED_NOTIFICATION_TYPE);

		then(mailSender).should(never()).send(any(SimpleMailMessage.class));
		then(deliveryRepository).should(never()).save(any());
	}

	@Test
	void send_EMAIL이_아닌_채널이면_400() {
		SendNotificationRequest sms = new SendNotificationRequest(
			"AUTH_SIGNUP_CODE", NotificationChannel.SMS, ADDRESS, null, Map.of("code", CODE));

		assertThatThrownBy(() -> service.send(sms))
			.extracting("errorCode").isEqualTo(DeliveryErrorCode.UNSUPPORTED_CHANNEL);
	}

	@Test
	void send_인증번호가_없으면_400이고_메일을_보내지_않는다() {
		SendNotificationRequest noCode = new SendNotificationRequest(
			"AUTH_SIGNUP_CODE", NotificationChannel.EMAIL, ADDRESS, null, Map.of());

		assertThatThrownBy(() -> service.send(noCode))
			.extracting("errorCode").isEqualTo(DeliveryErrorCode.MISSING_MESSAGE_VARIABLE);
		then(mailSender).should(never()).send(any(SimpleMailMessage.class));
	}

	private SendNotificationRequest request(String typeCode) {
		return new SendNotificationRequest(typeCode, NotificationChannel.EMAIL, ADDRESS, null, Map.of("code", CODE));
	}

	private NotificationDelivery savedDelivery() {
		ArgumentCaptor<NotificationDelivery> captor = ArgumentCaptor.forClass(NotificationDelivery.class);
		then(deliveryRepository).should().save(captor.capture());
		return captor.getValue();
	}
}
