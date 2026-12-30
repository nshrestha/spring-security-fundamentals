import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

export interface Transaction {
  id: string;
  sourceAccountId: string;
  destinationAccountId: string;
  amount: number;
  status: string;
}

export interface TransferRequest {
  sourceAccountId: string;
  destinationAccountId: string;
  amount: number;
  idempotencyKey: string;
}

@Injectable({ providedIn: 'root' })
export class TransactionService {
  private readonly http = inject(HttpClient);

  list(): Observable<Transaction[]> {
    return this.http.get<Transaction[]>('/api/v1/transactions');
  }

  transfer(request: TransferRequest): Observable<Transaction> {
    return this.http.post<Transaction>('/api/v1/transactions/transfer', request);
  }
}
