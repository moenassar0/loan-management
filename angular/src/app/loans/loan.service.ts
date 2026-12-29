import { inject, Injectable } from '@angular/core';
import { map } from 'rxjs';
import { ApiService } from '../api.service';

export const loanStatuses = ['PENDING', 'APPROVED', 'REJECTED', 'CANCELLED'] as const;

export interface LoanInput {
  customerName: string;
  amount: number;
  currency: string;
  durationMonths: number;
}

export interface Loan extends LoanInput {
  id: number;
  status: (typeof loanStatuses)[number];
  workflowStatus: 'NOT_STARTED' | 'STARTING' | 'STARTED' | 'FAILED' | 'COMPLETED' | 'CANCELLED';
  submittedBy: number;
  createdAt?: string;
  processInstanceKey: number | null;
}

export interface LoanPage {
  content: Loan[];
  page: { number: number; totalPages: number };
}

export interface ActiveTask {
  userTaskKey: number;
  name: string;
  assignee: string | null;
  creationDate: string;
  canClaim: boolean;
  canReview: boolean;
}

export interface LoanReview {
  id: number;
  loan_id: number;
  reviewer_id: number;
  elementId: string;
  decision: string;
  comments: string | null;
  reviewedAt: string;
}

@Injectable({ providedIn: 'root' })
export class LoanService {
  private readonly api = inject(ApiService);

  getLoans(page = 0) {
    const path = page === 0 ? 'loans' : `loans?page=${page}`;
    return this.api
      .get<LoanPage | Loan[]>(path)
      .pipe(
        map((result) =>
          Array.isArray(result) ? { content: result, page: { number: 0, totalPages: 1 } } : result,
        ),
      );
  }

  getLoan(id: number) {
    return this.api.get<Loan>(`loans/${id}`);
  }

  getActiveTasks(processInstanceKey: number) {
    return this.api.get<ActiveTask[]>(
      `loans/user-tasks?processInstanceKey=${processInstanceKey}`,
    );
  }

  getLoanReviews(loanId: number) {
    return this.api.get<LoanReview[]>(
      `loans/tasks?loanId=${loanId}`,
    );
  }

  claimTask(userTaskKey: number) {
    return this.api.post<{ status: 'SUCCESS' | 'FAILED'; message: string }>('camunda/assign', {
      userTaskKey,
    });
  }

  createLoan(input: LoanInput) {
    return this.api.post<void>('loans', input);
  }
}
