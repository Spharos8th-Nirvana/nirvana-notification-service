package com.nirvana.notification.setting.entity;

import java.time.LocalDateTime;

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

// 사용자가 바꾼 수신 설정 (DDL userNotificationSettings). 행이 없으면 켜짐이다
// 거래 알림의 앱 알림함은 항상 저장하므로 그 조합의 행은 만들지 않는다 (DDL 제약, 서비스에서 먼저 막는다)
@Entity
@Table(name = "userNotificationSettings")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserNotificationSetting {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(columnDefinition = ColumnTypes.UUID, updatable = false)
	private String userUuid;

	@Enumerated(EnumType.STRING)
	@Column(updatable = false)
	private SettingType settingType;

	@Enumerated(EnumType.STRING)
	@Column(updatable = false)
	private NotificationChannel channel;

	private boolean enabled;

	@Column(updatable = false)
	private LocalDateTime createdAt;

	private LocalDateTime updatedAt;

	@Builder
	private UserNotificationSetting(String userUuid, SettingType settingType, NotificationChannel channel,
		boolean enabled) {
		this.userUuid = userUuid;
		this.settingType = settingType;
		this.channel = channel;
		this.enabled = enabled;
	}

	// 켜짐·꺼짐을 바꾼다
	public void changeEnabled(boolean enabled) {
		this.enabled = enabled;
	}

	// 거래 알림의 앱 알림함은 끌 수 없다
	public static boolean isLocked(SettingType settingType, NotificationChannel channel) {
		return settingType == SettingType.TRANSACTION && channel == NotificationChannel.IN_APP;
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
