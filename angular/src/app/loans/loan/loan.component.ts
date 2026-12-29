import { Component, computed, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Router, RouterLink } from '@angular/router';
import { DataTable, DataTableRowInfo } from '../../data-table/data-table';
import { amount, formatDate, statusLabel } from '../helpers';
import { Loan, LoanPage, LoanService } from '../loan.service';

function loanRow(loan: Loan) {
  return {
    id: loan.id,
    reference: `LN-${loan.id}`,
    customerName: loan.customerName,
    amount: amount(loan),
    term: `${loan.durationMonths} mo`,
    submitted: formatDate(loan.createdAt),
    status: statusLabel(loan.status),
  };
}

@Component({
  imports: [DataTable, RouterLink],
  templateUrl: './loan.component.html',
  styleUrl: './loan.component.css',
})
export class LoanComponent {
  private readonly loanService = inject(LoanService);
  private readonly destroyRef = inject(DestroyRef);
  private page = 0;

  readonly router = inject(Router);
  readonly loans = signal<LoanPage | null>(null);
  readonly loadFailed = signal(false);
  readonly rows = computed(() => this.loans()?.content.map(loanRow) ?? []);

  readonly columns: DataTableRowInfo<ReturnType<typeof loanRow>>[] = [
    { key: 'reference', label: 'Loan ID' },
    { key: 'customerName', label: 'Customer' },
    { key: 'amount', label: 'Amount' },
    { key: 'term', label: 'Term' },
    { key: 'submitted', label: 'Submitted' },
    { key: 'status', label: 'Status' },
  ];

  ngOnInit() {
    this.loadLoans();
  }

  loadLoans(page = this.page) {
    this.page = page;
    this.loans.set(null);
    this.loadFailed.set(false);
    this.loanService.getLoans(page)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (result) => {
          this.loans.set(result)
        },
        error: () => {
          this.loadFailed.set(true)
        }
      });
  }
}
