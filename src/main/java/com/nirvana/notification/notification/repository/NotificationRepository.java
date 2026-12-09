package com.nirvana.notification.notification.repository;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.nirvana.notification.notification.entity.Notification;

public interface NotificationRepository extends MongoRepository<Notification, String> {
}
