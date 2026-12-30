import { HttpErrorResponse, HttpInterceptorFn, HttpRequest } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, switchMap, throwError } from 'rxjs';
import { AuthService } from './auth.service';

const AUTH_API_PREFIX = '/api/v1/auth/';

/** Attaches the bearer token and retries a 401 once after a shared refresh. Auth endpoints are never intercepted. */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  if (req.url.startsWith(AUTH_API_PREFIX)) {
    return next(req);
  }
  const auth = inject(AuthService);
  const token = auth.accessToken();
  const outgoing = token ? withBearer(req, token) : req;

  return next(outgoing).pipe(
    catchError(error => {
      if (!(error instanceof HttpErrorResponse) || error.status !== 401 || !auth.hasRefreshToken()) {
        return throwError(() => error);
      }
      return auth.refresh().pipe(
        switchMap(accessToken => next(withBearer(req, accessToken)))
      );
    })
  );
};

function withBearer(req: HttpRequest<unknown>, token: string): HttpRequest<unknown> {
  return req.clone({ setHeaders: { Authorization: `Bearer ${token}` } });
}
