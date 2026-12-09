package com.nirvana.notification.notification.client;

import java.util.List;

import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

// 운영자 조회 API 가 생기기 전까지 쓰는 임시 구현. 운영자 알림은 만들어지지 않는다
// [미구현] member 내부 API 가 정해지면 실제 구현으로 바꾼다
@Slf4j
@Component
public class StubTempleOperatorClient implements TempleOperatorClient {

	// 빈 목록을 돌려주고, 알림이 빠졌다는 것을 로그로 남긴다
	@Override
	public List<String> listOperatorUuids(String templeUuid) {
		log.warn("Temple operator lookup is not implemented. Operator notification skipped. templeUuid={}",
			templeUuid);
		return List.of();
	}
}
