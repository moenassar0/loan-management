package com.loanmanagement.loans.dto.response;

import com.loanmanagement.loans.enums.LoanStatus;
import com.loanmanagement.loans.enums.WorkflowStatus;
import com.loanmanagement.loans.model.LoanApplication;

import java.math.BigDecimal;
import java.time.Instant;

public class LoanApplicationResponse {
    public Long id;
    public String customerName;
    public BigDecimal amount;
    public Integer durationMonths;
    public String currency;
    public Long submittedBy;
    public Instant createdAt;
    public LoanStatus status = LoanStatus.PENDING;
    public WorkflowStatus workflowStatus = WorkflowStatus.NOT_STARTED;
    public Long processInstanceKey;

    public LoanApplicationResponse(LoanApplication loan) {
        this.id = loan.getId();
        this.customerName = loan.getCustomerName();
        this.amount = loan.getAmount();
        this.durationMonths = loan.getDurationMonths();
        this.currency = loan.getCurrency();
        this.submittedBy = loan.getSubmittedBy().getId();
        this.createdAt = loan.getCreatedAt();
        this.status = loan.getStatus();
        this.workflowStatus = loan.getWorkflowStatus();
        this.processInstanceKey = loan.getProcessInstanceKey();
    }
}
