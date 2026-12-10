package com.nirvana.notification.notification.dto.event;

import com.nirvana.notification.common.event.EventPayload;
import com.nirvana.notification.notification.dto.NotificationContent;

// 알림을 만드는 이벤트의 payload. 각 payload 가 자기 문구 재료(typeCode·변수·이동 대상)를 만든다
public interface NotificationEvent extends EventPayload {

	// 지금 받는 이벤트는 모두 schemaVersion 1 (팀 통합본 12/07)
	int SCHEMA_VERSION = 1;

	// 템플릿에 넣을 값과 이동 대상을 만든다
	NotificationContent toContent();
}
