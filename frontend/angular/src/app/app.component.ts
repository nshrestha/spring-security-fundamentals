import { Component, inject } from '@angular/core';
import { Router, RouterLink, RouterOutlet } from '@angular/router';
import { AuthService } from './services/auth.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterLink, RouterOutlet],
  template: `
    <header class="site-header">
      <nav class="site-nav" aria-label="Main navigation">
        <a routerLink="/" class="brand">
          <span class="brand-mark" aria-hidden="true">
            <svg viewBox="0 0 24 24" fill="none"><path d="M5 16.5 10 6l3.2 6.4L16 8l3 8.5" stroke="currentColor" stroke-width="2.3" stroke-linecap="round" stroke-linejoin="round"/></svg>
          </span>
          <span>Banking<span class="brand-dot">.</span></span>
        </a>
        <div class="nav-links">
        @if (auth.isAuthenticated()) {
          <a routerLink="/" class="nav-link">Dashboard</a>
          <button type="button" class="nav-action" (click)="logout()">Sign out</button>
        } @else {
          <a routerLink="/login" class="nav-link">Sign in</a>
          <a routerLink="/register" class="nav-action">Get started <span aria-hidden="true">↗</span></a>
        }
        </div>
      </nav>
    </header>
    <div role="status" class="demo-banner">
      <span class="demo-dot" aria-hidden="true"></span>
      Development demo · Dashboard banking data and transfers are simulated.
    </div>
    <main class="site-main"><router-outlet /></main>
    <footer class="site-footer"><span>Banking<span class="brand-dot">.</span></span><span>A little more clarity, every day.</span></footer>
  `
})
export class AppComponent {
  readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  logout(): void {
    this.auth.logout().subscribe();
    void this.router.navigateByUrl('/login');
  }
}
