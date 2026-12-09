package com.nirvana.notification.delivery.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;

import com.nirvana.notification.common.enums.NotificationChannel;
import com.nirvana.notification.common.request.PageQuery;
import com.nirvana.notification.common.response.PageResponse;
import com.nirvana.notification.delivery.dto.request.DeliverySearchRequest;
import com.nirvana.notification.delivery.dto.response.DeliveryResponse;
import com.nirvana.notification.delivery.entity.DeliveryStatus;
import com.nirvana.notification.delivery.entity.NotificationDelivery;
import com.nirvana.notification.delivery.repository.NotificationDeliveryRepository;

@ExtendWith(MockitoExtension.class)
class DeliveryQueryServiceTest {

	@Mock
	private NotificationDeliveryRepository deliveryRepository;
	@Mock
	private DeliveryReader deliveryReader;
	@InjectMocks
	private DeliveryQueryService service;

	@Test
	void listDeliveries_조건을_그대로_넘기고_기간은_UTC_시각으로_바꾼다() {
		NotificationDelivery delivery = NotificationDelivery.builder()
			.typeCode("BOOKING_CONFIRMED").channel(NotificationChannel.IN_APP).status(DeliveryStatus.FAILED).build();
		given(deliveryRepository.search(eq(DeliveryStatus.FAILED), eq("BOOKING_CONFIRMED"),
			eq(NotificationChannel.IN_APP), eq(LocalDateTime.of(2026, 12, 1, 0, 0)),
			eq(LocalDateTime.of(2026, 12, 2, 0, 0)), any()))
			.willReturn(new PageImpl<>(List.of(delivery)));
		DeliverySearchRequest condition = new DeliverySearchRequest(DeliveryStatus.FAILED, "BOOKING_CONFIRMED",
			NotificationChannel.IN_APP, Instant.parse("2026-12-01T00:00:00Z"), Instant.parse("2026-12-02T00:00:00Z"));

		PageResponse<DeliveryResponse> result = service.listDeliveries(condition, new PageQuery(null, null));

		assertThat(result.content()).hasSize(1);
		assertThat(result.content().getFirst().status()).isEqualTo(DeliveryStatus.FAILED);
	}

	@Test
	void listDeliveries_조건이_없으면_null_로_넘긴다() {
		given(deliveryRepository.search(any(), any(), any(), any(), any(), any())).willReturn(new PageImpl<>(List.of()));

		service.listDeliveries(new DeliverySearchRequest(null, null, null, null, null), new PageQuery(null, null));

		then(deliveryRepository).should().search(eq(null), eq(null), eq(null), eq(null), eq(null), any());
	}
}
