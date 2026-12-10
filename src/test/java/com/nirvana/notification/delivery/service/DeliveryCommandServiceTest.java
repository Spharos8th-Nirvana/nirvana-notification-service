package com.nirvana.notification.delivery.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import com.nirvana.notification.common.enums.NotificationChannel;
import com.nirvana.notification.common.exception.BusinessException;
import com.nirvana.notification.delivery.dto.request.SendNotificationRequest;
import com.nirvana.notification.delivery.dto.response.SendNotificationResponse;
import com.nirvana.notification.delivery.entity.DeliveryStatus;
import com.nirvana.notification.delivery.entity.NotificationDelivery;
import com.nirvana.notification.delivery.exception.DeliveryErrorCode;
import com.nirvana.notification.delivery.repository.NotificationDeliveryRepository;
import com.nirvana.notification.template.entity.NotificationTemplate;
import com.nirvana.notification.template.exception.TemplateErrorCode;
import com.nirvana.notification.template.service.TemplateReader;

@ExtendWith(MockitoExtension.class)
class DeliveryCommandServiceTest {

	private static final String TYPE = "AUTH_SIGNUP_CODE";
	private static final String CODE = "482913";
	private static final String ADDRESS = "abcdef@gmail.com";

	@Mock
	private JavaMailSender mailSender;
	@Mock
	private NotificationDeliveryRepository deliveryRepository;
	@Mock
	private TemplateReader templateReader;

	private DeliveryCommandService service;

	@BeforeEach
	void setUp() {
		service = new DeliveryCommandService(new EmailSender(mailSender, "sender@example.com"), deliveryRepository,
			templateReader);
	}

	@Test
	void send_성공하면_마스킹한_주소로_SUCCESS_이력을_남기고_인증번호는_저장하지_않는다() {
		givenActiveTemplate();

		SendNotificationResponse response = service.send(request(Map.of("code", CODE)));

		NotificationDelivery saved = savedDelivery();
		assertThat(saved.getStatus()).isEqualTo(DeliveryStatus.SUCCESS);
		assertThat(saved.getMaskedAddress()).isEqualTo("ab***@gmail.com");
		assertThat(saved.getNotificationUuid()).isNull();
		assertThat(saved.getSentAt()).isNotNull();
		assertThat(saved.getFailureReason()).isNull();
		assertThat(saved).hasNoNullFieldsOrPropertiesExcept(
			"id", "notificationUuid", "receiverUuid", "failureReason", "createdAt", "updatedAt");
		// 이력의 문자열 칸 어디에도 인증번호가 없다
		assertThat(List.of(saved.getUuid(), saved.getTypeCode(), saved.getMaskedAddress()))
			.noneMatch(value -> value.contains(CODE));
		assertThat(response.deliveryUuid()).isEqualTo(saved.getUuid());
	}

	@Test
	void send_메일에는_템플릿의_제목과_변수를_채운_본문이_들어간다() {
		givenActiveTemplate();

		service.send(request(Map.of("code", CODE)));

		ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
		then(mailSender).should().send(captor.capture());
		SimpleMailMessage mail = captor.getValue();
		assertThat(mail.getTo()).containsExactly(ADDRESS);
		assertThat(mail.getSubject()).isEqualTo("NIRVANA 회원가입 인증번호");
		assertThat(mail.getText()).isEqualTo("인증번호: " + CODE + "\n5분 이내에 입력해주세요.");
	}

	@Test
	void send_사용할_템플릿이_없으면_보내지_않고_SKIPPED_이력을_남기고_409() {
		// 없는 템플릿과 사용 중지된 템플릿은 Reader 가 모두 빈 값으로 돌려준다
		given(templateReader.findActiveTemplate(TYPE, NotificationChannel.EMAIL)).willReturn(Optional.empty());

		assertThatThrownBy(() -> service.send(request(Map.of("code", CODE))))
			.extracting("errorCode").isEqualTo(DeliveryErrorCode.TEMPLATE_NOT_AVAILABLE);

		then(mailSender).should(never()).send(any(SimpleMailMessage.class));
		NotificationDelivery saved = savedDelivery();
		assertThat(saved.getStatus()).isEqualTo(DeliveryStatus.SKIPPED);
		assertThat(saved.getFailureReason()).isEqualTo("TEMPLATE_NOT_AVAILABLE");
		assertThat(saved.getSentAt()).isNull();
	}

	@Test
	void send_SMTP_실패면_FAILED_이력을_남기고_503() {
		givenActiveTemplate();
		willThrow(new MailSendException("smtp down " + ADDRESS)).given(mailSender).send(any(SimpleMailMessage.class));

		assertThatThrownBy(() -> service.send(request(Map.of("code", CODE))))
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
		givenActiveTemplate();
		given(deliveryRepository.save(any())).willThrow(new IllegalStateException("db down"));

		SendNotificationResponse response = service.send(request(Map.of("code", CODE)));

		assertThat(response.deliveryUuid()).isNotBlank();
	}

	@Test
	void send_EMAIL이_아닌_채널이면_400() {
		SendNotificationRequest sms = new SendNotificationRequest(
			TYPE, NotificationChannel.SMS, ADDRESS, null, Map.of("code", CODE));

		assertThatThrownBy(() -> service.send(sms))
			.extracting("errorCode").isEqualTo(DeliveryErrorCode.UNSUPPORTED_CHANNEL);
	}

	@Test
	void send_인증번호가_없으면_400이고_메일을_보내지_않는다() {
		givenActiveTemplate();

		assertThatThrownBy(() -> service.send(request(Map.of())))
			.extracting("errorCode").isEqualTo(TemplateErrorCode.MISSING_MESSAGE_VARIABLE);
		then(mailSender).should(never()).send(any(SimpleMailMessage.class));
	}

	private void givenActiveTemplate() {
		NotificationTemplate template = NotificationTemplate.builder()
			.typeCode(TYPE)
			.channel(NotificationChannel.EMAIL)
			.title("NIRVANA 회원가입 인증번호")
			.content("인증번호: {{code}}\n5분 이내에 입력해주세요.")
			.active(true)
			.createdBy("admin-uuid")
			.build();
		given(templateReader.findActiveTemplate(TYPE, NotificationChannel.EMAIL)).willReturn(Optional.of(template));
	}

	private SendNotificationRequest request(Map<String, String> variables) {
		return new SendNotificationRequest(TYPE, NotificationChannel.EMAIL, ADDRESS, null, variables);
	}

	private NotificationDelivery savedDelivery() {
		ArgumentCaptor<NotificationDelivery> captor = ArgumentCaptor.forClass(NotificationDelivery.class);
		then(deliveryRepository).should().save(captor.capture());
		return captor.getValue();
	}
}
