import { Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { finalize } from 'rxjs';
import { LoanService } from '../loan.service';

@Component({
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './create-loan.component.html',
  styleUrl: './create-loan.component.css',
})
export class CreateLoanComponent {
  private readonly loanService = inject(LoanService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly router = inject(Router);
  readonly submitting = signal(false);
  readonly error = signal('');

  readonly form = inject(FormBuilder).nonNullable.group({
    customerName: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(120)]],
    amount: [
      null as number | null,
      [Validators.required, Validators.min(0.01), Validators.pattern(/^\d{1,13}(\.\d{1,2})?$/)],
    ],
    currency: ['USD', Validators.required],
    durationMonths: [
      null as number | null,
      [
        Validators.required,
        Validators.min(1),
        Validators.max(2147483647),
        Validators.pattern(/^\d+$/),
      ],
    ],
  });

  invalid(field: keyof typeof this.form.controls) {
    const control = this.form.controls[field];
    return control.touched && control.invalid;
  }

  submit() {
    if (this.submitting()) return;
    this.error.set('');
    this.form.markAllAsTouched();
    const { customerName, amount, currency, durationMonths } = this.form.getRawValue();
    if (this.form.invalid || amount == null || durationMonths == null) return;

    this.submitting.set(true);
    this.loanService
      .createLoan({ customerName: customerName.trim(), amount, currency, durationMonths })
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.submitting.set(false)),
      )
      .subscribe({
        next: () => this.router.navigateByUrl('/loans'),
        error: () => this.error.set('Unable to create the loan. Please try again.'),
      });
  }
}
