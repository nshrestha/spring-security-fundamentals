import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { LoginComponent } from './login.component';
import { AuthService } from './services/auth.service';

describe('LoginComponent', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [LoginComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])]
    }).compileComponents();
  });

  it('shows an error and does not authenticate when login fails', () => {
    const fixture = TestBed.createComponent(LoginComponent);
    const component = fixture.componentInstance;
    component.form.setValue({ email: 'user@example.test', password: 'wrong' });
    component.submit();
    TestBed.inject(HttpTestingController).expectOne('/api/v1/auth/login')
      .flush({}, { status: 401, statusText: 'Unauthorized' });
    expect(component.pending).toBe(false);
    expect(component.error).toContain('Could not sign in');
    expect(TestBed.inject(AuthService).isAuthenticated()).toBe(false);
  });

  it('navigates to the dashboard after a successful login', () => {
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
    const component = TestBed.createComponent(LoginComponent).componentInstance;
    component.form.setValue({ email: 'user@example.test', password: 'password' });
    component.submit();
    TestBed.inject(HttpTestingController).expectOne('/api/v1/auth/login')
      .flush({ accessToken: 'access', refreshToken: 'refresh' });
    expect(navigate).toHaveBeenCalledWith('/');
  });
});
