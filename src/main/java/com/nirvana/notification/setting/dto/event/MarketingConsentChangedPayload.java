package com.nirvana.notification.setting.dto.event;

import com.nirvana.notification.common.event.EventPayload;
import com.nirvana.notification.common.event.InvalidEventException;

// auth 가 보내는 MarketingConsentChanged 이벤트의 payload (auth README "마케팅 수신 동의 이벤트")
// 빠진 값을 알아내려고 감싼 타입(Boolean·Long)으로 받는다
public record MarketingConsentChangedPayload(
	String userUuid,
	Boolean emailAllowed,
	Boolean smsAllowed,
	Long sourceVersion
) implements EventPayload {

	public static final String EVENT_TYPE = "MarketingConsentChanged";
	public static final int SCHEMA_VERSION = 1;

	// 사본을 갱신하는 데 필요한 값이 모두 있는지 확인한다. 없으면 형식 오류(DLT)
	@Override
	public void validate() {
		if (EventPayload.isBlank(userUuid) || emailAllowed == null || smsAllowed == null || sourceVersion == null) {
			throw new InvalidEventException(EVENT_TYPE + " payload is missing required fields");
		}
	}
}
