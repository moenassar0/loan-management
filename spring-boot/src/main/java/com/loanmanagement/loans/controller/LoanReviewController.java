package com.loanmanagement.loans.controller;

import com.loanmanagement.cms.model.CmsRole;
import com.loanmanagement.common.dto.BaseResponse;
import com.loanmanagement.loans.dto.response.LoanReviewResponse;
import com.loanmanagement.loans.model.LoanTaskPermissions;
import com.loanmanagement.loans.service.LoanReviewService;
import com.loanmanagement.loans.service.LoanTaskPolicy;
import com.loanmanagement.workflow.CamundaService;
import com.loanmanagement.workflow.dto.request.AssignUserTaskRequest;
import com.loanmanagement.workflow.dto.request.CompleteUserTask;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class LoanReviewController {
    private final LoanReviewService loanReviewService;
    private final CamundaService camundaService;
    private final LoanTaskPolicy loanTaskPolicy;

    @PostMapping("api/camunda/complete")
    public BaseResponse completeAction(Authentication authentication, @Valid @RequestBody CompleteUserTask completeUserTask){

        long cmsUserId = Long.parseLong(authentication.getName());
        this.loanReviewService.completeAction(completeUserTask, cmsUserId);

        return new BaseResponse("", BaseResponse.ResponseStatus.SUCCESS);
    }

    @RequestMapping(value = "api/loans/tasks", method = {RequestMethod.GET, RequestMethod.POST})
    public List<LoanReviewResponse> getLoanReviews(@RequestParam @Positive long loanId) {
        return loanReviewService.getLoanReviews(loanId);
    }

    @PostMapping("api/loans/assign")
    public BaseResponse assignUserTask(Authentication authentication, @Valid @RequestBody AssignUserTaskRequest assignUserTaskRequest) {
        Long assigneeId = Long.parseLong(authentication.getName());
        loanReviewService.assignUserTask(assigneeId, assignUserTaskRequest.getUserTaskKey());
        return new BaseResponse("Task assigned successfully", BaseResponse.ResponseStatus.SUCCESS);
    }
}
