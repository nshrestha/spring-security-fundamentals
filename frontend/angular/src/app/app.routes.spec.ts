import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { DashboardComponent } from './dashboard.component';
import { LoginComponent } from './login.component';
import { routes } from './app.routes';
import { AuthService } from './services/auth.service';

describe('dashboard routes', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter(routes)]
    });
  });

  afterEach(() => {
    TestBed.inject(HttpTestingController).verify();
  });

  it('requires sign-in for both dashboard URLs and after sign-out', async () => {
    const harness = await RouterTestingHarness.create();
    await harness.navigateByUrl('/demo', LoginComponent);
    expect(harness.routeNativeElement?.textContent).not.toMatch(/total sample balance/i);
    await harness.navigateByUrl('/', LoginComponent);
    expect(harness.routeNativeElement?.textContent).not.toMatch(/total sample balance/i);

    const auth = TestBed.inject(AuthService);
    auth.login({ email: 'user@example.test', password: 'password' }).subscribe();
    TestBed.inject(HttpTestingController).expectOne('/api/v1/auth/login')
      .flush({ accessToken: 'access', refreshToken: 'refresh' });

    await harness.navigateByUrl('/demo', DashboardComponent);
    expect(harness.routeNativeElement?.textContent).toMatch(/total sample balance/i);
    await harness.navigateByUrl('/', DashboardComponent);
    expect(harness.routeNativeElement?.textContent).toMatch(/total sample balance/i);

    auth.clear();
    await harness.navigateByUrl('/login', LoginComponent);
    await harness.navigateByUrl('/demo', LoginComponent);
    expect(harness.routeNativeElement?.textContent).not.toMatch(/total sample balance/i);
  });
});
