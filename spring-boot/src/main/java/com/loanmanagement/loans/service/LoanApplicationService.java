package com.loanmanagement.loans.service;

import com.loanmanagement.cms.model.CmsRole;
import com.loanmanagement.cms.model.CmsUser;
import com.loanmanagement.cms.repository.CmsUserRepository;
import com.loanmanagement.common.enums.ErrorCode;
import com.loanmanagement.common.exception.BusinessException;
import com.loanmanagement.loans.dto.request.CreateLoanApplicationRequest;
import com.loanmanagement.loans.dto.response.LoanApplicationResponse;
import com.loanmanagement.loans.enums.WorkflowStatus;
import com.loanmanagement.loans.model.LoanApplication;
import com.loanmanagement.loans.model.LoanReview;
import com.loanmanagement.loans.model.LoanTaskPermissions;
import com.loanmanagement.loans.repository.LoanApplicationRepository;
import com.loanmanagement.loans.repository.LoanReviewRepository;
import com.loanmanagement.workflow.CamundaService;
import com.loanmanagement.workflow.dto.response.UserTaskResponse;
import io.camunda.client.api.response.ProcessInstanceEvent;
import io.camunda.client.api.response.UserTaskProperties;
import io.camunda.client.api.search.response.UserTask;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class LoanApplicationService {
    private final LoanApplicationRepository loanApplicationRepository;
    private final CmsUserRepository cmsUserRepository;
    private final CamundaService camundaService;
    private final LoanReviewRepository loanReviewRepository;
    private final LoanTaskPolicy loanTaskPolicy;

    public Page<LoanApplicationResponse> getLoanApplications(int page, int size){
        Pageable pageable = PageRequest.of(page, size);
        Page<LoanApplication> loanApplications =
                loanApplicationRepository.findAllByOrderByCreatedAtDesc(pageable);

        return loanApplications.map(LoanApplicationResponse::new);
    }

    public LoanApplicationResponse getLoanApplication(Long id) {
        return loanApplicationRepository.findById(id)
                .map(LoanApplicationResponse::new)
                .orElseThrow(() -> new BusinessException(ErrorCode.LOAN_NOT_FOUND));
    }

    public void createLoanApplication(CreateLoanApplicationRequest loan, Long cmsUserId) {
        CmsUser user = cmsUserRepository.findById(cmsUserId)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_USER));

        LoanApplication loanApplication = new LoanApplication(user, loan.currency, loan.durationMonths, loan.amount, loan.customerName);
        loanApplicationRepository.saveAndFlush(loanApplication);

        Map<String, Object> variables = Map.of(
                "applicationId", loanApplication.getId()
        );
        ProcessInstanceEvent processInstanceEvent = camundaService.startInstance(variables);
        Long processInstanceKey = processInstanceEvent.getProcessInstanceKey();

        loanApplication.setProcessInstanceKey(processInstanceKey);
        loanApplication.setWorkflowStatus(WorkflowStatus.STARTED);

        loanApplicationRepository.save(loanApplication);
    }

    public List<UserTaskResponse> getTasks(long processInstanceKey, Long userId){
        List<UserTaskResponse> response = new ArrayList<>();
        LoanApplication loan = loanApplicationRepository.findByProcessInstanceKey(processInstanceKey).orElseThrow(() -> new BusinessException(ErrorCode.LOAN_NOT_FOUND));
        CmsRole userRole = cmsUserRepository.findWithRoleById(userId).orElseThrow(() -> new BusinessException(ErrorCode.INVALID_USER)).getRole();
        LoanReview firstLoanReview = loanReviewRepository.findByLoanIdAndElementId(loan.getId(), "Review1").orElse(null);
        List<UserTask> tasks = this.camundaService.getTasks(processInstanceKey);

        for(UserTask task : tasks){
            // If the frontend completes a task and calls the user tasks api with little or no delay Camunda might return stale data
            // Let's filter it out by checking our loan_review table
            if (loanReviewRepository.findByTaskKey(task.getUserTaskKey()).isPresent()) {
                continue;
            }

            // Can this CMS user claim this task ?
            // (1) Check for role
            // (2) Check if first stage exists and if so current user can't claim or review the current task
            // (3) Check if user is assigned to this task, if so and it isn't completed, can review is true
            LoanTaskPermissions permissions = loanTaskPolicy.getPermissions(userId, task, userRole, firstLoanReview);
            boolean canReview = permissions.isCanReview();
            boolean canClaim = permissions.isCanClaim();

            response.add(new UserTaskResponse(
                    task.getAssignee(),
                    task.getName(),
                    task.getUserTaskKey(),
                    task.getCreationDate(),
                    canReview,
                    canClaim
            ));
        }
        return response;
    }
}
