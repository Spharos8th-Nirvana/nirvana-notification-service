package com.nirvana.notification.setting.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.nirvana.notification.common.event.EventDeduplicator;
import com.nirvana.notification.common.event.EventEnvelope;
import com.nirvana.notification.setting.dto.event.MarketingConsentChangedPayload;
import com.nirvana.notification.setting.entity.MarketingConsentReplica;
import com.nirvana.notification.setting.repository.MarketingConsentReplicaRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

// 마케팅 동의 변경 이벤트로 발송용 사본을 갱신한다 (#7, NTF-052)
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MarketingConsentReplicaCommandService {

	private final MarketingConsentReplicaRepository replicaRepository;
	private final EventDeduplicator eventDeduplicator;

	// 처음 받은 이벤트만 반영한다. 처리 기록과 사본 갱신은 한 트랜잭션이라 둘 중 하나만 남지 않는다
	public void applyConsentChange(EventEnvelope envelope, MarketingConsentChangedPayload payload) {
		if (!eventDeduplicator.markFirstProcessing(envelope)) {
			log.info("Duplicate event ignored. eventId={}", envelope.eventId());
			return;
		}
		replicaRepository.findById(payload.userUuid())
			.ifPresentOrElse(
				replica -> applyIfNotOlder(replica, envelope, payload),
				() -> replicaRepository.save(newReplica(payload)));
	}

	// 기존 사본에 반영한다. 저장값보다 낮은 버전은 늦게 온 이벤트라 무시한다
	private void applyIfNotOlder(MarketingConsentReplica replica, EventEnvelope envelope,
		MarketingConsentChangedPayload payload) {
		boolean applied = replica.applyIfNotOlder(payload.emailAllowed(), payload.smsAllowed(), payload.sourceVersion());
		if (!applied) {
			log.info("Stale consent event ignored. eventId={} sourceVersion={} storedVersion={}",
				envelope.eventId(), payload.sourceVersion(), replica.getSourceVersion());
		}
	}

	// 처음 보는 사용자의 사본을 만든다
	private MarketingConsentReplica newReplica(MarketingConsentChangedPayload payload) {
		return MarketingConsentReplica.builder()
			.userUuid(payload.userUuid())
			.emailAllowed(payload.emailAllowed())
			.smsAllowed(payload.smsAllowed())
			.sourceVersion(payload.sourceVersion())
			.build();
	}
}
