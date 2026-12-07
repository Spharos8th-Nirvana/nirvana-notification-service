package com.nirvana.notification.delivery.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.nirvana.notification.delivery.entity.NotificationDelivery;

public interface NotificationDeliveryRepository extends JpaRepository<NotificationDelivery, Long> {
}
