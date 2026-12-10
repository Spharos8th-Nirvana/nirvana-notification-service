package com.nirvana.notification.notification.repository;

import java.time.Instant;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.data.mongodb.repository.Update;

import com.nirvana.notification.notification.entity.Notification;

public interface NotificationRepository extends MongoRepository<Notification, String> {

	// 인덱스 {receiverUuid, createdAt desc} 를 쓴다 (README)
	Page<Notification> findByReceiverUuid(String receiverUuid, Pageable pageable);

	// 받는 사람까지 함께 조건에 넣어, 남의 알림은 없는 것과 같게 만든다
	Optional<Notification> findByUuidAndReceiverUuid(String uuid, String receiverUuid);

	long countByReceiverUuidAndReadAtIsNull(String receiverUuid);

	// 안 읽은 알림만 한 번에 읽음으로 바꾼다. 바뀐 개수를 돌려준다
	@Query("{ 'receiverUuid': ?0, 'readAt': null }")
	@Update("{ '$set': { 'readAt': ?1 } }")
	long markAllRead(String receiverUuid, Instant readAt);
}
