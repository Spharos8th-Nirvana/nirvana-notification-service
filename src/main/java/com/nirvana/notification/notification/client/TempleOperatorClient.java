package com.nirvana.notification.notification.client;

import java.util.List;

// 사찰 운영자 목록을 다른 서비스에서 받아 온다 (19·21번 알림 받는 사람)
// [논의 필요] (member 담당) templeUuid 로 운영자 uuid 목록을 주는 내부 API 유무·경로 (팀 통합본 "미정")
public interface TempleOperatorClient {

	// 사찰의 운영자 uuid 목록. 없으면 빈 목록
	List<String> listOperatorUuids(String templeUuid);
}
