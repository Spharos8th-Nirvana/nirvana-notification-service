package com.nirvana.notification.setting.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.nirvana.notification.common.event.EventDeduplicator;
import com.nirvana.notification.common.event.EventEnvelope;
import com.nirvana.notification.setting.dto.event.MarketingConsentChangedPayload;
import com.nirvana.notification.setting.entity.MarketingConsentReplica;
import com.nirvana.notification.setting.repository.MarketingConsentReplicaRepository;

@ExtendWith(MockitoExtension.class)
class MarketingConsentReplicaCommandServiceTest {

	private static final String USER = "user-uuid";

	@Mock
	private MarketingConsentReplicaRepository replicaRepository;
	@Mock
	private EventDeduplicator eventDeduplicator;
	@InjectMocks
	private MarketingConsentReplicaCommandService service;

	// processedEvents 의 INSERT IGNORE 처럼, 처음 본 eventId 만 true
	private final Set<String> processedEventIds = new HashSet<>();

	@BeforeEach
	void setUp() {
		given(eventDeduplicator.markFirstProcessing(any()))
			.willAnswer(invocation -> processedEventIds.add(invocation.<EventEnvelope>getArgument(0).eventId()));
	}

	@Test
	void applyConsentChange_처음_보는_사용자면_사본을_만든다() {
		given(replicaRepository.findById(USER)).willReturn(Optional.empty());

		service.applyConsentChange(envelope("e-1"), payload(true, false, 1));

		ArgumentCaptor<MarketingConsentReplica> captor = ArgumentCaptor.forClass(MarketingConsentReplica.class);
		then(replicaRepository).should().save(captor.capture());
		assertThat(captor.getValue().isEmailAllowed()).isTrue();
		assertThat(captor.getValue().isSmsAllowed()).isFalse();
		assertThat(captor.getValue().getSourceVersion()).isEqualTo(1);
	}

	@Test
	void applyConsentChange_같은_eventId를_두번_받아도_한번만_반영한다() {
		given(replicaRepository.findById(USER)).willReturn(Optional.empty());

		service.applyConsentChange(envelope("e-1"), payload(true, false, 1));
		service.applyConsentChange(envelope("e-1"), payload(true, false, 1));

		then(replicaRepository).should().findById(USER);
		then(replicaRepository).should().save(any());
	}

	@Test
	void applyConsentChange_더_높은_버전이면_반영한다() {
		MarketingConsentReplica replica = replica(3);
		given(replicaRepository.findById(USER)).willReturn(Optional.of(replica));

		service.applyConsentChange(envelope("e-2"), payload(false, true, 4));

		assertThat(replica.isEmailAllowed()).isFalse();
		assertThat(replica.isSmsAllowed()).isTrue();
		assertThat(replica.getSourceVersion()).isEqualTo(4);
	}

	@Test
	void applyConsentChange_낮은_버전은_늦게_온_이벤트라_무시한다() {
		MarketingConsentReplica replica = replica(3);
		given(replicaRepository.findById(USER)).willReturn(Optional.of(replica));

		service.applyConsentChange(envelope("e-3"), payload(false, true, 2));

		assertThat(replica.isEmailAllowed()).isTrue();
		assertThat(replica.getSourceVersion()).isEqualTo(3);
		then(replicaRepository).should(never()).save(any());
	}

	private MarketingConsentReplica replica(long sourceVersion) {
		return MarketingConsentReplica.builder()
			.userUuid(USER).emailAllowed(true).smsAllowed(false).sourceVersion(sourceVersion).build();
	}

	private EventEnvelope envelope(String eventId) {
		return new EventEnvelope(eventId, MarketingConsentChangedPayload.EVENT_TYPE, 1, null, "auth-service", null,
			null);
	}

	private MarketingConsentChangedPayload payload(boolean emailAllowed, boolean smsAllowed, long sourceVersion) {
		return new MarketingConsentChangedPayload(USER, emailAllowed, smsAllowed, sourceVersion);
	}
}
