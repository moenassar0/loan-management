import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { appConfig } from '../app.config';
import { Login } from '../login/login';
import { AuthService } from './auth.service';

describe('CMS authentication', () => {
  const credentials = { email: 'reviewer@example.com', password: 'test-password' };
  let http: HttpTestingController;
  let router: Router;
  let auth: AuthService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [...appConfig.providers, provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
    auth = TestBed.inject(AuthService);
  });

  afterEach(() => {
    auth.clearToken();
    http.verify();
  });

  it('redirects guests and shows validation errors without sending invalid credentials', async () => {
    const harness = await RouterTestingHarness.create('/');
    expect(router.url).toBe('/login');
    const login = await harness.navigateByUrl('/home', Login);
    login.form.setValue({ email: 'invalid', password: '' });
    login.submit();
    harness.detectChanges();
    expect(harness.routeNativeElement?.textContent).toContain('Enter a valid email address.');
    expect(harness.routeNativeElement?.textContent).toContain('Password is required.');
  });

  it('keeps the form available after a failed login', async () => {
    const harness = await RouterTestingHarness.create();
    const login = await harness.navigateByUrl('/login', Login);
    login.form.setValue(credentials);
    login.submit();
    http.expectOne('/api/cms/login').flush(null, { status: 401, statusText: 'Unauthorized' });
    expect(auth.token).toBeNull();
    expect(login.submitting()).toBe(false);
    expect(login.error()).toContain('Incorrect');
  });

  it('signs in, redirects to home, and clears the session on an API 401', async () => {
    const harness = await RouterTestingHarness.create('/login');
    const page = harness.routeNativeElement!;
    for (const [name, value] of Object.entries(credentials)) {
      const input = page.querySelector<HTMLInputElement>(`#${name}`)!;
      input.value = value;
      input.dispatchEvent(new Event('input'));
    }
    page.querySelector<HTMLButtonElement>('button[type="submit"]')!.click();
    harness.detectChanges();
    expect(page.querySelector('button:disabled')).toBeTruthy();
    const request = http.expectOne({ method: 'POST', url: '/api/cms/login' });
    expect(request.request.body).toEqual(credentials);
    expect(request.request.headers.has('Authorization')).toBe(false);
    request.flush({ token: 'example-token', message: 'success' });
    await harness.fixture.whenStable();
    expect(router.url).toBe('/home');
    await harness.navigateByUrl('/login');
    expect(router.url).toBe('/home');

    const apiRequest = http.expectOne({ method: 'GET', url: '/api/loans' });
    expect(apiRequest.request.headers.get('Authorization')).toBe('Bearer example-token');
    apiRequest.flush(null, { status: 401, statusText: 'Unauthorized' });
    await harness.fixture.whenStable();
    expect(auth.token).toBeNull();
    expect(router.url).toBe('/login');
  });
});
