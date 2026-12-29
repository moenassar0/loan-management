import { Component, computed, input } from '@angular/core';
import { DataTable, DataTableRowInfo } from '../../../data-table/data-table';
import { formatDate, statusLabel } from '../../helpers';
import { LoanReview } from '../../loan.service';

@Component({
  selector: 'app-reviewer-inbox',
  imports: [DataTable],
  templateUrl: './reviewer-inbox.component.html',
})
export class ReviewerInboxComponent {
  readonly reviews = input.required<LoanReview[]>();

  readonly columns: DataTableRowInfo<LoanReview>[] = [
    { key: 'elementId', label: 'Review stage' },
    { key: 'reviewer_id', label: 'Reviewer ID' },
    { key: 'decision', label: 'Decision' },
    { key: 'comments', label: 'Comments' },
    { key: 'reviewedAt', label: 'Reviewed on' },
  ];

  readonly rows = computed(() =>
    this.reviews().map((review) => ({
      ...review,
      decision: statusLabel(review.decision),
      comments: review.comments || '-',
      reviewedAt: formatDate(review.reviewedAt),
    })),
  );
}
