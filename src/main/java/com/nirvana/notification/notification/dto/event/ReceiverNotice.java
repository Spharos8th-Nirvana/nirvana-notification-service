package com.nirvana.notification.notification.dto.event;

import com.nirvana.notification.notification.dto.NotificationContent;

// 받는 사람 한 명과 그에게 보낼 알림 재료. operator 면 이용자용 수신 설정을 적용하지 않는다
public record ReceiverNotice(String receiverUuid, boolean operator, NotificationContent content) {
}
