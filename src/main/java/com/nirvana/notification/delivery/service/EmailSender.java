package com.nirvana.notification.delivery.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

// 메일을 실제로 보낸다. 즉시 발송(#5)과 관리자 수동 발송(#34)이 함께 쓴다
// 실패하면 MailException 이 그대로 올라간다. 호출한 쪽이 이력에 FAILED 로 남긴다
@Component
public class EmailSender {

	private final JavaMailSender mailSender;
	private final String senderEmail;

	public EmailSender(JavaMailSender mailSender, @Value("${spring.mail.username}") String senderEmail) {
		this.mailSender = mailSender;
		this.senderEmail = senderEmail;
	}

	public void send(String to, String subject, String body) throws MailException {
		SimpleMailMessage mail = new SimpleMailMessage();
		mail.setFrom(senderEmail);
		mail.setTo(to);
		mail.setSubject(subject);
		mail.setText(body);
		mailSender.send(mail);
	}
}
