package com.loanmanagement.workflow.dto.request;

import com.loanmanagement.loans.enums.ReviewDecision;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CompleteUserTask {

    @NotNull
    @Positive
    private Long userTaskKey;

    @NotNull
    private ReviewDecision decision;

    @Size(max = 1000)
    private String comments;
}
