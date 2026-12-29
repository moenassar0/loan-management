import { TestBed } from '@angular/core/testing';
import { RouterTestingHarness } from '@angular/router/testing';
import { NavigationEnd, Router } from '@angular/router';
import { filter, firstValueFrom } from 'rxjs';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { appConfig } from '../../app.config';

describe('LoanDetailsComponent', () => {
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [...appConfig.providers, provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
    sessionStorage.setItem('cms.token', 'test');
  });
  afterEach(() => {
    sessionStorage.removeItem('cms.token');
    http.verify();
  });

  const loan = {
    id: 42,
    customerName: 'Test Applicant',
    amount: 1500,
    currency: 'USD',
    durationMonths: 12,
    status: 'PENDING',
    workflowStatus: 'STARTED',
    submittedBy: 5,
    createdAt: '2026-12-15T10:00:00Z',
    processInstanceKey: 1234,
  };

  it('opens a loan from a row and loads the active tasks of its workflow', async () => {
    const harness = await RouterTestingHarness.create('/loans');
    const page = harness.routeNativeElement!;
    http.expectOne('/api/loans').flush({ content: [loan], page: { number: 0, totalPages: 1 } });
    harness.detectChanges();
    const router = TestBed.inject(Router);
    const navigation = firstValueFrom(
      router.events.pipe(filter((event) => event instanceof NavigationEnd)),
    );
    page.querySelector<HTMLElement>('tbody td:nth-child(2)')!.click();
    await navigation;
    harness.detectChanges();
    expect(TestBed.inject(Router).url).toBe('/loans/42');
    http.expectOne('/api/loans/42').flush(loan);
    harness.detectChanges();
    expect(page.querySelector('h1')?.textContent).toContain('LN-42');
    expect(page.querySelector('dl')?.textContent).toContain('Test Applicant');
    expect(page.querySelector('dl')?.textContent).toContain('12 months');
    expect(page.textContent).toContain('Loading active tasks');
    http.expectOne(tasksUrl).flush([task]);
    http.expectOne({ method: 'GET', url: reviewsUrl }).flush([{
      id: 12, loan_id: 42, reviewer_id: 5, decision: 'APPROVED',
      elementId: 'Review1', comments: 'Verified', reviewedAt: loan.createdAt,
    }]);
    await harness.fixture.whenStable();
    harness.detectChanges();
    const table = page.querySelector('table[aria-label="Active tasks"]')!;
    expect(table.textContent).toContain('First review');
    expect(table.textContent).toContain('Unassigned');
    expect(table.querySelector('tbody button')?.textContent?.trim()).toBe('Claim');
    const reviews = page.querySelector('table[aria-label="Loan reviews"]')!;
    expect(reviews.textContent).toContain('Verified');
    expect(reviews.querySelector('button')).toBeNull();
    expect(table.textContent).not.toContain('Verified');
  });

  const reviewsUrl = '/api/loans/tasks?loanId=42';
  const tasksUrl = '/api/loans/user-tasks?processInstanceKey=1234';
  const task = {
    userTaskKey: 77,
    name: 'First review',
    assignee: null,
    canClaim: true,
    canReview: false,
    creationDate: loan.createdAt,
  };

  it('loads tasks only after a successful loan retry', async () => {
    const harness = await RouterTestingHarness.create('/loans/42');
    const page = harness.routeNativeElement!;
    http.expectOne('/api/loans/42').flush(null, { status: 500, statusText: 'Server Error' });
    await harness.fixture.whenStable();

    page.querySelector<HTMLButtonElement>('main button')!.click();
    harness.detectChanges();
    expect(page.textContent).toContain('Loading loan details');
    http.expectNone((request) => request.url.includes('user-tasks'));

    http.expectOne('/api/loans/42').flush(loan);
    http.expectOne(tasksUrl).flush([task]);
    http.expectOne(reviewsUrl).flush([]);
    await harness.fixture.whenStable();
    expect(page.querySelector('app-tasks tbody')?.textContent).toContain('First review');
    expect(page.querySelector('[role=alert]')).toBeNull();
  });

  it('cancels pending loan and task requests when the route changes', async () => {
    const harness = await RouterTestingHarness.create('/loans/41');
    const pendingLoan = http.expectOne('/api/loans/41');
    await harness.navigateByUrl('/loans/42');
    expect(pendingLoan.cancelled).toBe(true);
    http.expectOne('/api/loans/42').flush(loan);
    const pendingTasks = http.expectOne(tasksUrl);
    const pendingReviews = http.expectOne(reviewsUrl);

    await harness.navigateByUrl('/loans/43');
    expect(pendingTasks.cancelled).toBe(true);
    expect(pendingReviews.cancelled).toBe(true);
    http.expectOne('/api/loans/43').flush({ ...loan, id: 43, processInstanceKey: 5678 });
    http.expectOne('/api/loans/user-tasks?processInstanceKey=5678').flush([]);
    http.expectOne('/api/loans/tasks?loanId=43').flush([]);
    await harness.fixture.whenStable();
    expect(harness.routeNativeElement?.textContent).toContain('LN-43');
    expect(harness.routeNativeElement?.textContent).toContain('No data found');
  });

  async function openTasks() {
    const harness = await RouterTestingHarness.create('/loans/42');
    http.expectOne('/api/loans/42').flush(loan);
    http.expectOne(reviewsUrl).flush([]);
    harness.detectChanges();
    http.expectOne(tasksUrl).flush([
      task,
      { ...task, userTaskKey: 78, assignee: '9', canClaim: false },
      { ...task, userTaskKey: 79, canClaim: false },
    ]);
    await harness.fixture.whenStable();
    harness.detectChanges();
    return harness;
  }

  it('claims only unassigned tasks using the task key and refreshes the assignee', async () => {
    const harness = await openTasks();
    const page = harness.routeNativeElement!;
    const buttons = page.querySelectorAll<HTMLButtonElement>('tbody button');
    expect(buttons).toHaveLength(1);
    buttons[0].click();
    buttons[0].click();
    harness.detectChanges();
    expect(buttons[0].disabled).toBe(true);
    const request = http.expectOne({ method: 'POST', url: '/api/camunda/assign' });
    expect(request.request.body).toEqual({ userTaskKey: task.userTaskKey });
    expect(request.request.headers.get('Authorization')).toBe('Bearer test');
    request.flush({ status: 'SUCCESS', message: 'Task assigned successfully' });
    harness.detectChanges();
    http.expectOne(tasksUrl).flush([{ ...task, assignee: '5', canClaim: false }]);
    http.expectOne(reviewsUrl).flush([]);
    await harness.fixture.whenStable();
    harness.detectChanges();
    expect(page.querySelector('tbody td:nth-child(3)')?.textContent?.trim()).toBe('5');
    expect(page.querySelector('tbody button')).toBeNull();
  });

  it('displays a validation error without changing or refreshing the task', async () => {
    const harness = await openTasks();
    const page = harness.routeNativeElement!;
    const button = page.querySelector<HTMLButtonElement>('tbody button')!;
    button.click();
    const message = 'userTaskKey is required.';
    http
      .expectOne('/api/camunda/assign')
      .flush(
        { status: 'FAILED', errorCode: 'VALIDATION_ERROR', message },
        { status: 400, statusText: 'Bad Request' },
      );
    harness.detectChanges();
    expect(page.querySelector('[role=alert]')?.textContent).toContain(message);
    expect(button.disabled).toBe(false);
    expect(page.querySelector('tbody')?.textContent).toContain('Unassigned');
  });

  it('shows a conflict and refreshes tasks when another reviewer claims first', async () => {
    const harness = await openTasks();
    const page = harness.routeNativeElement!;
    page.querySelector<HTMLButtonElement>('tbody button')!.click();
    const message = 'The task is no longer available for this action.';
    http
      .expectOne('/api/camunda/assign')
      .flush(
        { status: 'FAILED', errorCode: 'TASK_CONFLICT', message },
        { status: 409, statusText: 'Conflict' },
      );
    harness.detectChanges();
    http.expectOne(tasksUrl).flush([{ ...task, assignee: '7', canClaim: false }]);
    http.expectOne(reviewsUrl).flush([]);
    await harness.fixture.whenStable();
    harness.detectChanges();
    expect(page.querySelector('[role=alert]')?.textContent).toContain(message);
    expect(page.querySelector('tbody button')).toBeNull();
  });

  it('allows retry after a workflow error without changing the assignee', async () => {
    const harness = await openTasks();
    const page = harness.routeNativeElement!;
    const button = page.querySelector<HTMLButtonElement>('tbody button')!;
    button.click();
    http.expectOne('/api/camunda/assign').flush(null, { status: 502, statusText: 'Bad Gateway' });
    harness.detectChanges();
    expect(page.querySelector('[role=alert]')?.textContent).toContain('Unable to claim');
    expect(page.querySelector('tbody')?.textContent).toContain('Unassigned');
    expect(button.disabled).toBe(false);
    button.click();
    harness.detectChanges();
    expect(page.querySelector('[role=alert]')).toBeNull();
    http.expectOne('/api/camunda/assign').flush(null, { status: 404, statusText: 'Not Found' });
    harness.detectChanges();
    http.expectOne(tasksUrl).flush([]);
    http.expectOne(reviewsUrl).flush([]);
    await harness.fixture.whenStable();
    harness.detectChanges();
    expect(page.textContent).toContain('No data found');
  });

  it('shows an error without querying tasks for a missing loan', async () => {
    const harness = await RouterTestingHarness.create('/loans/99');
    http.expectOne('/api/loans/99').flush(null, { status: 404, statusText: 'Not Found' });
    await harness.fixture.whenStable();
    harness.detectChanges();
    expect(harness.routeNativeElement?.querySelector('[role=alert]')?.textContent).toContain(
      'Unable to load loan details',
    );
  });

  it('opens a direct link without requesting tasks for a missing workflow', async () => {
    const harness = await RouterTestingHarness.create('/loans/42');
    http
      .expectOne('/api/loans/42')
      .flush({ ...loan, processInstanceKey: null, workflowStatus: 'NOT_STARTED' });
    http.expectOne(reviewsUrl).flush([]);
    http.expectNone(tasksUrl);
    await harness.fixture.whenStable();
    harness.detectChanges();
    expect(harness.routeNativeElement?.textContent).toContain('Not started');
    expect(harness.routeNativeElement?.textContent).toContain('No data found');
  });

  it('retries reviews independently while active tasks remain available', async () => {
    const harness = await RouterTestingHarness.create('/loans/42');
    const page = harness.routeNativeElement!;
    http.expectOne('/api/loans/42').flush(loan);
    http.expectOne(tasksUrl).flush([task]);
    http.expectOne(reviewsUrl).flush(null, { status: 503, statusText: 'Unavailable' });
    harness.detectChanges();
    expect(page.querySelector('app-tasks tbody')?.textContent).toContain('Claim');
    expect(page.querySelector('[role=alert]')?.textContent).toContain('Unable to load loan reviews');
    page.querySelector<HTMLButtonElement>('[aria-labelledby="reviews-title"] button')!.click();
    http.expectOne(reviewsUrl).flush([]);
    harness.detectChanges();
    expect(page.querySelector('app-reviewer-inbox')?.textContent).toContain('No data found');
  });

  it('keeps loan details visible while retrying failed task requests', async () => {
    const harness = await RouterTestingHarness.create('/loans/42');
    const page = harness.routeNativeElement!;
    http.expectOne('/api/loans/42').flush(loan);
    harness.detectChanges();
    http.expectOne(tasksUrl).flush(null, { status: 503, statusText: 'Unavailable' });
    http.expectOne(reviewsUrl).flush([]);
    await harness.fixture.whenStable();
    harness.detectChanges();
    expect(page.textContent).toContain('Test Applicant');
    expect(page.querySelector('[role=alert]')?.textContent).toContain(
      'Unable to load active tasks',
    );
    page.querySelector<HTMLButtonElement>('main button')!.click();
    harness.detectChanges();
    http.expectOne(tasksUrl).flush([]);
    http.expectOne(reviewsUrl).flush([]);
    await harness.fixture.whenStable();
    harness.detectChanges();
    expect(page.textContent).toContain('No data found');
  });
});
