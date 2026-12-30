package com.loanmanagement.loans.controller;

import com.loanmanagement.cms.model.CmsRole;
import com.loanmanagement.cms.model.CmsUser;
import com.loanmanagement.cms.repository.CmsUserRepository;
import com.loanmanagement.loans.dto.request.CreateLoanApplicationRequest;
import com.loanmanagement.loans.dto.response.LoanApplicationResponse;
import com.loanmanagement.loans.enums.ReviewDecision;
import com.loanmanagement.loans.model.LoanApplication;
import com.loanmanagement.loans.model.LoanReview;
import com.loanmanagement.loans.repository.LoanApplicationRepository;
import com.loanmanagement.loans.repository.LoanReviewRepository;
import com.loanmanagement.loans.service.LoanApplicationService;
import com.loanmanagement.loans.service.LoanReviewService;
import com.loanmanagement.workflow.CamundaService;
import com.loanmanagement.workflow.dto.response.UserTaskResponse;
import io.camunda.client.api.search.response.UserTask;
import lombok.RequiredArgsConstructor;
import org.springframework.data.web.PagedModel;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class LoanApplicationController {
    private final LoanApplicationService loanApplicationService;
    private final LoanApplicationRepository loanApplicationRepository;
    private final CmsUserRepository cmsUserRepository;
    private final CamundaService camundaService;
    private final LoanReviewService loanReviewService;
    private final LoanReviewRepository loanReviewRepository;

    @GetMapping("api/loans/{id}")
    public LoanApplicationResponse getLoanApplication(@PathVariable Long id) {
        return loanApplicationService.getLoanApplication(id);
    }

    @GetMapping("api/loans")
    public PagedModel<LoanApplicationResponse> getGetLoanApplications(Authentication authentication,
                                                              @RequestParam(value = "page", defaultValue = "0") int page,
                                                              @RequestParam(value = "size", defaultValue = "20") int size){
        return new PagedModel<>(
                loanApplicationService.getLoanApplications(page, size)
        );
    }

    @GetMapping("api/loans/user-tasks")
    public List<UserTaskResponse> getTasks(@RequestParam long processInstanceKey, Authentication authentication){
        Long userId =  Long.parseLong(authentication.getName());
        return loanApplicationService.getTasks(processInstanceKey, userId);
    }

    @PostMapping("api/loans")
    public boolean createLoanApplication(@RequestBody CreateLoanApplicationRequest createLoanApplicationRequest, Authentication authentication) throws Exception {
        Long cmsUserId = Long.parseLong(authentication.getName());
        return this.loanApplicationService.createLoanApplication(createLoanApplicationRequest, cmsUserId);
    }
}
