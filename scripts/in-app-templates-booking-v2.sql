-- 예약 알림 4개 문구에 프로그램명·시작일 넣기 (#37). 이미 12개를 등록한 서버에서 한 번만 실행한다
-- 문구가 처음 등록한 그대로일 때만 바꾸므로, 관리자가 이미 고친 템플릿은 건드리지 않는다
-- 값이 이벤트에 없으면 프로그램명은 "프로그램", 시작일은 "예약 내역에서 확인해 주세요" 로 들어간다
-- 문구는 임시 문구다 [임의]
USE nirvana_notification;

UPDATE notificationTemplates SET content = '{{programTitle}} 예약이 취소되었습니다. 이용 시작일: {{startDate}}. 환불 금액은 {{refundAmount}}원입니다.'
WHERE typeCode = 'BOOKING_CANCELED_USER' AND channel = 'IN_APP' AND content = '예약이 취소되었습니다. 환불 금액은 {{refundAmount}}원입니다.';

UPDATE notificationTemplates SET content = '사찰 사정으로 {{programTitle}} 예약이 취소되었습니다. 이용 시작일: {{startDate}}. 환불 금액은 {{refundAmount}}원입니다.'
WHERE typeCode = 'BOOKING_CANCELED_OPERATOR' AND channel = 'IN_APP' AND content = '사찰 사정으로 예약이 취소되었습니다. 환불 금액은 {{refundAmount}}원입니다.';

UPDATE notificationTemplates SET content = '결제 기한이 지나 {{programTitle}} 예약이 취소되었습니다. 이용 시작일: {{startDate}}'
WHERE typeCode = 'BOOKING_CANCELED_EXPIRED' AND channel = 'IN_APP' AND content = '결제 기한이 지나 예약이 취소되었습니다.';

UPDATE notificationTemplates SET content = '{{programTitle}} 예약이 확정되었습니다. 이용 시작일: {{startDate}}'
WHERE typeCode = 'BOOKING_CONFIRMED' AND channel = 'IN_APP' AND content = '예약이 확정되었습니다.';
