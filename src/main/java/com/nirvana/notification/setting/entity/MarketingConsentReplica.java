package com.nirvana.notification.setting.entity;

import java.time.LocalDateTime;

import com.nirvana.notification.common.persistence.ColumnTypes;
import com.nirvana.notification.common.time.UtcDateTimes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 마케팅 수신 동의 사본 (DDL marketingConsentReplicas). 원본은 auth.marketingConsents
// 발송할 때 auth 를 부르지 않고 이 사본으로 동의 여부를 본다 (#10)
@Entity
@Table(name = "marketingConsentReplicas")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MarketingConsentReplica {

	@Id
	@Column(columnDefinition = ColumnTypes.UUID)
	private String userUuid;

	private boolean emailAllowed;

	private boolean smsAllowed;

	// 원본(auth)의 버전. 늦게 도착한 옛 이벤트를 걸러 내는 데 쓴다
	private long sourceVersion;

	private LocalDateTime updatedAt;

	// 처음 받은 사용자의 사본을 만든다
	@Builder
	private MarketingConsentReplica(String userUuid, boolean emailAllowed, boolean smsAllowed, long sourceVersion) {
		this.userUuid = userUuid;
		this.emailAllowed = emailAllowed;
		this.smsAllowed = smsAllowed;
		this.sourceVersion = sourceVersion;
	}

	// 지금 값보다 낮은 버전이 아니면 반영하고 true, 낮은 버전(늦게 온 이벤트)이면 무시하고 false
	public boolean applyIfNotOlder(boolean emailAllowed, boolean smsAllowed, long sourceVersion) {
		if (sourceVersion < this.sourceVersion) {
			return false;
		}
		this.emailAllowed = emailAllowed;
		this.smsAllowed = smsAllowed;
		this.sourceVersion = sourceVersion;
		return true;
	}

	// 저장 시각을 UTC 로 남긴다
	@PrePersist
	@PreUpdate
	void touch() {
		this.updatedAt = UtcDateTimes.now();
	}
}
