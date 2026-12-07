package com.nirvana.notification.common.privacy;

// 이메일은 마스킹한 뒤에만 저장·로그에 남긴다 (컨벤션 09 Notification 주의점)
// 예: abcdef@gmail.com → ab***@gmail.com, ab@x.com → a***@x.com
public final class EmailMasker {

	private static final String MASK = "***";
	private static final int VISIBLE_LENGTH = 2;
	// DDL notificationDeliveries.maskedAddress VARCHAR(100)
	private static final int MAX_LENGTH = 100;

	private EmailMasker() {
	}

	public static String mask(String email) {
		int at = email == null ? -1 : email.indexOf('@');
		if (at <= 0) {
			return MASK;
		}
		// 아이디가 짧으면 2글자만 남겨도 거의 다 보이므로 1글자만 남긴다
		int visible = at > VISIBLE_LENGTH ? VISIBLE_LENGTH : 1;
		String masked = email.substring(0, visible) + MASK + email.substring(at);
		return masked.length() > MAX_LENGTH ? masked.substring(0, MAX_LENGTH) : masked;
	}
}
