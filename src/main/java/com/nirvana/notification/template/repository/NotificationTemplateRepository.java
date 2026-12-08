package com.nirvana.notification.template.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.nirvana.notification.common.enums.NotificationChannel;
import com.nirvana.notification.template.entity.NotificationTemplate;

public interface NotificationTemplateRepository extends JpaRepository<NotificationTemplate, Long> {

	Optional<NotificationTemplate> findByUuid(String uuid);

	Optional<NotificationTemplate> findByTypeCodeAndChannel(String typeCode, NotificationChannel channel);

	boolean existsByTypeCodeAndChannel(String typeCode, NotificationChannel channel);

	// 값이 없는 조건은 건너뛴다
	@Query("""
		SELECT t FROM NotificationTemplate t
		WHERE (:typeCode IS NULL OR t.typeCode = :typeCode)
		  AND (:channel IS NULL OR t.channel = :channel)
		  AND (:active IS NULL OR t.active = :active)
		""")
	Page<NotificationTemplate> search(@Param("typeCode") String typeCode,
		@Param("channel") NotificationChannel channel, @Param("active") Boolean active, Pageable pageable);
}
