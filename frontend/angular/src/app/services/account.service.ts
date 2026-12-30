import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

export interface Account {
  id: string;
  ownerId: string;
  accountNumber: string;
  balance: number;
  status: string;
}

@Injectable({ providedIn: 'root' })
export class AccountService {
  private readonly http = inject(HttpClient);

  list(): Observable<Account[]> {
    return this.http.get<Account[]>('/api/v1/accounts');
  }

  create(ownerId: string, accountNumber: string): Observable<Account> {
    return this.http.post<Account>('/api/v1/accounts', { ownerId, accountNumber });
  }
}
