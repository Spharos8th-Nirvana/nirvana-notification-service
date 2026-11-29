# 배포 설정 가이드 (서비스 서버 + 개발 서버)

서비스 레포가 두 곳에 자동 배포되도록 하는 파일과 순서를 정리한 문서입니다.
이미 만든 서비스 레포는 템플릿이 바뀌어도 자동 반영되지 않으므로, 아래 파일을 직접 복사합니다.

## 두 서버

| 서버 | 언제 배포되나 | 워크플로 | DB |
| --- | --- | --- | --- |
| 서비스 서버(AWS) | `main` 에 머지(push)될 때 | `service-deploy.yml` | DB 서버(MySQL, EC2) |
| 개발 서버(수연 노트북) | `develop` 에 머지(push)될 때 | `service-dev-deploy.yml` | 노트북 로컬 MySQL(mysql-dev) |

- PR 단계에서는 서비스 서버 워크플로가 이미지 빌드만 검사합니다. 배포하지 않습니다.
- `service-dev-deploy.yml` 에는 `pull_request` 이벤트를 넣지 않습니다. 공개 레포와 self-hosted runner 조합의 보안 규칙입니다.

## 복사할 파일

| 파일 | 위치 | 방법 |
| --- | --- | --- |
| `Dockerfile` | 레포 루트 | 그대로 복사 |
| `.dockerignore` | 레포 루트 | 그대로 복사 |
| `service-deploy.yml` | `.github/workflows/` | 복사 후 맨 위 env 2개 수정 |
| `service-dev-deploy.yml` | `.github/workflows/` | 복사 후 맨 위 env 2개 수정(위와 같은 값) |
| `application.yml` | `src/main/resources/` | 통째로 덮어쓰지 말고 아래 블록만 합치기 |
| `build.gradle` | 레포 루트 | 의존성 3줄 추가(이미 있으면 생략) |

### 워크플로에서 바꿀 값 (파일 맨 위 env)

- `SERVICE_NAME`: 컨테이너 이름이자 서버 env 파일 이름. 보통 레포의 서비스 이름(예: `program-temple`).
- `SERVER_PORT`: 서비스마다 다른 번호. 수연이 배정한 번호를 사용합니다(같은 서버에서 겹치면 안 됨).
- 두 워크플로 파일의 값은 서로 같게 둡니다.

### application.yml 에 합칠 내용

- `spring.application.name`: 서비스 이름으로 변경. Eureka 이름이자 Gateway 주소(`/이름/...`)가 됩니다.
- DB 설정: `spring.datasource.*` 를 환경변수(`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`)로 받기. 접속 정보는 코드와 레포에 넣지 않습니다.
- `spring.jpa.hibernate.ddl-auto: none`
- camelCase 이름 매핑: `spring.jpa.hibernate.naming.physical-strategy: org.hibernate.boot.model.naming.PhysicalNamingStrategyStandardImpl`
  - DB 테이블·컬럼이 camelCase 입니다. 리눅스 MySQL 은 테이블 이름 대소문자를 구분하므로 `@Table` 이름이 DDL 과 글자 하나까지 같아야 합니다.
- `aws` 프로필 블록(Eureka 등록, `springdoc.api-docs.enabled: true`, `server.forward-headers-strategy: framework`)
- 이미 같은 키가 있으면 중복 선언하지 않습니다(같은 YAML 문서에 `spring:` 두 번 금지).

### build.gradle 에 추가할 의존성

```groovy
implementation 'org.springframework.cloud:spring-cloud-starter-netflix-eureka-client'
implementation 'org.springframework.boot:spring-boot-starter-data-jpa'
runtimeOnly 'com.mysql:mysql-connector-j'
```

## 연결 신청 (서버 쪽 준비는 수연이 함)

팀원이 수연에게 보낼 정보:

1. 레포 이름
2. `spring.application.name`
3. 사용할 DB 스키마 이름

수연이 하는 일:

- 서비스 서버: `/home/ubuntu/env/<SERVICE_NAME>.env` 작성, 포트 배정
- 개발 서버: `C:\dev-env\<SERVICE_NAME>.env` 작성, mysql-dev 에 스키마·DDL 준비, runner 접근 레포에 추가
- 비밀번호·IP·서버 주소는 채팅이나 레포에 쓰지 않습니다.

## 확인

- 서비스 서버: Eureka 등록 후 Gateway 경유 `/<서비스이름>/actuator/health` 가 UP. API 문서는 Gateway 통합 Swagger 화면에서 서비스 선택.
- 개발 서버: 노트북에서 `http://localhost:8761`(Eureka)에 등록되고 `http://localhost:8080/<서비스이름>/actuator/health` 가 UP.

## 주의

- `SERVICE_NAME` 을 `CHANGE_ME` 로 두고 머지하면 워크플로가 첫 단계에서 실패합니다(의도된 안전장치).
- env 파일이 없으면 배포가 실패합니다. 연결 신청 전에 머지하지 않습니다.
- 템플릿 레포 자신은 어느 서버에도 배포하지 않습니다.
- Config Server 프로필(`config-server`)은 그대로 유지합니다. 서버 배포(`aws` 프로필)는 Config Server 를 쓰지 않고 환경변수로 DB 정보를 받습니다. 지금 서버에 config-service 가 떠 있는지는 확인하지 못했습니다 [확인 필요].
- 실제 빌드·배포 검증은 첫 서비스 레포에서 이뤄집니다(템플릿 자체는 미검증).
