import {
  AfterViewInit,
  Component,
  DestroyRef,
  ElementRef,
  inject,
  input,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ApiService } from '../../../api.service';

@Component({
  selector: 'app-review-dialog',
  templateUrl: './review-dialog.component.html',
})
export class ReviewDialogComponent implements AfterViewInit {
  readonly userTaskKey = input.required<number>();
  readonly closed = output<boolean>();
  readonly saving = signal(false);
  readonly error = signal('');

  private readonly api = inject(ApiService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('dialog');

  ngAfterViewInit() {
    this.dialog().nativeElement.showModal();
  }

  complete(decision: string, comments: string) {
    if (this.saving() || !decision) return;

    this.saving.set(true);
    this.error.set('');
    this.api
      .post<{ status: 'SUCCESS' | 'FAILED'; message: string }>('camunda/complete', {
        userTaskKey: this.userTaskKey(),
        decision,
        comments: comments.trim() || null,
      })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: ({ status, message }) => {
          if (status === 'SUCCESS') this.dialog().nativeElement.close('completed');
          else this.showError(message);
        },
        error: (response) => this.showError(response.error?.message),
      });
  }

  private showError(message?: string) {
    this.saving.set(false);
    this.error.set(message || 'Unable to complete the review. Please try again.');
  }
}
