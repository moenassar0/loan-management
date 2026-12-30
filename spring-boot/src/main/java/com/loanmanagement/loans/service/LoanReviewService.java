package com.loanmanagement.loans.service;

import com.loanmanagement.cms.model.CmsRole;
import com.loanmanagement.cms.model.CmsUser;
import com.loanmanagement.cms.repository.CmsUserRepository;
import com.loanmanagement.common.enums.ErrorCode;
import com.loanmanagement.common.exception.BusinessException;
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
        // Validate task through existence inside loan_review table and task state
        Long userTaskKey = completeUserTask.getUserTaskKey();
        if (loanReviewRepository.findByTaskKey(userTaskKey).isPresent()) {
            throw new BusinessException(ErrorCode.TASK_ALREADY_REVIEWED);
        }

        UserTask task = camundaService.getUserTaskDetails(userTaskKey);
        UserTaskState userTaskState = task.getState();

        if(userTaskState != UserTaskState.CREATED){
            throw new BusinessException(ErrorCode.TASK_NOT_ACTIVE);
        }

        long processInstanceKey = task.getProcessInstanceKey();
        CmsUser cmsUser = cmsUserRepository.findWithRoleById(cmsUserId).orElseThrow(() -> new BusinessException(ErrorCode.INVALID_USER));
        CmsRole userRole = cmsUser.getRole();

        LoanApplication loanApplication = loanApplicationRepository
                .findByProcessInstanceKey(processInstanceKey)
                .orElseThrow(() -> new BusinessException(ErrorCode.LOAN_NOT_FOUND));

        // Validate loan and workflow status
        if(loanApplication.getStatus() != LoanStatus.PENDING) {
            throw new BusinessException(ErrorCode.LOAN_NOT_PENDING);
        }

        if(loanApplication.getWorkflowStatus() != WorkflowStatus.STARTED){
            throw new BusinessException(ErrorCode.WORKFLOW_NOT_ACTIVE);
        }

        LoanReview firstLoanReview = loanReviewRepository.findByLoanIdAndElementId(loanApplication.getId(), "Review1").orElse(null);

        LoanTaskPermissions loanTaskPermissions = loanTaskPolicy.getPermissions(cmsUserId, task, userRole, firstLoanReview);

        if(!loanTaskPermissions.isCanReview()){
            throw new BusinessException(ErrorCode.REVIEW_NOT_ALLOWED);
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

    public void assignUserTask(Long assigneeId, long userTaskKey){
        if (loanReviewRepository.findByTaskKey(userTaskKey).isPresent()) {
            throw new BusinessException(ErrorCode.TASK_ALREADY_REVIEWED);
        }

        UserTask task = camundaService.getUserTaskDetails(userTaskKey);
        CmsRole userRole = cmsUserRepository.findWithRoleById(assigneeId).orElseThrow(() -> new BusinessException(ErrorCode.INVALID_USER)).getRole();

        if (task.getState() != UserTaskState.CREATED) {
            throw new BusinessException(ErrorCode.TASK_NOT_ACTIVE);
        }

        if (task.getAssignee() != null && !task.getAssignee().isBlank()) {
            throw new BusinessException(ErrorCode.TASK_ALREADY_ASSIGNED);
        }

        LoanApplication loan = loanApplicationRepository
                .findByProcessInstanceKey(task.getProcessInstanceKey())
                .orElseThrow(() -> new BusinessException(ErrorCode.LOAN_NOT_FOUND));

        if (loan.getStatus() != LoanStatus.PENDING){
            throw new BusinessException(ErrorCode.LOAN_NOT_PENDING);
        }

        if(loan.getWorkflowStatus() != WorkflowStatus.STARTED){
            throw new BusinessException(ErrorCode.WORKFLOW_NOT_ACTIVE);
        }

        LoanReview firstLoanReview = loanReviewRepository.findByLoanIdAndElementId(loan.getId(), "Review1").orElse(null);

        LoanTaskPermissions permissions = loanTaskPolicy.getPermissions(assigneeId, task, userRole, firstLoanReview);
        if (!permissions.isCanClaim()) {
            throw new BusinessException(ErrorCode.CLAIM_NOT_ALLOWED);
        }

        camundaService.assignUserTask(userTaskKey, assigneeId);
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
