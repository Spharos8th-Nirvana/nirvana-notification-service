-- 앱 알림(IN_APP) 템플릿 12개 등록 (#33)
-- 이미 등록된 (typeCode, channel)은 건너뛰므로 관리자가 고친 문구는 덮어쓰지 않는다. 다시 실행해도 안전하다
-- 문구는 확정 전 임시 문구다 [임의]. 등록 뒤 관리자 템플릿 API 로 바꿀 수 있다
-- createdBy 는 사람이 아닌 스크립트 등록을 뜻하는 고정 값이다 [임의]
-- 변수는 README "앱 알림 템플릿" 표와 같다. 이벤트가 채워 주지 않는 변수를 쓰면 알림이 만들어지지 않는다
USE nirvana_notification;

INSERT IGNORE INTO notificationTemplates (uuid, typeCode, channel, title, content, active, createdBy)
VALUES
	(UUID(), 'BOOKING_CANCELED_USER', 'IN_APP', '예약 취소', '{{programTitle}} 예약이 취소되었습니다. 이용 시작일: {{startDate}}. 환불 금액은 {{refundAmount}}원입니다.', TRUE, '00000000-0000-0000-0000-000000000000'),
	(UUID(), 'BOOKING_CANCELED_OPERATOR', 'IN_APP', '예약 취소 안내', '사찰 사정으로 {{programTitle}} 예약이 취소되었습니다. 이용 시작일: {{startDate}}. 환불 금액은 {{refundAmount}}원입니다.', TRUE, '00000000-0000-0000-0000-000000000000'),
	(UUID(), 'BOOKING_CANCELED_EXPIRED', 'IN_APP', '예약 기한 만료', '결제 기한이 지나 {{programTitle}} 예약이 취소되었습니다. 이용 시작일: {{startDate}}', TRUE, '00000000-0000-0000-0000-000000000000'),
	(UUID(), 'BOOKING_CONFIRMED', 'IN_APP', '예약 확정', '{{programTitle}} 예약이 확정되었습니다. 이용 시작일: {{startDate}}', TRUE, '00000000-0000-0000-0000-000000000000'),
	(UUID(), 'BOOKING_COMPLETED', 'IN_APP', '이용 완료', '이용이 완료되었습니다. 감사합니다.', TRUE, '00000000-0000-0000-0000-000000000000'),
	(UUID(), 'TEMPLE_STATUS_CHANGED', 'IN_APP', '사찰 운영 상태 변경', '사찰 운영 상태가 {{status}}(으)로 변경되었습니다. 사유: {{reason}}', TRUE, '00000000-0000-0000-0000-000000000000'),
	(UUID(), 'PROGRAM_ADMIN_SUSPENDED', 'IN_APP', '프로그램 중지', '관리자에 의해 프로그램이 중지되었습니다. 사유: {{reason}}', TRUE, '00000000-0000-0000-0000-000000000000'),
	(UUID(), 'VIRTUAL_ACCOUNT_ISSUED', 'IN_APP', '가상계좌 발급', '가상계좌가 발급되었습니다. {{dueDate}}까지 {{amount}}원을 입금해 주세요.', TRUE, '00000000-0000-0000-0000-000000000000'),
	(UUID(), 'VIRTUAL_ACCOUNT_DEPOSIT_DUE_SOON', 'IN_APP', '입금 기한 임박', '입금 기한이 곧 끝납니다. {{dueDate}}까지 {{amount}}원을 입금해 주세요.', TRUE, '00000000-0000-0000-0000-000000000000'),
	(UUID(), 'REFUND_ACCOUNT_REQUESTED', 'IN_APP', '환불 계좌 입력 요청', '{{amount}}원을 환불하려면 환불 계좌를 입력해 주세요.', TRUE, '00000000-0000-0000-0000-000000000000'),
	(UUID(), 'REFUND_SUCCEEDED', 'IN_APP', '환불 완료', '{{amount}}원 환불이 완료되었습니다.', TRUE, '00000000-0000-0000-0000-000000000000'),
	(UUID(), 'REFUND_FAILED', 'IN_APP', '환불 확인 중', '{{amount}}원 환불을 확인하고 있습니다. 잠시만 기다려 주세요.', TRUE, '00000000-0000-0000-0000-000000000000');
