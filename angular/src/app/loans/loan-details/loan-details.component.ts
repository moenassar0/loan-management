import { ChangeDetectorRef, Component, inject, OnDestroy, OnInit } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { finalize, Subscription } from 'rxjs';
import { amount, formatDate, statusLabel } from '../helpers';
import { ActiveTask, Loan, LoanReview, LoanService } from '../loan.service';
import { TasksComponent } from '../tasks/tasks.component';
import { ReviewerInboxComponent } from './reviewer-inbox/reviewer-inbox.component';

@Component({
  imports: [TasksComponent, ReviewerInboxComponent, RouterLink],
  templateUrl: './loan-details.component.html',
  styleUrl: './loan-details.component.css',
})
export class LoanDetailsComponent implements OnInit, OnDestroy {
  private readonly loanService = inject(LoanService);
  private readonly route = inject(ActivatedRoute);
  private readonly changeDetector = inject(ChangeDetectorRef);

  private routeSubscription?: Subscription;
  private loanRequest?: Subscription;
  private tasksRequest?: Subscription;
  private reviewsRequest?: Subscription;

  loan?: Loan;
  activeTasks: ActiveTask[] = [];
  loanReviews: LoanReview[] = [];
  isLoanLoading = false;
  isTasksLoading = false;
  isReviewsLoading = false;
  loanLoadFailed = false;
  tasksLoadFailed = false;
  reviewsLoadFailed = false;

  readonly amount = amount;
  readonly formatDate = formatDate;
  readonly statusLabel = statusLabel;

  ngOnInit() {
    this.routeSubscription = this.route.paramMap.subscribe(() => this.loadLoan());
  }

  ngOnDestroy() {
    this.routeSubscription?.unsubscribe();
    this.loanRequest?.unsubscribe();
    this.tasksRequest?.unsubscribe();
    this.reviewsRequest?.unsubscribe();
  }

  loadLoan() {
    this.loanRequest?.unsubscribe();
    this.tasksRequest?.unsubscribe();
    this.reviewsRequest?.unsubscribe();
    this.loan = undefined;
    this.activeTasks = [];
    this.loanReviews = [];
    this.loanLoadFailed = false;
    this.tasksLoadFailed = false;
    this.isLoanLoading = true;
    this.changeDetector.markForCheck();

    const id = Number(this.route.snapshot.paramMap.get('id'));
    this.loanRequest = this.loanService
      .getLoan(id)
      .pipe(
        finalize(() => {
          this.isLoanLoading = false;
          this.changeDetector.markForCheck();
        }),
      )
      .subscribe({
        next: (loan) => {
          this.loan = loan;
          this.refreshTasksAndReviews();
        },
        error: () => (this.loanLoadFailed = true),
      });
  }

  refreshTasksAndReviews() {
    this.loadActiveTasks();
    this.loadReviews();
  }

  loadReviews() {
    if (!this.loan) return;

    this.reviewsRequest?.unsubscribe();
    this.isReviewsLoading = true;
    this.reviewsLoadFailed = false;
    this.reviewsRequest = this.loanService
      .getLoanReviews(this.loan.id)
      .pipe(
        finalize(() => {
          this.isReviewsLoading = false;
          this.changeDetector.markForCheck();
        }),
      )
      .subscribe({
        next: (reviews) => (this.loanReviews = reviews),
        error: () => (this.reviewsLoadFailed = true),
      });
  }

  loadActiveTasks() {
    const key = this.loan?.processInstanceKey;
    if (key == null) return;

    this.tasksRequest?.unsubscribe();
    this.isTasksLoading = true;
    this.tasksLoadFailed = false;

    this.tasksRequest = this.loanService
      .getActiveTasks(key)
      .pipe(
        finalize(() => {
          this.isTasksLoading = false;
          this.changeDetector.markForCheck();
        }),
      )
      .subscribe({
        next: (tasks) => {
          this.activeTasks = tasks;
        },
        error: () => (this.tasksLoadFailed = true),
      });
  }
}
