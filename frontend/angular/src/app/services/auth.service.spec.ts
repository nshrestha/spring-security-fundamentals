import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { AuthService } from './auth.service';

describe('AuthService', () => {
  let service: AuthService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });
    service = TestBed.inject(AuthService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    http.verify();
    sessionStorage.clear();
  });

  it('authenticates with the login API and clears the local session', () => {
    service.login({ email: 'user@example.test', password: 'password' }).subscribe();
    const request = http.expectOne('/api/v1/auth/login');
    expect(request.request.method).toBe('POST');
    request.flush({ accessToken: 'access', refreshToken: 'refresh' });
    expect(service.isAuthenticated()).toBe(true);
    expect(service.accessToken()).toBe('access');
    service.clear();
    expect(service.isAuthenticated()).toBe(false);
    expect(service.hasRefreshToken()).toBe(false);
  });

  it('shares one refresh request across concurrent callers and stores the rotated refresh token', () => {
    service.login({ email: 'user@example.test', password: 'password' }).subscribe();
    http.expectOne('/api/v1/auth/login').flush({ accessToken: 'access', refreshToken: 'refresh-1' });

    const tokens: string[] = [];
    service.refresh().subscribe(token => tokens.push(token));
    service.refresh().subscribe(token => tokens.push(token));
    const request = http.expectOne('/api/v1/auth/refresh');
    expect(request.request.body).toEqual({ refreshToken: 'refresh-1' });
    request.flush({ accessToken: 'access-2', refreshToken: 'refresh-2' });

    expect(tokens).toEqual(['access-2', 'access-2']);
    expect(sessionStorage.getItem('banking.refreshToken')).toBe('refresh-2');
  });

  it('revokes the server family on logout and ends the local session even if the call fails', () => {
    service.login({ email: 'user@example.test', password: 'password' }).subscribe();
    http.expectOne('/api/v1/auth/login').flush({ accessToken: 'access', refreshToken: 'refresh' });

    service.logout().subscribe();
    expect(service.isAuthenticated()).toBe(false);
    expect(service.hasRefreshToken()).toBe(false);
    http.expectOne('/api/v1/auth/logout').flush('', { status: 500, statusText: 'Server Error' });
  });

  it('does not authenticate on a malformed registration response', () => {
    let failed = false;
    service.register({ email: 'user@example.test', password: 'password' })
      .subscribe({ error: () => { failed = true; } });
    http.expectOne('/api/v1/auth/register').flush({ accessToken: '' });
    expect(failed).toBe(true);
    expect(service.isAuthenticated()).toBe(false);
  });
});
