import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { RegisterComponent } from './register.component';
import { AuthService } from './services/auth.service';

describe('RegisterComponent', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [RegisterComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])]
    }).compileComponents();
  });

  it('registers and navigates to the dashboard', () => {
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
    const component = TestBed.createComponent(RegisterComponent).componentInstance;
    component.form.setValue({ email: 'user@example.test', password: 'password' });
    component.submit();
    const request = TestBed.inject(HttpTestingController).expectOne('/api/v1/auth/register');
    expect(request.request.method).toBe('POST');
    request.flush({ accessToken: 'access', refreshToken: 'refresh' });
    expect(TestBed.inject(AuthService).isAuthenticated()).toBe(true);
    expect(navigate).toHaveBeenCalledWith('/');
  });

  it('shows an error when registration fails', () => {
    const component = TestBed.createComponent(RegisterComponent).componentInstance;
    component.form.setValue({ email: 'user@example.test', password: 'password' });
    component.submit();
    TestBed.inject(HttpTestingController).expectOne('/api/v1/auth/register')
      .flush({}, { status: 500, statusText: 'Server Error' });
    expect(component.pending).toBe(false);
    expect(component.error).toContain('Could not create');
    expect(TestBed.inject(AuthService).isAuthenticated()).toBe(false);
  });
});
