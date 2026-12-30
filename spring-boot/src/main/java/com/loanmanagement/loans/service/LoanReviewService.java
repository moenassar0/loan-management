package com.loanmanagement.loans.service;

import com.loanmanagement.cms.model.CmsRole;
import com.loanmanagement.cms.model.CmsUser;
import com.loanmanagement.cms.repository.CmsUserRepository;
import com.loanmanagement.loans.dto.response.LoanReviewResponse;
import com.loanmanagement.loans.enums.LoanStatus;
import com.loanmanagement.loans.enums.ReviewDecision;
import com.loanmanagement.loans.enums.WorkflowStatus;
import com.loanmanagement.loans.model.LoanApplication;
import com.loanmanagement.loans.model.LoanReview;
import com.loanmanagement.loans.model.LoanTaskPermissions;
import com.loanmanagement.loans.repository.LoanApplicationRepository;
import com.loanmanagement.loans.repository.LoanReviewRepository;
import com.loanmanagement.workflow.CamundaService;
import com.loanmanagement.workflow.dto.request.AssignUserTaskRequest;
import com.loanmanagement.workflow.dto.request.CompleteUserTask;
import io.camunda.client.api.search.enums.UserTaskState;
import io.camunda.client.api.search.response.UserTask;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;


@Service
@RequiredArgsConstructor
public class LoanReviewService {
    private final CamundaService camundaService;
    private final LoanApplicationRepository loanApplicationRepository;
    private final LoanReviewRepository loanReviewRepository;
    private final CmsUserRepository cmsUserRepository;
    private final LoanTaskPolicy loanTaskPolicy;

    @Transactional
    public void completeAction(CompleteUserTask completeUserTask, Long cmsUserId){
        Long userTaskKey = completeUserTask.getUserTaskKey();
        UserTask task = camundaService.getUserTaskDetails(userTaskKey);
        UserTaskState userTaskState = task.getState();

        // Validate task through existence inside loan_review table and task state
        if (loanReviewRepository.findByTaskKey(
                userTaskKey).isPresent()) {
            throw new RuntimeException("Task already reviewed");
        }

        if(userTaskState != UserTaskState.CREATED){
            throw new RuntimeException("Task is not new");
        }

        long processInstanceKey = task.getProcessInstanceKey();
        CmsUser cmsUser = cmsUserRepository.findWithRoleById(cmsUserId).orElseThrow(() -> new RuntimeException("User not found"));
        CmsRole userRole = cmsUser.getRole();

        LoanApplication loanApplication = loanApplicationRepository
                .findByProcessInstanceKey(processInstanceKey)
                .orElseThrow(() -> new RuntimeException("Loan not found"));

        // Validate loan and workflow status
        if(loanApplication.getStatus() != LoanStatus.PENDING){
            throw new RuntimeException("Current loan is not pending");
        }

        if(loanApplication.getWorkflowStatus() != WorkflowStatus.STARTED){
            throw new RuntimeException("Current loan's workflow is not pending");
        }

        LoanReview firstLoanReview = loanReviewRepository.findByLoanIdAndElementId(loanApplication.getId(), "Review1").orElse(null);

        LoanTaskPermissions loanTaskPermissions = loanTaskPolicy.getPermissions(cmsUserId, task, userRole, firstLoanReview);

        if(!loanTaskPermissions.isCanReview()){
            throw new RuntimeException("User can't complete current task");
        }

        // Create loan review instance and update loan status, loan workflow status, and call camunda complete api
        String elementId = task.getElementId();
        ReviewDecision decision = completeUserTask.getDecision();
        LoanReview loanReview = new LoanReview(
                loanApplication,
                cmsUser,
                userTaskKey,
                elementId,
                decision,
                completeUserTask.getComments()
        );

        if (decision == ReviewDecision.REJECTED) {
            loanApplication.setStatus(LoanStatus.REJECTED);
            loanApplication.setWorkflowStatus(WorkflowStatus.COMPLETED);
        }
        else if ("Review2".equals(elementId)) {
            loanApplication.setStatus(LoanStatus.APPROVED);
            loanApplication.setWorkflowStatus(WorkflowStatus.COMPLETED);
        }

        loanReviewRepository.saveAndFlush(loanReview);
        loanApplicationRepository.saveAndFlush(loanApplication);

        Map<String, Object> camundaVariables = buildReviewVariables(task, decision, cmsUserId);
        camundaService.completeUserTask(userTaskKey, camundaVariables);
    }

    @Transactional(readOnly = true)
    public List<LoanReviewResponse> getLoanReviews(long loanId) {
        return loanReviewRepository.findByLoanIdOrderByReviewedAtAscIdAsc(loanId).stream()
                .map(LoanReviewResponse::new)
                .toList();
    }

    public boolean assignUserTask(Long assigneeId, long userTaskKey){
        UserTask task = camundaService.getUserTaskDetails(userTaskKey);
        CmsRole userRole = cmsUserRepository.findWithRoleById(assigneeId).orElseThrow(() -> new RuntimeException("User not found")).getRole();

        if (task.getState() != UserTaskState.CREATED) {
            return false;
        }
        if (loanReviewRepository.findByTaskKey(userTaskKey).isPresent()) {
            return false;
        }

        LoanApplication loan = loanApplicationRepository
                .findByProcessInstanceKey(task.getProcessInstanceKey())
                .orElseThrow(() -> new RuntimeException("Loan not found"));

        if (loan.getStatus() != LoanStatus.PENDING
                || loan.getWorkflowStatus() != WorkflowStatus.STARTED) {
            return false;
        }

        LoanReview firstLoanReview = loanReviewRepository.findByLoanIdAndElementId(loan.getId(), "Review1").orElse(null);

        LoanTaskPermissions permissions = loanTaskPolicy.getPermissions(assigneeId, task, userRole, firstLoanReview);
        if (!permissions.isCanClaim()) {
            return false;
        }

        camundaService.assignUserTask(userTaskKey, assigneeId);
        return true;
    }

    private Map<String, Object> buildReviewVariables(UserTask task, ReviewDecision decision, Long userId) {
        boolean approved = decision == ReviewDecision.APPROVED;

        return switch (task.getElementId()) {
            case "Review1" -> Map.of(
                    "firstApproved", approved,
                    "firstReviewerId", userId
            );

            case "Review2" -> Map.of(
                    "secondApproved", approved,
                    "secondReviewerId", userId
            );

            default -> throw new IllegalStateException(
                    "Unsupported review stage."
            );
        };
    }
}
