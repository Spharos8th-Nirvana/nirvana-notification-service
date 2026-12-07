package com.nirvana.notification.template.dto.request;

import jakarta.validation.constraints.NotNull;

public record ChangeTemplateActiveRequest(
	@NotNull Boolean active
) {
}
