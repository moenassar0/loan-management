import { TestBed } from '@angular/core/testing';
import { RouterTestingHarness } from '@angular/router/testing';
import { Router } from '@angular/router';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { appConfig } from '../../app.config';

describe('LoanComponent and workspace routes', () => {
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

  it('protects each workspace route', async () => {
    sessionStorage.removeItem('cms.token');
    const harness = await RouterTestingHarness.create();
    for (const path of ['/loans', '/tasks', '/loans/new', '/loans/42']) {
      await harness.navigateByUrl(path);
      expect(TestBed.inject(Router).url).toBe('/login');
    }
  });
  it('distinguishes loading, a failed request and an empty response', async () => {
    const harness = await RouterTestingHarness.create('/loans');
    const page = harness.routeNativeElement!;
    expect(page.textContent).toContain('Loading loans');
    expect(page.querySelector('app-data-table')).toBeNull();

    http.expectOne({ method: 'GET', url: '/api/loans' }).flush(null, {
      status: 500,
      statusText: 'Server Error',
    });
    harness.detectChanges();
    expect(page.querySelector('[role=alert]')?.textContent).toContain('Unable to load loans');
    expect(page.querySelector('app-data-table')).toBeNull();

    page.querySelector<HTMLButtonElement>('main button')!.click();
    harness.detectChanges();
    http
      .expectOne({ method: 'GET', url: '/api/loans' })
      .flush({ content: [], page: { number: 0, totalPages: 0 } });
    harness.detectChanges();
    expect(page.querySelector('tbody')?.textContent).toContain('No data found');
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

  it('renders the current page and loads the next page of loans', async () => {
    const harness = await RouterTestingHarness.create('/loans');
    const page = harness.routeNativeElement!;
    http.expectOne('/api/loans').flush({ content: [loan], page: { number: 0, totalPages: 2 } });
    harness.detectChanges();
    expect(page.textContent).toContain('LN-42');
    expect(page.textContent).toContain('12 mo');
    expect(page.textContent).toContain('Pending');
    page.querySelector<HTMLButtonElement>('main button.secondary:last-child')!.click();
    http.expectOne('/api/loans?page=1').flush({
      content: [{ ...loan, id: 45, status: 'APPROVED' }],
      page: { number: 1, totalPages: 2 },
    });
    harness.detectChanges();
    expect(page.textContent).toContain('LN-45');
    expect(page.textContent).not.toContain('LN-42');
    expect(page.textContent).toContain('Approved');
    expect(page.textContent).toContain('Page 2 of 2');
  });
});
