import { Component, inject } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from './services/auth.service';

@Component({
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  template: `
    <section class="auth-shell" aria-label="Create an account">
      <div class="auth-story">
        <div>
          <span class="story-pill"><span class="story-pill-dot"></span> A FRESH PERSPECTIVE</span>
          <h1>A simpler view of <em>your money.</em></h1>
          <p>Meet a calmer way to explore your accounts and keep the bigger picture in sight.</p>
        </div>
        <div class="story-visual" aria-hidden="true">
          <div class="story-orbit story-orbit-one"></div><div class="story-orbit story-orbit-two"></div>
          <div class="sample-card">
            <div class="sample-card-top"><span>Banking.</span><span class="sample-card-symbol">✳</span></div>
            <div><small>SAMPLE ACCOUNT</small><strong>Everyday, made easy.</strong></div>
            <div class="sample-card-bottom"><span>•••• &nbsp; 2408</span><span>DEMO</span></div>
          </div>
          <div class="story-note"><span class="story-note-icon">↗</span><span><strong>One clear view</strong><small>Explore with sample data</small></span></div>
        </div>
        <div class="story-footer"><span>DESIGNED FOR THE EVERYDAY</span><span>02 / 02</span></div>
      </div>
      <div class="auth-form-panel">
        <div class="auth-form-inner">
          <p class="eyebrow">LET'S GET STARTED</p>
          <h2>Create an account</h2>
          <p class="auth-subtitle">Set up your development account in a few simple steps.</p>
          <form class="auth-form" [formGroup]="form" (ngSubmit)="submit()">
            <label class="field">Email
              <input type="email" autocomplete="email" formControlName="email" placeholder="you@example.com">
            </label>
            <label class="field">Password
              <input type="password" autocomplete="new-password" formControlName="password" placeholder="Create a password">
            </label>
            @if (error) { <p role="alert" class="form-error">{{ error }}</p> }
            <button class="primary-button" type="submit" [disabled]="form.invalid || pending">
              <span>{{ pending ? 'Creating account...' : 'Register' }}</span><span aria-hidden="true">→</span>
            </button>
          </form>
          <p class="auth-switch">Already registered? <a routerLink="/login">Sign in <span aria-hidden="true">↗</span></a></p>
          <div class="demo-prompt">
            <span class="demo-prompt-icon" aria-hidden="true">✦</span>
            <span><strong>Explore the demo</strong><small>Create an account to see the dashboard with fictional data.</small></span>
          </div>
        </div>
      </div>
    </section>
  `
})
export class RegisterComponent {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly fb = inject(FormBuilder);
  readonly form = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', Validators.required]
  });
  pending = false;
  error = '';

  submit(): void {
    if (this.form.invalid || this.pending) return;
    this.pending = true;
    this.error = '';
    this.auth.register(this.form.getRawValue()).subscribe({
      next: () => { void this.router.navigateByUrl('/'); },
      error: (error: unknown) => {
        this.pending = false;
        this.error = error instanceof HttpErrorResponse && error.status === 409
          ? 'An account with this email already exists.'
          : 'Could not create your account. Please try again.';
      }
    });
  }
}
