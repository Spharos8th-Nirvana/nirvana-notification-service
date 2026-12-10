package com.nirvana.notification.setting.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.nirvana.notification.common.enums.NotificationChannel;
import com.nirvana.notification.setting.entity.SettingType;
import com.nirvana.notification.setting.entity.UserNotificationSetting;

public interface UserNotificationSettingRepository extends JpaRepository<UserNotificationSetting, Long> {

	List<UserNotificationSetting> findByUserUuid(String userUuid);

	Optional<UserNotificationSetting> findByUserUuidAndSettingTypeAndChannel(String userUuid,
		SettingType settingType, NotificationChannel channel);
}
