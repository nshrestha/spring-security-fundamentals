import { HttpClient } from '@angular/common/http';
import { computed, inject, Injectable, signal } from '@angular/core';
import { catchError, finalize, map, Observable, of, shareReplay, throwError } from 'rxjs';

export interface Credentials {
  email: string;
  password: string;
}

interface TokenResponse {
  accessToken: string;
  refreshToken: string;
}

const REFRESH_TOKEN_KEY = 'banking.refreshToken';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly token = signal<string | null>(null);
  private refreshInFlight$: Observable<string> | null = null;
  readonly isAuthenticated = computed(() => this.token() !== null);
  readonly accessToken = this.token.asReadonly();

  login(credentials: Credentials): Observable<void> {
    return this.http.post<TokenResponse>('/api/v1/auth/login', credentials)
      .pipe(map(tokens => this.accept(tokens)));
  }

  register(credentials: Credentials): Observable<void> {
    return this.http.post<TokenResponse>('/api/v1/auth/register', credentials)
      .pipe(map(tokens => this.accept(tokens)));
  }

  /** Concurrent callers share one refresh request, so rotation never races itself. */
  refresh(): Observable<string> {
    this.refreshInFlight$ ??= this.requestRefresh().pipe(
      finalize(() => this.refreshInFlight$ = null),
      shareReplay(1)
    );
    return this.refreshInFlight$;
  }

  hasRefreshToken(): boolean {
    return sessionStorage.getItem(REFRESH_TOKEN_KEY) !== null;
  }

  /** Restores the session after a page reload, when only the refresh token survives in sessionStorage. */
  async restoreSession(): Promise<boolean> {
    if (this.isAuthenticated()) {
      return true;
    }
    if (!this.hasRefreshToken()) {
      return false;
    }
    try {
      await new Promise<string>((resolve, reject) =>
        this.refresh().subscribe({ next: resolve, error: reject }));
      return true;
    } catch {
      return false;
    }
  }

  /** Clears local state first so the session ends even if the server call fails. */
  logout(): Observable<void> {
    const refreshToken = sessionStorage.getItem(REFRESH_TOKEN_KEY);
    this.clear();
    if (!refreshToken) {
      return of(undefined);
    }
    return this.http.post<void>('/api/v1/auth/logout', { refreshToken })
      .pipe(map(() => undefined), catchError(() => of(undefined)));
  }

  clear(): void {
    this.token.set(null);
    sessionStorage.removeItem(REFRESH_TOKEN_KEY);
  }

  private requestRefresh(): Observable<string> {
    const refreshToken = sessionStorage.getItem(REFRESH_TOKEN_KEY);
    if (!refreshToken) {
      return throwError(() => new Error('No refresh token available'));
    }
    return this.http.post<TokenResponse>('/api/v1/auth/refresh', { refreshToken }).pipe(
      map(tokens => {
        this.accept(tokens);
        return tokens.accessToken;
      }),
      catchError(error => {
        this.clear();
        return throwError(() => error);
      })
    );
  }

  private accept(tokens: TokenResponse): void {
    if (typeof tokens?.accessToken !== 'string' || !tokens.accessToken
      || typeof tokens.refreshToken !== 'string' || !tokens.refreshToken) {
      throw new Error('Invalid authentication response');
    }
    this.token.set(tokens.accessToken);
    sessionStorage.setItem(REFRESH_TOKEN_KEY, tokens.refreshToken);
  }
}
