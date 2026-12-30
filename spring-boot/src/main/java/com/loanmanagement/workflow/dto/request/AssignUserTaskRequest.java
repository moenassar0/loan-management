package com.loanmanagement.workflow.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AssignUserTaskRequest {
    @NotNull(message = "userTaskKey is required.")
    @Positive(message = "userTaskKey must be greater than zero.")
    private Long userTaskKey;
}
