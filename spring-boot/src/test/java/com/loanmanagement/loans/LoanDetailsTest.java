package com.loanmanagement.loans;

import com.loanmanagement.cms.model.CmsUser;
import com.loanmanagement.cms.repository.CmsUserRepository;
import com.loanmanagement.common.exception.GlobalExceptionHandler;
import com.loanmanagement.loans.controller.LoanApplicationController;
import com.loanmanagement.loans.controller.LoanReviewController;
import com.loanmanagement.loans.enums.ReviewDecision;
import com.loanmanagement.loans.model.LoanApplication;
import com.loanmanagement.loans.model.LoanReview;
import com.loanmanagement.loans.repository.LoanApplicationRepository;
import com.loanmanagement.loans.repository.LoanReviewRepository;
import com.loanmanagement.loans.service.LoanApplicationService;
import com.loanmanagement.loans.service.LoanReviewService;
import com.loanmanagement.loans.service.LoanTaskPolicy;
import com.loanmanagement.workflow.CamundaService;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class LoanDetailsTest {
    private final LoanApplicationRepository loans = mock(LoanApplicationRepository.class);
    private final CmsUserRepository users = mock(CmsUserRepository.class);
    private final CamundaService camunda = mock(CamundaService.class);
    private final LoanReviewRepository reviews = mock(LoanReviewRepository.class);
    private final LoanTaskPolicy policy = new LoanTaskPolicy();
    private final LoanApplicationService service = new LoanApplicationService(loans, users, camunda, reviews, policy);
    private final LoanReviewService reviewService = new LoanReviewService(camunda, loans, reviews, users, policy);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(
                    new LoanApplicationController(service, loans, users, camunda, reviewService, reviews),
                    new LoanReviewController(reviewService, camunda, policy))
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

    @Test
    void returnsReviewsForTheRequestedLoanWithoutSerializingEntities() throws Exception {
        CmsUser reviewer = mock(CmsUser.class);
        when(reviewer.getId()).thenReturn(5L);
        LoanApplication loan = mock(LoanApplication.class);
        when(loan.getId()).thenReturn(42L);
        LoanReview review = mock(LoanReview.class);
        when(review.getId()).thenReturn(12L);
        when(review.getLoan()).thenReturn(loan);
        when(review.getReviewer()).thenReturn(reviewer);
        when(review.getDecision()).thenReturn(ReviewDecision.APPROVED);
        when(review.getElementId()).thenReturn("Review1");
        when(review.getComments()).thenReturn("Verified");
        when(review.getReviewedAt()).thenReturn(Instant.parse("2026-12-29T01:10:52Z"));
        when(reviews.findByLoanIdOrderByReviewedAtAscIdAsc(42L)).thenReturn(List.of(review));

        mvc.perform(get("/api/loans/tasks").param("loanId", "42"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(12))
                .andExpect(jsonPath("$[0].loan_id").value(42))
                .andExpect(jsonPath("$[0].reviewer_id").value(5))
                .andExpect(jsonPath("$[0].elementId").value("Review1"))
                .andExpect(jsonPath("$[0].decision").value("APPROVED"))
                .andExpect(jsonPath("$[0].comments").value("Verified"))
                .andExpect(jsonPath("$[0].reviewedAt").value("2026-12-29T01:10:52Z"))
                .andExpect(jsonPath("$[0].reviewer").doesNotExist())
                .andExpect(jsonPath("$[0].loan").doesNotExist());
    }

    @Test
    void returnsSharedErrorForMalformedLoanRequests() throws Exception {
        mvc.perform(post("/api/loans").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST_BODY"));
    }

    @Test
    void returnsLoanDetailsWithSubmissionDateAndWorkflowKey() throws Exception {
        CmsUser submitter = mock(CmsUser.class);
        when(submitter.getId()).thenReturn(5L);
        LoanApplication loan = new LoanApplication(submitter, "USD", 12, BigDecimal.TEN, "Applicant");
        loan.setId(42L);
        loan.setCreatedAt(Instant.parse("2026-12-15T10:00:00Z"));
        loan.setProcessInstanceKey(1234L);
        when(loans.findById(42L)).thenReturn(Optional.of(loan));

        mvc.perform(get("/api/loans/42"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(42))
                .andExpect(jsonPath("$.customerName").value("Applicant"))
                .andExpect(jsonPath("$.submittedBy").value(5))
                .andExpect(jsonPath("$.createdAt").value("2026-12-15T10:00:00Z"))
                .andExpect(jsonPath("$.processInstanceKey").value(1234));
    }

    @Test
    void returnsNotFoundForMissingLoan() throws Exception {
        when(loans.findById(99L)).thenReturn(Optional.empty());
        mvc.perform(get("/api/loans/99")).andExpect(status().isNotFound());
    }
}
