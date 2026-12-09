package com.nirvana.notification.delivery.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import com.nirvana.notification.common.enums.NotificationChannel;
import com.nirvana.notification.common.persistence.ColumnTypes;
import com.nirvana.notification.common.time.UtcDateTimes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 발송 이력 (DDL notificationDeliveries). 본문은 저장하지 않는다
// 가입 전 인증번호 메일은 앱 알림이 없어서 notificationUuid 가 NULL 이다
@Entity
@Table(name = "notificationDeliveries")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class NotificationDelivery {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(columnDefinition = ColumnTypes.UUID, updatable = false)
	private String uuid;

	@Column(columnDefinition = ColumnTypes.UUID)
	private String notificationUuid;

	@Column(columnDefinition = ColumnTypes.UUID)
	private String receiverUuid;

	private String typeCode;

	private String maskedAddress;

	@Enumerated(EnumType.STRING)
	private NotificationChannel channel;

	@Enumerated(EnumType.STRING)
	private DeliveryStatus status;

	@Column(columnDefinition = ColumnTypes.TEXT)
	private String failureReason;

	private LocalDateTime sentAt;

	@Column(updatable = false)
	private LocalDateTime createdAt;

	private LocalDateTime updatedAt;

	@Builder
	private NotificationDelivery(String notificationUuid, String receiverUuid, String typeCode,
		String maskedAddress, NotificationChannel channel, DeliveryStatus status, String failureReason,
		LocalDateTime sentAt) {
		this.uuid = UUID.randomUUID().toString();
		this.notificationUuid = notificationUuid;
		this.receiverUuid = receiverUuid;
		this.typeCode = typeCode;
		this.maskedAddress = maskedAddress;
		this.channel = channel;
		this.status = status;
		this.failureReason = failureReason;
		this.sentAt = sentAt;
	}

	// 재발송이 끝나 앱 알림이 도착한 것으로 확인됐다. 이전 실패 사유는 지운다 (#9)
	public void markDelivered(LocalDateTime sentAt) {
		this.status = DeliveryStatus.SUCCESS;
		this.failureReason = null;
		this.sentAt = sentAt;
	}

	@PrePersist
	void onCreate() {
		this.createdAt = UtcDateTimes.now();
		this.updatedAt = this.createdAt;
	}

	@PreUpdate
	void onUpdate() {
		this.updatedAt = UtcDateTimes.now();
	}
}
