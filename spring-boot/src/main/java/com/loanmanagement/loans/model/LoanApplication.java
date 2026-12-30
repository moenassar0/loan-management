package com.loanmanagement.loans.model;

import com.loanmanagement.cms.model.CmsUser;
import com.loanmanagement.loans.enums.LoanStatus;
import com.loanmanagement.loans.enums.WorkflowStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "loan_applications")
@Getter
@Setter
public class LoanApplication {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "customer_name", nullable = false, length = 120)
    private String customerName;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(name = "duration_months", nullable = false)
    private Integer durationMonths;

    @Column(nullable = false, length = 3)
    private String currency;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "submitted_by", nullable = false)
    private CmsUser submittedBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private LoanStatus status = LoanStatus.PENDING;

    @Enumerated(EnumType.STRING)
    @Column(name = "workflow_status", nullable = false)
    private WorkflowStatus workflowStatus = WorkflowStatus.NOT_STARTED;

    @Column(name = "process_instance_key", unique = true)
    private Long processInstanceKey;

    @Column(name = "workflow_retry_count", nullable = false)
    private int workflowRetryCount;

    @Column(name = "last_workflow_attempt")
    private Instant lastWorkflowAttempt;

    @Column(name = "workflow_error", columnDefinition = "TEXT")
    private String workflowError;

    @Generated(event = EventType.INSERT)
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    @Generated(event = {EventType.INSERT, EventType.UPDATE})
    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private Instant updatedAt;

    public LoanApplication() {
    }

    public LoanApplication(CmsUser submittedBy, String currency, Integer durationMonths, BigDecimal amount, String customerName) {
        this.submittedBy = submittedBy;
        this.currency = currency;
        this.durationMonths = durationMonths;
        this.amount = amount;
        this.customerName = customerName;
    }
}
