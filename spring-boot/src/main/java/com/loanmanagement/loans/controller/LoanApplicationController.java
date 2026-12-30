package com.loanmanagement.loans.controller;


import com.loanmanagement.cms.repository.CmsUserRepository;
import com.loanmanagement.common.dto.BaseResponse;
import com.loanmanagement.loans.dto.request.CreateLoanApplicationRequest;
import com.loanmanagement.loans.dto.response.LoanApplicationResponse;
import com.loanmanagement.loans.repository.LoanApplicationRepository;
import com.loanmanagement.loans.repository.LoanReviewRepository;
import com.loanmanagement.loans.service.LoanApplicationService;
import com.loanmanagement.loans.service.LoanReviewService;
import com.loanmanagement.workflow.CamundaService;
import com.loanmanagement.workflow.dto.response.UserTaskResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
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
    public LoanApplicationResponse getLoanApplication(@PathVariable @Positive Long id) {
        return loanApplicationService.getLoanApplication(id);
    }

    @GetMapping("api/loans")
    public PagedModel<LoanApplicationResponse> getGetLoanApplications(Authentication authentication,
                                                              @RequestParam(value = "page", defaultValue = "0") @PositiveOrZero int page,
                                                              @RequestParam(value = "size", defaultValue = "20") @Positive @Max(100) int size){
        return new PagedModel<>(
                loanApplicationService.getLoanApplications(page, size)
        );
    }

    @GetMapping("api/loans/user-tasks")
    public List<UserTaskResponse> getTasks(@RequestParam @Positive long processInstanceKey, Authentication authentication){
        Long userId =  Long.parseLong(authentication.getName());
        return loanApplicationService.getTasks(processInstanceKey, userId);
    }

    @PostMapping("api/loans")
    public BaseResponse createLoanApplication(@Valid @RequestBody CreateLoanApplicationRequest createLoanApplicationRequest, Authentication authentication) {
        Long cmsUserId = Long.parseLong(authentication.getName());
        this.loanApplicationService.createLoanApplication(createLoanApplicationRequest, cmsUserId);
        return new BaseResponse("Loan created successfully", BaseResponse.ResponseStatus.SUCCESS);
    }
}
