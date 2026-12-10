package com.nirvana.notification.notification.script;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

import com.nirvana.notification.template.service.TemplateRenderer;

// scripts/in-app-templates.sql 의 문구가 이벤트가 채워 주는 변수만 쓰는지 확인한다 (#33)
// 변수가 맞지 않으면 알림이 만들어지지 않아서, 서버에 넣기 전에 여기서 걸러낸다
class InAppTemplateScriptTest {

	private static final Path SCRIPT = Path.of("scripts", "in-app-templates.sql");
	private static final Pattern ROW = Pattern.compile("\\(UUID\\(\\), '([A-Z_]+)', 'IN_APP', '([^']*)', '([^']*)'");
	private static final Path BOOKING_V2_SCRIPT = Path.of("scripts", "in-app-templates-booking-v2.sql");
	private static final Pattern UPDATE_ROW =
		Pattern.compile("SET content = '([^']*)'\\s*WHERE typeCode = '([A-Z_]+)'");
	private static final Pattern VARIABLE = Pattern.compile("\\{\\{(\\w+)}}");

	// 이벤트가 채워 주는 변수 (README 앱 알림 템플릿 표). 값이 없을 수 있는 refundRate 는 쓰지 않는다
	private static final Map<String, Set<String>> PROVIDED = Map.ofEntries(
		Map.entry("BOOKING_CANCELED_USER", Set.of("refundAmount", "programTitle", "startDate")),
		Map.entry("BOOKING_CANCELED_OPERATOR", Set.of("refundAmount", "programTitle", "startDate")),
		Map.entry("BOOKING_CANCELED_EXPIRED", Set.of("refundAmount", "programTitle", "startDate")),
		Map.entry("BOOKING_CONFIRMED", Set.of("programTitle", "startDate")),
		Map.entry("BOOKING_COMPLETED", Set.of()),
		Map.entry("TEMPLE_STATUS_CHANGED", Set.of("status", "reason")),
		Map.entry("PROGRAM_ADMIN_SUSPENDED", Set.of("reason")),
		Map.entry("VIRTUAL_ACCOUNT_ISSUED", Set.of("amount", "dueDate")),
		Map.entry("VIRTUAL_ACCOUNT_DEPOSIT_DUE_SOON", Set.of("amount", "dueDate")),
		Map.entry("REFUND_ACCOUNT_REQUESTED", Set.of("amount")),
		Map.entry("REFUND_SUCCEEDED", Set.of("amount")),
		Map.entry("REFUND_FAILED", Set.of("amount")));

	@Test
	void 스크립트는_알림_종류_12개를_모두_담고_있다() throws IOException {
		assertThat(rows().keySet()).containsExactlyInAnyOrderElementsOf(PROVIDED.keySet());
	}

	@Test
	void 문구는_이벤트가_채워_주는_변수만_쓴다() throws IOException {
		rows().forEach((typeCode, texts) -> {
			Set<String> used = new HashSet<>();
			texts.forEach(text -> {
				Matcher matcher = VARIABLE.matcher(text);
				while (matcher.find()) {
					used.add(matcher.group(1));
				}
			});
			assertThat(PROVIDED.get(typeCode)).as(typeCode).containsAll(used);
		});
	}

	@Test
	void 문구에_변수를_넣어_제목과_본문을_만들_수_있다() throws IOException {
		rows().forEach((typeCode, texts) -> {
			Map<String, String> values = new HashMap<>();
			PROVIDED.get(typeCode).forEach(name -> values.put(name, "값"));
			texts.forEach(text -> assertThat(TemplateRenderer.render(text, values)).as(typeCode).isNotBlank());
		});
	}

	@Test
	void 예약_문구_수정_스크립트도_이벤트가_채워_주는_변수만_쓴다() throws IOException {
		Matcher matcher = UPDATE_ROW.matcher(Files.readString(BOOKING_V2_SCRIPT));
		int count = 0;
		while (matcher.find()) {
			count++;
			Matcher variable = VARIABLE.matcher(matcher.group(1));
			while (variable.find()) {
				assertThat(PROVIDED.get(matcher.group(2))).as(matcher.group(2)).contains(variable.group(1));
			}
		}
		assertThat(count).isEqualTo(4);
	}

	// typeCode → [제목, 본문]
	private Map<String, List<String>> rows() throws IOException {
		Map<String, List<String>> rows = new HashMap<>();
		Matcher matcher = ROW.matcher(Files.readString(SCRIPT));
		while (matcher.find()) {
			rows.put(matcher.group(1), List.of(matcher.group(2), matcher.group(3)));
		}
		return rows;
	}
}
