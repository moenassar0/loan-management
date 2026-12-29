import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { RouterTestingHarness } from '@angular/router/testing';
import { appConfig } from '../../../app.config';

describe('Review dialog', () => {
  const tasksUrl = '/api/loans/user-tasks?processInstanceKey=1234';
  const reviewsUrl = '/api/loans/tasks?loanId=42';
  const completeUrl = '/api/camunda/complete';
  let http: HttpTestingController;

  beforeEach(() => {
    // jsdom does not implement the native dialog methods.
    HTMLDialogElement.prototype.showModal = function () {
      this.open = true;
    };
    HTMLDialogElement.prototype.close = function (value = '') {
      this.open = false;
      this.returnValue = value;
      this.dispatchEvent(new Event('close'));
    };
    TestBed.configureTestingModule({
      providers: [...appConfig.providers, provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
    sessionStorage.setItem('cms.token', 'test');
  });

  afterEach(() => {
    sessionStorage.removeItem('cms.token');
    Reflect.deleteProperty(HTMLDialogElement.prototype, 'showModal');
    Reflect.deleteProperty(HTMLDialogElement.prototype, 'close');
    http.verify();
  });

  async function openReview() {
    const harness = await RouterTestingHarness.create('/loans/42');
    http.expectOne('/api/loans/42').flush({
      id: 42, amount: 1500, currency: 'USD', status: 'PENDING',
      workflowStatus: 'STARTED', processInstanceKey: 1234,
    });
    http.expectOne(reviewsUrl).flush([]);
    http.expectOne(tasksUrl).flush([
      { userTaskKey: 77, name: 'First review', canClaim: true },
      { userTaskKey: 88, name: 'Second review', assignee: '5', canReview: true },
    ]);
    harness.detectChanges();
    const page = harness.routeNativeElement!;
    page.querySelector<HTMLButtonElement>('tbody tr:last-child button')!.click();
    harness.detectChanges();
    const dialog = page.querySelector('dialog')!;
    expect(dialog.open).toBe(true);
    return { harness, dialog, done: dialog.querySelector<HTMLButtonElement>('[type=submit]')! };
  }

  it('requires a decision and submits the selected task once without a comment', async () => {
    const { harness, dialog, done } = await openReview();
    done.click();
    http.expectNone(completeUrl);
    dialog.querySelector('select')!.value = 'APPROVED';
    done.click();
    done.click();
    const request = http.expectOne({ method: 'POST', url: completeUrl });
    expect(request.request.body).toEqual({ userTaskKey: 88, decision: 'APPROVED', comments: null });
    request.flush({ status: 'SUCCESS' });
    expect(dialog.isConnected).toBe(false);
    http.expectOne(tasksUrl).flush([]);
    http.expectOne(reviewsUrl).flush([{
      id: 23, loan_id: 42, reviewer_id: 5, elementId: 'Review2',
      decision: 'APPROVED', comments: null, reviewedAt: '2026-12-29T01:10:52Z',
    }]);
    harness.detectChanges();
    expect(harness.routeNativeElement?.querySelector('app-reviewer-inbox')?.textContent)
      .toContain('Approved');
  });

  it('retains the rejection and comment on error and allows cancelling', async () => {
    const { harness, dialog, done } = await openReview();
    dialog.querySelector('select')!.value = 'REJECTED';
    dialog.querySelector('textarea')!.value = 'Missing documents';
    done.click();
    const request = http.expectOne(completeUrl);
    expect(request.request.body).toEqual({
      userTaskKey: 88, decision: 'REJECTED', comments: 'Missing documents',
    });
    request.flush({ message: 'Review failed' }, { status: 400, statusText: 'Bad Request' });
    harness.detectChanges();
    expect(dialog.querySelector('[role=alert]')?.textContent).toContain('Review failed');
    expect(dialog.querySelector('textarea')!.value).toBe('Missing documents');
    dialog.querySelector<HTMLButtonElement>('[type=button]')!.click();
    expect(dialog.isConnected).toBe(false);
    http.expectNone(tasksUrl);
  });
});
