import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { authInterceptor } from './auth.interceptor';
import { AuthService } from './auth.service';

describe('authInterceptor', () => {
  let auth: AuthService;
  let client: HttpClient;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting()
      ]
    });
    auth = TestBed.inject(AuthService);
    client = TestBed.inject(HttpClient);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    http.verify();
    sessionStorage.clear();
  });

  function signIn(): void {
    auth.login({ email: 'user@example.test', password: 'password' }).subscribe();
    http.expectOne('/api/v1/auth/login').flush({ accessToken: 'access-1', refreshToken: 'refresh-1' });
  }

  it('attaches the bearer token to API requests', () => {
    signIn();
    client.get('/api/v1/accounts').subscribe();
    const request = http.expectOne('/api/v1/accounts');
    expect(request.request.headers.get('Authorization')).toBe('Bearer access-1');
    request.flush([]);
  });

  it('refreshes once on 401 and retries the original request with the new token', () => {
    signIn();
    let body: unknown;
    client.get('/api/v1/accounts').subscribe(value => body = value);
    http.expectOne('/api/v1/accounts').flush('', { status: 401, statusText: 'Unauthorized' });

    http.expectOne('/api/v1/auth/refresh').flush({ accessToken: 'access-2', refreshToken: 'refresh-2' });
    const retry = http.expectOne('/api/v1/accounts');
    expect(retry.request.headers.get('Authorization')).toBe('Bearer access-2');
    retry.flush([{ id: 'a1' }]);

    expect(body).toEqual([{ id: 'a1' }]);
  });

  it('does not intercept auth endpoints', () => {
    auth.login({ email: 'user@example.test', password: 'password' }).subscribe();
    const request = http.expectOne('/api/v1/auth/login');
    expect(request.request.headers.has('Authorization')).toBe(false);
    request.flush({ accessToken: 'access-1', refreshToken: 'refresh-1' });
  });
});
