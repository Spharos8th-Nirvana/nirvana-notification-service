package com.nirvana.notification.delivery.repository;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.nirvana.notification.common.enums.NotificationChannel;
import com.nirvana.notification.delivery.entity.DeliveryStatus;
import com.nirvana.notification.delivery.entity.NotificationDelivery;

public interface NotificationDeliveryRepository extends JpaRepository<NotificationDelivery, Long> {

	Optional<NotificationDelivery> findByUuid(String uuid);

	// 같은 알림이 이미 도착했는지 본다. 재발송 중복 방지 (#9)
	boolean existsByNotificationUuidAndStatus(String notificationUuid, DeliveryStatus status);

	// 값이 없는 조건은 건너뛴다. 기간은 생성 시각 기준이고 from·to 를 모두 포함한다
	@Query("""
		SELECT d FROM NotificationDelivery d
		WHERE (:status IS NULL OR d.status = :status)
		  AND (:typeCode IS NULL OR d.typeCode = :typeCode)
		  AND (:channel IS NULL OR d.channel = :channel)
		  AND (:from IS NULL OR d.createdAt >= :from)
		  AND (:to IS NULL OR d.createdAt <= :to)
		""")
	Page<NotificationDelivery> search(@Param("status") DeliveryStatus status, @Param("typeCode") String typeCode,
		@Param("channel") NotificationChannel channel, @Param("from") LocalDateTime from,
		@Param("to") LocalDateTime to, Pageable pageable);
}
