package com.nirvana.notification.delivery.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import com.nirvana.notification.common.enums.NotificationChannel;
import com.nirvana.notification.common.exception.BusinessException;
import com.nirvana.notification.common.privacy.EmailMasker;
import com.nirvana.notification.common.time.UtcDateTimes;
import com.nirvana.notification.delivery.dto.request.SendNotificationRequest;
import com.nirvana.notification.delivery.dto.response.SendNotificationResponse;
import com.nirvana.notification.delivery.entity.DeliveryStatus;
import com.nirvana.notification.delivery.entity.NotificationDelivery;
import com.nirvana.notification.delivery.exception.DeliveryErrorCode;
import com.nirvana.notification.delivery.repository.NotificationDeliveryRepository;
import com.nirvana.notification.template.entity.NotificationTemplate;
import com.nirvana.notification.template.service.TemplateReader;
import com.nirvana.notification.template.service.TemplateRenderer;

import lombok.extern.slf4j.Slf4j;

// 즉시 발송 (#5): 메일을 보낸 뒤 결과를 이력에 한 번 저장한다 (12/07 결정)
// 문구는 관리자가 등록한 템플릿을 쓴다. 없거나 사용 중지면 보내지 않고 SKIPPED 로 남긴다 (#6)
// SMTP 대기(최대 5초) 동안 DB 트랜잭션을 잡지 않으려고 클래스에 @Transactional 을 두지 않는다
@Slf4j
@Service
public class DeliveryCommandService {

	private static final String TEMPLATE_NOT_AVAILABLE = DeliveryErrorCode.TEMPLATE_NOT_AVAILABLE.name();

	private final JavaMailSender mailSender;
	private final NotificationDeliveryRepository deliveryRepository;
	private final TemplateReader templateReader;
	private final String senderEmail;

	public DeliveryCommandService(JavaMailSender mailSender, NotificationDeliveryRepository deliveryRepository,
		TemplateReader templateReader, @Value("${spring.mail.username}") String senderEmail) {
		this.mailSender = mailSender;
		this.deliveryRepository = deliveryRepository;
		this.templateReader = templateReader;
		this.senderEmail = senderEmail;
	}

	public SendNotificationResponse send(SendNotificationRequest request) {
		validateChannel(request.channel());
		NotificationTemplate template = templateReader.findActiveTemplate(request.typeCode(), request.channel())
			.orElseThrow(() -> skip(request));
		String subject = TemplateRenderer.render(template.getTitle(), request.variables());
		String body = TemplateRenderer.render(template.getContent(), request.variables());

		NotificationDelivery delivery = sendEmail(request, subject, body);
		saveHistory(delivery);

		if (delivery.getStatus() == DeliveryStatus.FAILED) {
			throw new BusinessException(DeliveryErrorCode.EMAIL_DELIVERY_FAILED);
		}
		return SendNotificationResponse.from(delivery);
	}

	// SMS·앱 알림 즉시 발송은 범위 밖 (#5 범위 제외)
	private void validateChannel(NotificationChannel channel) {
		if (channel != NotificationChannel.EMAIL) {
			throw new BusinessException(DeliveryErrorCode.UNSUPPORTED_CHANNEL);
		}
	}

	// 호출한 서비스가 "안 보냈다"를 알 수 있게 오류로 응답한다 (12/07 결정)
	private BusinessException skip(SendNotificationRequest request) {
		log.warn("Notification skipped: no active template. type={} channel={}",
			request.typeCode(), request.channel());
		saveHistory(newDelivery(request, DeliveryStatus.SKIPPED, TEMPLATE_NOT_AVAILABLE));
		return new BusinessException(DeliveryErrorCode.TEMPLATE_NOT_AVAILABLE);
	}

	private NotificationDelivery sendEmail(SendNotificationRequest request, String subject, String body) {
		SimpleMailMessage mail = new SimpleMailMessage();
		mail.setFrom(senderEmail);
		mail.setTo(request.address());
		mail.setSubject(subject);
		mail.setText(body);
		try {
			mailSender.send(mail);
			return newDelivery(request, DeliveryStatus.SUCCESS, null);
		} catch (MailException e) {
			// 예외 메시지에 받는 주소가 들어갈 수 있어 종류만 남긴다
			String reason = e.getClass().getSimpleName();
			log.warn("Email delivery failed. type={} reason={}", request.typeCode(), reason);
			return newDelivery(request, DeliveryStatus.FAILED, reason);
		}
	}

	private NotificationDelivery newDelivery(SendNotificationRequest request, DeliveryStatus status,
		String failureReason) {
		return NotificationDelivery.builder()
			.receiverUuid(request.receiverUuid())
			.typeCode(request.typeCode())
			.maskedAddress(EmailMasker.mask(request.address()))
			.channel(request.channel())
			.status(status)
			.failureReason(failureReason)
			.sentAt(status == DeliveryStatus.SUCCESS ? UtcDateTimes.now() : null)
			.build();
	}

	// 메일은 이미 나갔으므로 이력 저장이 실패해도 발송 결과는 그대로 돌려준다 (사용자는 메일을 받았다)
	private void saveHistory(NotificationDelivery delivery) {
		try {
			deliveryRepository.save(delivery);
		} catch (RuntimeException e) {
			log.error("Failed to save delivery history. deliveryUuid={} status={}",
				delivery.getUuid(), delivery.getStatus(), e);
		}
	}
}
