package com.nirvana.notification.template.entity;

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

// 알림 템플릿 (DDL notificationTemplates). 알림 종류 + 채널 조합은 하나만 (UK_notificationTemplates_type_channel)
@Entity
@Table(name = "notificationTemplates")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class NotificationTemplate {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(columnDefinition = ColumnTypes.UUID, updatable = false)
	private String uuid;

	// 알림 종류와 채널은 템플릿을 구분하는 값이라 등록 뒤 바꾸지 않는다
	@Column(updatable = false)
	private String typeCode;

	@Enumerated(EnumType.STRING)
	@Column(updatable = false)
	private NotificationChannel channel;

	private String title;

	@Column(columnDefinition = ColumnTypes.TEXT)
	private String content;

	private boolean active;

	@Column(updatable = false)
	private LocalDateTime createdAt;

	private LocalDateTime updatedAt;

	@Column(columnDefinition = ColumnTypes.UUID, updatable = false)
	private String createdBy;

	@Column(columnDefinition = ColumnTypes.UUID)
	private String updatedBy;

	@Builder
	private NotificationTemplate(String typeCode, NotificationChannel channel, String title, String content,
		boolean active, String createdBy) {
		this.uuid = UUID.randomUUID().toString();
		this.typeCode = typeCode;
		this.channel = channel;
		this.title = title;
		this.content = content;
		this.active = active;
		this.createdBy = createdBy;
	}

	public void changeContent(String title, String content, String updatedBy) {
		this.title = title;
		this.content = content;
		this.updatedBy = updatedBy;
	}

	public void changeActive(boolean active, String updatedBy) {
		this.active = active;
		this.updatedBy = updatedBy;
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
