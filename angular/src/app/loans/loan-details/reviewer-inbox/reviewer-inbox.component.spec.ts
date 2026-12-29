import { TestBed } from '@angular/core/testing';
import { formatDate } from '../../columns';
import { LoanReview } from '../../loan.service';
import { ReviewerInboxComponent } from './reviewer-inbox.component';

describe('ReviewerInboxComponent', () => {
  it('shows read-only review history and updates when the reviews change', () => {
    const fixture = TestBed.createComponent(ReviewerInboxComponent);
    const page: HTMLElement = fixture.nativeElement;
    const review: LoanReview = {
      id: 12,
      loan_id: 42,
      reviewer_id: 5,
      elementId: 'Review1',
      decision: 'APPROVED',
      comments: null,
      reviewedAt: '2026-12-29T01:10:52.389Z',
    };
    fixture.componentRef.setInput('reviews', [review]);
    fixture.detectChanges();

    expect(
      Array.from(page.querySelectorAll('tbody td'), (cell) => cell.textContent?.trim()),
    ).toEqual(['Review1', '5', 'Approved', '-', formatDate(review.reviewedAt)]);
    expect(page.querySelector('button')).toBeNull();
    fixture.componentRef.setInput('reviews', []);
    fixture.detectChanges();
    expect(page.textContent).toContain('No data found');
  });
});
