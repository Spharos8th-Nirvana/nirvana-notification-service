package com.nirvana.notification.common.event;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.nirvana.notification.common.time.UtcDateTimes;

import lombok.RequiredArgsConstructor;

// 같은 이벤트를 두 번 받아도 한 번만 처리되게 막는다 (컨벤션 09 멱등성)
// 업무 반영과 같은 트랜잭션이어야 하므로 트랜잭션 밖에서 부르면 실패한다 (MANDATORY)
@Component
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class EventDeduplicator {

	private final ProcessedEventRepository processedEventRepository;

	// 처음 받은 이벤트면 기록하고 true, 이미 처리한 이벤트면 false
	public boolean markFirstProcessing(EventEnvelope envelope) {
		return processedEventRepository.markProcessed(
			envelope.eventId(), envelope.eventType(), UtcDateTimes.now()) == 1;
	}
}
