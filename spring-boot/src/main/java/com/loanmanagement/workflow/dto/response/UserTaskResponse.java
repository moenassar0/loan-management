package com.loanmanagement.workflow.dto.response;

import java.time.OffsetDateTime;

public record UserTaskResponse(String assignee, String name, Long userTaskKey, OffsetDateTime creationDate,
                               boolean canReview, boolean canClaim) {
}
