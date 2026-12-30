package com.loanmanagement.loans;

import com.loanmanagement.cms.model.CmsRole;
import com.loanmanagement.cms.model.CmsUser;
import com.loanmanagement.cms.repository.CmsUserRepository;
import com.loanmanagement.common.exception.GlobalExceptionHandler;
import com.loanmanagement.loans.controller.LoanReviewController;
import com.loanmanagement.loans.enums.LoanStatus;
import com.loanmanagement.loans.enums.ReviewDecision;
import com.loanmanagement.loans.enums.WorkflowStatus;
import com.loanmanagement.loans.model.LoanApplication;
import com.loanmanagement.loans.model.LoanReview;
import com.loanmanagement.loans.repository.LoanApplicationRepository;
import com.loanmanagement.loans.repository.LoanReviewRepository;
import com.loanmanagement.loans.service.LoanReviewService;
import com.loanmanagement.loans.service.LoanTaskPolicy;
import com.loanmanagement.workflow.CamundaExceptionHandler;
import com.loanmanagement.workflow.CamundaService;
import io.camunda.client.api.search.enums.UserTaskState;
import io.camunda.client.api.search.response.UserTask;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class LoanAssignmentTest {
    private final CamundaService camunda = mock(CamundaService.class);
    private final LoanApplicationRepository loans = mock(LoanApplicationRepository.class);
    private final LoanReviewRepository reviews = mock(LoanReviewRepository.class);
    private final CmsUserRepository users = mock(CmsUserRepository.class);
    private final LoanTaskPolicy policy = new LoanTaskPolicy();
    private final LoanReviewService service = new LoanReviewService(camunda, loans, reviews, users, policy);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new LoanReviewController(service, camunda, policy))
            .setControllerAdvice(new CamundaExceptionHandler(), new GlobalExceptionHandler())
            .build();

    private final UserTask task = mock(UserTask.class);
    private final LoanApplication loan = new LoanApplication();

    private void givenTask(String stage, String roleCode) {
        CmsRole role = mock(CmsRole.class);
        when(role.getCode()).thenReturn(roleCode);
        CmsUser user = mock(CmsUser.class);
        when(user.getRole()).thenReturn(role);
        when(users.findWithRoleById(5L)).thenReturn(Optional.of(user));

        when(camunda.getUserTaskDetails(77L)).thenReturn(task);
        when(task.getState()).thenReturn(UserTaskState.CREATED);
        when(task.getElementId()).thenReturn(stage);
        when(task.getProcessInstanceKey()).thenReturn(1234L);
        loan.setId(42L);
        loan.setWorkflowStatus(WorkflowStatus.STARTED);
        when(loans.findByProcessInstanceKey(1234L)).thenReturn(Optional.of(loan));
    }

    private void givenFirstReview(long reviewerId, ReviewDecision decision) {
        CmsUser reviewer = mock(CmsUser.class);
        when(reviewer.getId()).thenReturn(reviewerId);
        LoanReview first = new LoanReview(loan, reviewer, 76L, "Review1", decision, null);
        when(reviews.findByLoanIdAndElementId(42L, "Review1")).thenReturn(Optional.of(first));
    }

    private ResultActions assign(String body) throws Exception {
        return mvc.perform(post("/api/loans/assign")
                .principal(new UsernamePasswordAuthenticationToken("5", null))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private void expectDenied() throws Exception {
        assign("{\"userTaskKey\":77}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FAILED"));
        verify(camunda, never()).assignUserTask(anyLong(), anyLong());
    }

    @ParameterizedTest
    @ValueSource(strings = {"Review1", "Review2"})
    void assignsTheTaskToTheAuthenticatedAdmin(String stage) throws Exception {
        givenTask(stage, "ADMIN");
        if ("Review2".equals(stage)) {
            givenFirstReview(6L, ReviewDecision.APPROVED);
        }
        assign("{\"userTaskKey\":77}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"));
        verify(camunda).assignUserTask(77L, 5L);
    }

    @Test
    void deniesClaimWithoutAdminRole() throws Exception {
        givenTask("Review1", "REVIEWER");
        expectDenied();
    }

    @ParameterizedTest
    @ValueSource(strings = {"5", "9"})
    void deniesClaimWhenAlreadyAssigned(String assignee) throws Exception {
        givenTask("Review1", "ADMIN");
        when(task.getAssignee()).thenReturn(assignee);
        expectDenied();
    }

    @Test
    void deniesSecondReviewToFirstReviewer() throws Exception {
        givenTask("Review2", "ADMIN");
        givenFirstReview(5L, ReviewDecision.APPROVED);
        expectDenied();
    }

    @Test
    void deniesSecondReviewAfterRejection() throws Exception {
        givenTask("Review2", "ADMIN");
        givenFirstReview(6L, ReviewDecision.REJECTED);
        expectDenied();
    }

    @ParameterizedTest
    @ValueSource(strings = {"Review2", "Unknown"})
    void deniesSecondOrUnknownStageWithoutFirstReview(String stage) throws Exception {
        givenTask(stage, "ADMIN");
        expectDenied();
    }

    @Test
    void deniesCompletedTask() throws Exception {
        givenTask("Review1", "ADMIN");
        when(task.getState()).thenReturn(UserTaskState.COMPLETED);
        expectDenied();
    }

    @Test
    void deniesLocallyReviewedTaskEvenIfCamundaStillShowsItAsCreated() throws Exception {
        givenTask("Review1", "ADMIN");
        when(reviews.findByTaskKey(77L)).thenReturn(Optional.of(mock(LoanReview.class)));
        expectDenied();
    }

    @Test
    void deniesNonPendingLoan() throws Exception {
        givenTask("Review1", "ADMIN");
        loan.setStatus(LoanStatus.REJECTED);
        expectDenied();
    }

    @Test
    void deniesCompletedWorkflow() throws Exception {
        givenTask("Review1", "ADMIN");
        loan.setWorkflowStatus(WorkflowStatus.COMPLETED);
        expectDenied();
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"processInstanceKey\":77}", "{}", "{\"userTaskKey\":null}"})
    void rejectsMissingTaskKey(String body) throws Exception {
        assign(body).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").value("userTaskKey is required."));
        verifyNoInteractions(camunda, users, loans, reviews);
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"userTaskKey\":0}", "{\"userTaskKey\":-1}"})
    void rejectsNonPositiveTaskKey(String body) throws Exception {
        assign(body).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").value("userTaskKey must be greater than zero."));
        verifyNoInteractions(camunda, users, loans, reviews);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{", "{\"userTaskKey\":\"abc\"}"})
    void rejectsUnreadableBodies(String body) throws Exception {
        assign(body).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST_BODY"))
                .andExpect(jsonPath("$.message").isNotEmpty());
        verifyNoInteractions(camunda, users, loans, reviews);
    }
}
