import { TestBed } from '@angular/core/testing';
import { RouterTestingHarness } from '@angular/router/testing';
import { Router } from '@angular/router';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { appConfig } from '../../app.config';

describe('CreateLoanComponent', () => {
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

  it('validates the form, retains input on failure and reloads the list after success', async () => {
    const harness = await RouterTestingHarness.create('/loans/new');
    const page = harness.routeNativeElement!;
    const submit = page.querySelector<HTMLButtonElement>('button[type=submit]')!;
    submit.click();
    harness.detectChanges();
    expect(page.querySelectorAll('small').length).toBe(3);
    http.expectNone('/api/loans');

    function enter(selector: string, value: string) {
      const input = page.querySelector<HTMLInputElement>(selector)!;
      input.value = value;
      input.dispatchEvent(new Event('input'));
      harness.detectChanges();
    }
    enter('[formControlName=customerName]', ' Test Applicant ');
    enter('[formControlName=amount]', '1500');
    enter('[formControlName=durationMonths]', '12');
    submit.click();
    harness.detectChanges();
    expect(submit.disabled).toBe(true);
    const input = {
      customerName: 'Test Applicant',
      amount: 1500,
      durationMonths: 12,
      currency: 'USD',
    };
    const request = http.expectOne({ method: 'POST', url: '/api/loans' });
    expect(request.request.body).toEqual(input);
    request.flush(null, { status: 500, statusText: 'Server Error' });
    harness.detectChanges();
    expect(page.querySelector('[role=alert]')?.textContent).toContain('Unable to create');
    expect(submit.disabled).toBe(false);
    expect(TestBed.inject(Router).url).toBe('/loans/new');

    submit.click();
    const retry = http.expectOne({ method: 'POST', url: '/api/loans' });
    expect(retry.request.body).toEqual(input);
    retry.flush(null, { status: 201, statusText: 'Created' });
    await harness.fixture.whenStable();
    harness.detectChanges();
    expect(TestBed.inject(Router).url).toBe('/loans');
    http.expectOne({ method: 'GET', url: '/api/loans' }).flush({
      content: [
        { ...input, id: 42, status: 'PENDING', workflowStatus: 'NOT_STARTED', submittedBy: 5 },
      ],
      page: { number: 0, totalPages: 1 },
    });
    harness.detectChanges();
    const row = page.querySelector('tbody tr')!;
    expect(row.textContent).toContain('Test Applicant');
    expect(row.textContent).toContain('Pending');
    expect(row.textContent).not.toContain('Invalid Date');
    enter('input[type=search]', 'unmatched');
    expect(page.textContent).toContain('No data found');
    enter('input[type=search]', 'test applicant');
    expect(page.textContent).toContain('LN-42');
  });
});
