import { HttpErrorResponse } from '@angular/common/http';
import {
  ChangeDetectorRef,
  Component,
  EventEmitter,
  inject,
  Input,
  OnChanges,
  OnDestroy,
  Output,
  SimpleChanges,
  ViewContainerRef,
} from '@angular/core';
import { finalize, Subscription } from 'rxjs';
import { DataTable, DataTableActionEvent, DataTableRowInfo } from '../../data-table/data-table';
import { formatDate } from '../helpers';
import { ActiveTask, Loan, LoanService } from '../loan.service';
import { ReviewDialogComponent } from './review-dialog/review-dialog.component';

type Task = Pick<ActiveTask, 'userTaskKey' | 'name' | 'assignee'>;
type UserTask = Loan & Task;
type ActiveTaskRow = ActiveTask & { id: number; assignedTo: string };

const claimFailed = 'Unable to claim this task. Please try again.';

@Component({
  selector: 'app-tasks',
  imports: [DataTable],
  templateUrl: './tasks.component.html',
  styleUrl: './tasks.component.css',
})
export class TasksComponent implements OnChanges, OnDestroy {
  @Input() loan?: Loan;
  @Input() activeTasks: ActiveTask[] = [];
  @Input() loading = false;
  @Input() loadFailed = false;
  @Output() readonly refreshTasks = new EventEmitter<void>();

  private readonly loanService = inject(LoanService);
  private readonly changeDetector = inject(ChangeDetectorRef);
  private readonly viewContainer = inject(ViewContainerRef);
  private claimRequest?: Subscription;

  tasks: UserTask[] = [];
  showMine = false;

  claimingKey: number | null = null;
  claimError = '';

  activeRows: ActiveTaskRow[] = [];
  readonly activeTaskColumns: DataTableRowInfo<ActiveTaskRow>[] = [
    { key: 'id', label: 'Task ID' },
    { key: 'name', label: 'Review stage' },
    { key: 'assignedTo', label: 'Assigned to' },
    { key: 'creationDate', label: 'Created' },
  ];

  get myTasks() {
    return this.tasks.filter((task) => task.assignee === 'You');
  }

  ngOnChanges(changes: SimpleChanges) {
    if (changes['activeTasks']) {
      this.activeRows = this.activeTasks.map((task) => ({
        ...task,
        id: task.userTaskKey,
        assignedTo: task.assignee || 'Unassigned',
        creationDate: formatDate(task.creationDate),
        actions: this.taskActions(task)
      }));
    }

    if (!changes['loan']) return;

    this.claimRequest?.unsubscribe();
    this.claimError = '';
  }

  ngOnDestroy() {
    this.claimRequest?.unsubscribe();
  }

  readonly claimLabel = (task: Task) => {
    if (task.assignee) return '';
    return this.claimingKey === task.userTaskKey ? 'Claiming...' : 'Claim';
  };

  readonly taskActions = (task: ActiveTask) => {
    let actions = [];
    if(task.canClaim){
      actions.push({ functionCalled: 'claim', label: "Claim" });
    }
    if(task.canReview){
      actions.push({ functionCalled: 'review', label: "Review" });
    }
    return actions;
  }

  onTaskAction({ functionCalled, id }: DataTableActionEvent) {
    switch (functionCalled) {
      case 'review':
        return this.review(id);
      case 'claim':
        return this.claim(id);
      default:
        throw new Error(`Unknown loan action: ${functionCalled}`);
    }
  }

  claim(id: number) {
    this.claimTask(id);
  }

  review(id: number) {
    const dialog = this.viewContainer.createComponent(ReviewDialogComponent);
    dialog.setInput('userTaskKey', id);
    dialog.instance.closed.subscribe((completed) => {
      dialog.destroy();
      if (completed) this.refreshTasks.emit();
    });
  }
  
  claimTask(userTaskKey: number) {
    if (this.claimingKey !== null) return;

    this.claimError = '';
    this.claimingKey = userTaskKey;
    this.claimRequest = this.loanService
      .claimTask(userTaskKey)
      .pipe(
        finalize(() => {
          this.claimingKey = null;
          this.changeDetector.markForCheck();
        }),
      )
      .subscribe({
        next: ({ status, message }) => {
          if (status === 'SUCCESS') this.updateTaskList(userTaskKey, 'claimed');
          else this.claimError = message || claimFailed;
        },
        error: (error: HttpErrorResponse) => this.handleClaimError(error, userTaskKey),
      });
  }

  private handleClaimError({ status, error }: HttpErrorResponse, taskKey: number) {
    if (status === 404 || status === 409) {
      this.claimError = error?.message || 'This task is no longer available to claim.';
      this.updateTaskList(taskKey, 'unavailable');
    } else if (status === 400 && error?.status === 'FAILED') {
      this.claimError = error.message || claimFailed;
    } else {
      this.claimError = claimFailed;
    }
  }

  private updateTaskList(taskKey: number, result: 'claimed' | 'unavailable') {
    if (this.loan) {
      this.refreshTasks.emit();
      return;
    }

    if (result === 'unavailable') {
      this.tasks = this.tasks.filter((task) => task.userTaskKey !== taskKey);
      return;
    }

    this.tasks = this.tasks.map((task) =>
      task.userTaskKey === taskKey ? { ...task, assignee: 'You' } : task,
    );
  }
}
