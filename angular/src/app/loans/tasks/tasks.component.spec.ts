import { TestBed } from '@angular/core/testing';
import { RouterTestingHarness } from '@angular/router/testing';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { appConfig } from '../../app.config';
import { TasksComponent } from './tasks.component';

describe('TasksComponent', () => {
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
  } as const;

  it('shows no sample tasks', async () => {
    const harness = await RouterTestingHarness.create('/tasks');
    expect(harness.routeNativeElement?.textContent).toContain('No data found');
  });

  it('moves a task into My tasks only after the server confirms the claim', () => {
    const fixture = TestBed.createComponent(TasksComponent);
    const page: HTMLElement = fixture.nativeElement;
    fixture.componentInstance.tasks = [
      {
        ...loan,
        userTaskKey: 77,
        name: 'First review',
        assignee: null,
      },
    ];
    fixture.detectChanges();
    const button = page.querySelector<HTMLButtonElement>('tbody button')!;
    button.click();
    expect(fixture.componentInstance.myTasks).toHaveLength(0);
    http.expectOne('/api/camunda/assign').flush({ status: 'FAILED', message: 'Claim failed' });
    fixture.detectChanges();
    expect(page.querySelector('[role=alert]')?.textContent).toContain('Claim failed');
    expect(fixture.componentInstance.myTasks).toHaveLength(0);

    button.click();
    http.expectOne('/api/camunda/assign').flush({ status: 'SUCCESS', message: 'Assigned' });
    page.querySelector<HTMLButtonElement>('.switcher button:last-child')!.click();
    fixture.detectChanges();
    expect(page.querySelector('tbody')?.textContent).toContain('First review');
    expect(page.querySelector('tbody')?.textContent).toContain('You');
    expect(page.querySelector('tbody button')).toBeNull();
  });

  it('removes an unavailable task without assigning it to the current user', async () => {
    const fixture = TestBed.createComponent(TasksComponent);
    const page: HTMLElement = fixture.nativeElement;
    fixture.componentInstance.tasks = [
      { ...loan, userTaskKey: 77, name: 'First review', assignee: null },
      { ...loan, userTaskKey: 78, name: 'Second review', assignee: '7' },
    ];
    fixture.detectChanges();
    page.querySelector<HTMLButtonElement>('tbody button')!.click();
    http
      .expectOne('/api/camunda/assign')
      .flush({ message: 'Already assigned' }, { status: 409, statusText: 'Conflict' });

    await fixture.whenStable();
    expect(page.querySelector('[role=alert]')?.textContent).toContain('Already assigned');
    expect(page.textContent).not.toContain('First review');
    expect(page.textContent).toContain('Second review');
    expect(fixture.componentInstance.myTasks).toHaveLength(0);
  });

  it('displays the supplied tasks and cancels an outstanding claim when the loan changes', () => {
    const fixture = TestBed.createComponent(TasksComponent);
    const page: HTMLElement = fixture.nativeElement;
    fixture.componentRef.setInput('loan', loan);
    fixture.componentRef.setInput('activeTasks', [
      {
        userTaskKey: 77,
        name: 'First review',
        assignee: null,
        creationDate: loan.createdAt,
        canClaim: true,
        canReview: false,
      },
    ]);
    fixture.detectChanges();
    http.expectNone((request) => request.method === 'GET');
    expect(page.querySelector('tbody')?.textContent).toContain('First review');

    page.querySelector<HTMLButtonElement>('tbody button')!.click();
    const claim = http.expectOne('/api/camunda/assign');
    fixture.componentRef.setInput('loan', { ...loan, id: 44, processInstanceKey: null });
    fixture.componentRef.setInput('activeTasks', []);
    fixture.detectChanges();
    expect(claim.cancelled).toBe(true);
    expect(page.textContent).toContain('No data found');
  });
});
