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
- 환경변수 `INTERNAL_TOKEN_SECRET`: Gateway 와 같은 값, 32자 이상. 없으면 서비스가 기동하지 않는다 (#14)
  - Gateway 를 거친 요청은 `X-Internal-Token` 으로 확인한다. 헤더 없이 오는 서비스 간 `/internal/**` 호출은 인증하지 않고, 헤더 값이 틀리면 401 (팀 공통 패키지 `nirvana-internal-auth-filter` 0.1.1)
- 빌드할 때 환경변수 `NIRVANA_PACKAGES_USER`, `NIRVANA_PACKAGES_TOKEN`(`read:packages` 권한 토큰): 공통 패키지를 GitHub Packages 에서 받는다
- 서버(aws 프로필)에서는 Eureka(`http://eureka:8761/eureka/`)에 등록된다
- Kafka 이벤트 수신 (#7): 환경변수 `KAFKA_BOOTSTRAP_SERVERS` (기본 `localhost:9092`, auth 와 같은 이름)
  - 구독 (토픽 기본값은 팀 통합본 12/07, 환경변수로 바꿀 수 있음)

    | 이벤트 | 토픽 기본값 | 그룹 |
    | --- | --- | --- |
    | 3 마케팅 동의 변경 | `nirvana.auth.marketing-consent-changed` | `notification-marketing-consent` |
    | 16·17·18 예약 취소·확정·이용완료 | `nirvana.booking.booking-lifecycle` | `notification-booking` |
    | 19 사찰 운영 상태 변경 | `nirvana.temple.temple-status-changed` | `notification-temple` |
    | 21 관리자 프로그램 중지 | `nirvana.program.program-admin-suspended` | `notification-program` |
    | 8~12 가상계좌·환불 | `nirvana.payment.<이벤트 kebab>` 5개 | `notification-payment` |

  - 처리 못 한 이벤트는 `nirvana.dlt.<그룹>` 토픽으로 보낸다 (위 그룹 5개 → DLT 5개). 토픽이 자동 생성되지 않는 설정이면 미리 만든다 (원본과 파티션 수 같게)
  - 로컬에서 Kafka 없이 띄우려면 `NOTIFICATION_KAFKA_LISTENER_ENABLED=false`
- 메일 발송(Gmail SMTP): 환경변수 `GMAIL_SMTP_USERNAME`(발신 주소), `GMAIL_SMTP_APP_PASSWORD`(앱 비밀번호) (#5)
  - auth 와 같은 이름이다. 값이 없어도 서비스는 뜨고 헬스체크도 UP 이다. 발송만 실패해 503 을 돌려준다
  - 메일 헬스체크는 끈다. SMTP 장애가 서비스 전체를 DOWN 으로 만들지 않게 하기 위해서다 (#21)
- MongoDB 앱 알림함 (#7): 환경변수 `MONGO_URI`, DB 이름 `nirvana_notification`, 컬렉션 `notifications`
  - 값이 없어도 서비스는 뜬다. 알림 저장만 실패하고 이벤트는 재시도 뒤 DLT 로 간다
  - Mongo 헬스체크는 기본 끔. 연결을 확인한 서버에서 `MANAGEMENT_HEALTH_MONGO_ENABLED=true`
  - 인덱스는 `Notification` 에 선언돼 있다. 기본은 만들지 않는다 (기동 때 Mongo 연결이 필요해져서, 로컬처럼 Mongo 가 없는 환경에서 서비스가 안 뜰 수 있음). 서버에서 환경변수 `MONGO_AUTO_INDEX_CREATION=true` 로 켜면 앱이 `{receiverUuid: 1, createdAt: -1}` 인덱스를 만든다 (#33). Mongo 계정에 인덱스 생성 권한이 필요하다. 직접 만들려면 `db.notifications.createIndex({receiverUuid: 1, createdAt: -1})`
- 앱 알림 문구는 `IN_APP` 템플릿을 등록해야 만들어진다. 없으면 알림을 건너뛰고 WARN 로그 (#6 과 같은 기준). 12개를 한 번에 넣으려면 `scripts/in-app-templates.sql` 을 MySQL 에서 실행한다 (이미 있는 것은 건너뜀, 임시 문구 `[임의]`). 등록할 typeCode 와 변수는 아래 "앱 알림 템플릿"

## 이름 규칙

| 항목 | 값 |
| --- | --- |
| Gradle 프로젝트 | nirvana-notification-service |
| Java 패키지 | com.nirvana.notification |
| 시작 클래스 | NotificationServiceApplication |
| 애플리케이션 이름 | notification-service |
| 배포 이름 (SERVICE_NAME) | notification |

## 패키지 구조

기능별 폴더 안에 계층 폴더를 둔다. 한 기능의 파일을 한 곳에서 찾고 고치기 위해서다 (#12, 팀 컨벤션 05 "패키지 구조는 서비스 특성에 따라 조정").

```text
com.nirvana.notification
├── common/          두 기능 이상이 쓰는 것 (응답·예외·시간·인증·이벤트 수신 공통)
├── delivery/        발송·발송 이력·재발송 (#5, #9)
├── template/        알림 템플릿 관리 (#6)
├── notification/    이벤트 수신·알림 생성·조회·읽음 (#7, #8)
└── setting/         수신 설정·마케팅 동의 사본 (#10)
```

- 기능 폴더 안: `controller` / `dto`(`request`, `response`) / `service` / `entity` / `repository` / `exception` / `client` / `consumer` 중 필요한 것만

### 현재 있는 패키지

| 패키지 | 내용 |
| --- | --- |
| `common.response` | 공통 응답 `ApiResponse`, `ApiError`, `PageResponse` |
| `common.exception` | `ErrorCode`, `CommonErrorCode`, `BusinessException`, `GlobalExceptionHandler` |
| `common.time` | `UtcDateTimes` (UTC 현재 시각, 응답용 `Instant` 변환) |
| `common.persistence` | `ColumnTypes` (DDL 칸 타입) |
| `common.privacy` | `EmailMasker` (이메일 마스킹) |
| `common.enums` | `NotificationChannel` (발송·템플릿이 함께 씀) |
| `common.request` | `PageQuery` (목록 페이지 조건) |
| `common.event` | 이벤트 봉투 읽기 `EventEnvelopeReader`, 중복 처리 막기 `EventDeduplicator`(`processedEvents`), 실패 재시도·DLT `KafkaErrorHandlingConfig` (#7) |
| `delivery` | 즉시 발송 내부 API `POST /internal/notifications/send`, 발송 이력 `notificationDeliveries` (#5), 관리자 발송 이력·재발송 API `/api/v1/admin/notification-deliveries` (#9) |
| `template` | 관리자 템플릿 API `/api/v1/admin/notification-templates`, `notificationTemplates`, 본문 변수 `{{이름}}` (#6) |
| `setting` | 마케팅 동의 변경 이벤트 소비자, 발송용 사본 `marketingConsentReplicas` (#7), 수신 설정 API `/api/v1/notification-settings` (#10) |
| `notification` | 예약·사찰·프로그램·결제 이벤트 소비자, 앱 알림 저장 (MongoDB `notifications`), 사찰 운영자 조회 client (지금은 Stub) (#7), 내 알림함 API `/api/v1/notifications` (#8) |

- 앱 알림함 API (#8): 이용자·운영자(ADMIN 제외)가 자기 알림만 본다. 남의 알림은 없는 것과 같게 404 `NOTIFICATION_NOT_FOUND`
  - `GET /api/v1/notifications?page=&size=` 최신순 목록, `GET /api/v1/notifications/{notificationUuid}` 상세(읽음 처리 안 함)
  - `GET /api/v1/notifications/unread-count` 안 읽은 개수
  - `PATCH /api/v1/notifications/{notificationUuid}/read` 읽음, `PATCH /api/v1/notifications/read-all` 전체 읽음
- 수신 설정 API (#10): 이용자(USER)만. 바꾼 항목만 행으로 저장하고 행이 없으면 켜짐
  - `GET /api/v1/notification-settings` 종류(`TRANSACTION`·`REMINDER`)×채널 전체, `PATCH /api/v1/notification-settings` 바꿀 항목만 전송
  - 거래 알림(`TRANSACTION`)의 앱 알림함(`IN_APP`)은 끌 수 없다 (400 `SETTING_NOT_CHANGEABLE`)
  - 알림 종류별 분류는 `ReceivePolicy` 에 있다. 기한 임박(`VIRTUAL_ACCOUNT_DEPOSIT_DUE_SOON`)만 `REMINDER`, 나머지는 `TRANSACTION`
  - 꺼 둔 이용자의 앱 알림은 만들지 않고 이력에 `SKIPPED`(`RECEIVE_DISABLED`). 운영자 알림과 인증번호 메일에는 적용하지 않는다
  - 이메일·SMS 설정은 저장만 한다 (이벤트로 이메일·SMS 를 보내는 곳이 아직 없음). 마케팅 동의 사본 확인은 마케팅 알림을 만들 때 구현
- 발송 문구는 템플릿에서 읽는다. 템플릿이 없거나 사용 중지면 보내지 않고 이력에 `SKIPPED`, 409 `TEMPLATE_NOT_AVAILABLE` (#6)
- 템플릿 관리자 API (#6): ADMIN 만. `POST /api/v1/admin/notification-templates` 등록, `GET` 목록, `GET .../{templateUuid}` 상세, `PUT .../{templateUuid}` 수정, `PATCH .../{templateUuid}/active` 사용 여부
- 발송 이력 관리자 API (#9): ADMIN 만. 이벤트로 만든 앱 알림은 저장 때 `SUCCESS` 로 기록한다
  - `GET /api/v1/admin/notification-deliveries` 목록(`status`·`typeCode`·`channel`·`from`·`to` 필터, `from` 이상 `to` 이하), `GET .../{deliveryUuid}` 상세
  - `POST .../{deliveryUuid}/resend` 재발송. 앱 알림이 연결된 `FAILED` 건만, 알림 문서가 있으면 `SUCCESS` 로 바로잡는다. 이미 성공한 건은 409 `ALREADY_DELIVERED`
  - 메일은 받는 주소 원문·본문을 저장하지 않아 재발송할 수 없다 (409 `RESEND_NOT_SUPPORTED`)
  - 메일 수동 발송 (#34): `POST /api/v1/admin/notification-deliveries/manual-send` 받는 주소·제목·본문을 관리자가 입력해 새 메일을 보낸다. 실패한 메일은 이력 목록의 `status=FAILED` 로 찾는다
  - 수동 발송 결과는 새 이력 행(`ADMIN_MANUAL_EMAIL`)으로 남는다. 주소는 마스킹하고 본문은 저장하지 않으며, 보낸 관리자는 로그로만 남는다
  - 실패하면 이력에 `FAILED` 를 남기고 503 `EMAIL_DELIVERY_FAILED`

### 규칙

- 기능 폴더 이름은 API 리소스 기준
  - `/api/v1/notifications`, `/api/v1/notification-settings`, `/api/v1/admin/notification-templates`, `/api/v1/admin/notification-deliveries`
- 쓰지 않는 하위 폴더는 미리 만들지 않는다
- 다른 기능의 데이터가 필요하면 그 기능의 Service·Reader 를 호출한다. Repository 를 직접 가져다 쓰지 않는다
- 두 기능 이상이 쓰는 것만 `common/` 으로 올린다
- JPA·MongoDB 스캔은 루트 패키지(`com.nirvana.notification`) 기준
- 시간은 UTC 로 저장한다 (팀 컨벤션 04). DB 접속 기본값도 `serverTimezone=UTC`

### 이벤트(Kafka) 코드 위치

알림 서비스는 Kafka 이벤트를 받아 일하는 비중이 크다. 이벤트 계약(봉투·토픽·그룹·실패 처리)은 팀 통합 이벤트 문서를 따른다 (팀 컨벤션 09).

| 무엇 | 위치 | 예 |
| --- | --- | --- |
| 소비자(`@KafkaListener`) | 그 이벤트로 일을 하는 기능 폴더의 `consumer/` | 마케팅 동의 변경 → `setting/consumer`, 예약·사찰·프로그램·결제 이벤트 → `notification/consumer` |
| 공통 이벤트 봉투, 중복 수신 방지, 실패(DLT) 처리 | `common/event` (두 기능 이상이 쓰므로) | #7 에서 만듦 |

- 실패 처리: 형식 오류(JSON 아님·필수 값 누락·모르는 schemaVersion)는 재시도 없이 DLT + WARN. 일시 오류(DB 등)는 1초부터 2배, 최대 60초 간격으로 10분 재시도 후 DLT + ERROR
- 같은 토픽의 모르는 eventType 은 무시하고 커밋한다

- 토픽 이름은 설정값(환경변수 기본값)으로 둔다. 코드에 박지 않는다
- 같은 이벤트를 두 번 받아도 한 번만 처리되게 한다 (컨벤션 09 멱등성, 중복 발송 방지)

### 앱 알림 템플릿 (IN_APP)

이벤트로 만드는 앱 알림의 typeCode 와 문구에 쓸 수 있는 변수. 템플릿 본문에 `{{변수}}` 로 쓴다.

| typeCode | 이벤트 | 변수 | 누르면 |
| --- | --- | --- | --- |
| `BOOKING_CANCELED_USER` / `_OPERATOR` / `_EXPIRED` | 16 예약 취소 (이용자·사찰·기한 만료) | `refundAmount`(예 65,000), `programTitle`, `startDate`(yyyy-MM-dd), `refundRate`(만료면 없음, 문구에는 쓰지 않는다) | 예약 |
| `BOOKING_CONFIRMED` | 17 예약 확정 | `programTitle`, `startDate`(yyyy-MM-dd) | 예약 |
| `BOOKING_COMPLETED` | 18 이용완료 | 없음 | 예약 |
| `TEMPLE_STATUS_CHANGED` | 19 사찰 운영 상태 변경 (운영자) | `status`(운영 중지 등), `reason`(없으면 "없음") | 사찰 |
| `PROGRAM_ADMIN_SUSPENDED` | 21 관리자 프로그램 중지 (운영자) | `reason` | 프로그램 |
| `VIRTUAL_ACCOUNT_ISSUED` | 8 가상계좌 발급 | `amount`, `dueDate`(한국 시간 yyyy-MM-dd HH:mm) | 예약 |
| `VIRTUAL_ACCOUNT_DEPOSIT_DUE_SOON` | 9 입금 기한 임박 | `amount`, `dueDate` | 예약 |
| `REFUND_ACCOUNT_REQUESTED` | 10 환불 계좌 입력 요청 | `amount` | 환불 |
| `REFUND_SUCCEEDED` | 11 환불 완료 | `amount` | 환불 |
| `REFUND_FAILED` | 12 환불 확인 중 | `amount` | 환불 |
| `POST_COMMENTED` | 28 내 글에 댓글 (이용자·운영자) | 없음 | 글 |
| `COMMENT_REPLIED` | 28 내 댓글에 답글 (이용자·운영자) | 없음 | 글 |

- 같은 이벤트를 두 번 받아도 알림은 하나다: `processedEvents` 기록 + 알림 uuid 를 (eventId, 받는 사람)으로 고정
- 28 댓글·답글(`CommentCreated`, 토픽 `nirvana.community.comment-created`, 그룹 `notification-community`)은 받는 사람을 커뮤니티가 정해 `recipients` 로 보낸다. 이용자는 수신 설정을 확인하고 운영자는 확인하지 않는다. 댓글 작성자 닉네임은 오지 않아 문구에 쓰지 않는다 [임의]
- 운영자 알림(19·21)은 운영자 조회 API 가 정해질 때까지 만들어지지 않는다 (Stub, WARN 로그)
- `programTitle`·`startDate` 는 예약 이벤트(16·17)의 선택 필드다 (`templeUuid` 도 함께 받지만 아직 쓰지 않는다). 값이 없으면 `programTitle` 은 "프로그램", `startDate` 는 "예약 내역에서 확인해 주세요" 로 대신 들어가 문구가 깨지지 않는다 [임의]

### DB 이름

- 테이블·컬럼 이름은 camelCase. `@Table`·`@Column` 이름은 DDL 과 글자 하나까지 같게 쓴다 (서버 MySQL 은 테이블 이름 대소문자를 구분)
- `ddl-auto: none` 이므로 앱이 테이블을 만들지 않는다. 테이블은 DDL 로 먼저 만든다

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
- 배포 후 헬스체크
  - 개발 서버: Gateway 경유 `http://localhost:8080/notification-service/actuator/health` 가 UP
  - 서비스 서버: Gateway 경유 `/notification-service/actuator/health` 가 UP (Gateway 주소는 팀 Notion)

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
