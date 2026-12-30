package com.loanmanagement.loans.model;

import com.loanmanagement.cms.model.CmsUser;
import com.loanmanagement.loans.enums.ReviewDecision;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;
import java.time.Instant;

@Getter
@Entity
@Table(name = "loan_reviews")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LoanReview {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "comments", columnDefinition = "TEXT")
    String comments;

    @Enumerated(EnumType.STRING)
    @Column(name = "decision", nullable = false, length = 16)
    private ReviewDecision decision;

    @Column(name = "element_id", nullable = false)
    String elementId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "loan_id", nullable = false)
    private LoanApplication loan;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reviewer_id", nullable = false)
    private CmsUser reviewer;

    @Column(name = "task_key", nullable = false, unique = true)
    Long taskKey;

    @Generated(event = EventType.INSERT)
    @Column(name = "reviewed_at", nullable = false, insertable = false, updatable = false)
    private Instant reviewedAt;

    public LoanReview(LoanApplication loan, CmsUser reviewer, Long taskKey, String elementId, ReviewDecision decision, String comments) {
        this.loan = loan;
        this.reviewer = reviewer;
        this.taskKey = taskKey;
        this.elementId = elementId;
        this.decision = decision;
        this.comments = comments;
    }

}
