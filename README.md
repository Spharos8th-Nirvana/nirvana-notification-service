# Notification Service

## 서비스 개요

- 목적: 다른 서비스(예약·결제·회원 등)에서 생긴 일을 받아 사용자에게 알림을 보내고, 발송 이력을 관리한다
- 담당자 / 백업 리뷰어: susu2407 (수연) / 미정
- 소유 데이터와 운영 책임: `nirvana_notification` 스키마 (알림 발송 요청·발송 이력). 다른 서비스의 DB 는 직접 조회하지 않는다
- API 문서: 로컬 [Swagger UI](http://localhost:8086/swagger-ui/index.html), 서버는 Gateway 통합 Swagger (주소는 팀 Notion)
- 기본 포트 / 헬스체크: `8086` (팀 포트표 확정값) / `http://localhost:8086/actuator/health`

## 추가 실행 조건

- JDK 21
- MySQL 에 `nirvana_notification` 스키마가 있어야 한다
- 환경변수 `DB_USERNAME`, `DB_PASSWORD` (필요하면 `DB_URL`)
- 서버(aws 프로필)에서는 Eureka(`http://eureka:8761/eureka/`)에 등록된다
- Kafka 등 메시지 연결은 아직 없음 (추가 시 이 칸에 적는다)
- 앞으로 붙을 실행 조건 (기능 이슈에서 추가)
  - 메일 발송 SMTP 설정: #5
  - Kafka 이벤트 수신: #7
  - MongoDB 알림 본문 저장: #7, #8

## 이름 규칙

| 항목 | 값 |
| --- | --- |
| Gradle 프로젝트 | nirvana-notification-service |
| Java 패키지 | com.nirvana.notification |
| 시작 클래스 | NotificationServiceApplication |
| 애플리케이션 이름 | notification-service |
| 배포 이름 (SERVICE_NAME) | notification |

## 패키지 구조

| 패키지 | 내용 |
| --- | --- |
| `common.response` | 공통 응답 `ApiResponse`, `ApiError`, `PageResponse` |
| `common.exception` | `ErrorCode`, `CommonErrorCode`, `BusinessException`, `GlobalExceptionHandler` |

- 기능 패키지(템플릿, 발송 이력, 수신 설정 등)는 기능 이슈에서 추가한다.
- 시간은 UTC 로 저장한다 (팀 컨벤션 04). DB 접속 기본값도 `serverTimezone=UTC`.

## 로컬 실행

- 사전 요구사항은 JDK 21입니다.
- macOS와 Linux: `./gradlew bootRun`
- Windows PowerShell: `.\gradlew.bat bootRun`
- Windows Git Bash: `./gradlew bootRun`
- DB 접속 정보는 환경변수 `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` 로 넣습니다. 레포에는 넣지 않습니다.
- 기본 local 프로필은 Config Server 없이 시작하며 Swagger UI를 활성화합니다.
- 다른 프로필에서는 API 문서와 Swagger UI가 기본으로 비활성화됩니다.

### Config Server 사용

- `SPRING_PROFILES_ACTIVE=config-server`로 설정합니다.
- 로컬 Swagger UI도 함께 사용하려면 `local,config-server`로 설정합니다.
- `CONFIG_SERVER_URL` 기본값은 `http://localhost:8888`입니다.

## 배포

- develop 에 머지 → 개발 서버(인프라 PC) 자동 배포
- main 에 머지 → 서비스 서버(AWS) 자동 배포
- 자세한 내용: [배포 설정 가이드](docs/DEPLOY_SETUP.md)

## 빌드·테스트

macOS, Linux, Windows Git Bash:

```bash
./gradlew build
```

Windows PowerShell:

```powershell
.\gradlew.bat build
```

JAR만 빌드하려면 bootJar를 사용합니다.
현재 기본 CI는 develop·main 대상 PR에서 bootJar를 실행합니다.

## 개발 규칙

개발과 기여 방법은 [CONTRIBUTING.md](CONTRIBUTING.md)를 참고하세요.
