import { CurrencyPipe } from '@angular/common';
import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';

interface DemoAccount {
  id: number;
  name: string;
  balanceCents: number;
}

interface DemoTransaction {
  id: number;
  description: string;
  amountCents: number;
  date: string;
}

@Component({
  standalone: true,
  imports: [CurrencyPipe, ReactiveFormsModule],
  template: `
    <div class="dashboard space-y-6">
      <header class="dashboard-heading">
        <div>
          <p class="eyebrow"><span class="eyebrow-dot"></span> YOUR OVERVIEW</p>
          <h1>Money, in perspective<span class="brand-dot">.</span></h1>
          <p class="dashboard-subtitle">A little clarity for your everyday finances.</p>
        </div>
        <button type="button" class="secondary-button" (click)="resetDemo()"><span aria-hidden="true">↻</span> Reset demo</button>
      </header>

      <div role="status" class="dashboard-notice">
        <span class="notice-icon" aria-hidden="true">✦</span>
        <p><strong>A space to explore.</strong> This is sample data; transfers are simulated and no real money moves. Changes reset when you leave or reload.</p>
      </div>

      <section aria-label="Account summary" class="summary-grid">
        <article class="balance-card">
          <div class="balance-card-top"><span>TOTAL SAMPLE BALANCE</span><span class="balance-sparkle" aria-hidden="true">✳</span></div>
          <p class="balance-amount">{{ totalBalanceCents / 100 | currency:'USD' }}</p>
          <div class="balance-card-bottom"><span><span class="balance-dot"></span> Across your demo accounts</span><span>USD</span></div>
        </article>
        <article class="summary-card">
          <div class="summary-card-top"><span>Demo accounts</span><span class="summary-icon summary-icon-mint" aria-hidden="true">▦</span></div>
          <p class="summary-number">{{ accounts.length }}</p>
          <p class="summary-caption">Ready to explore <span aria-hidden="true">↗</span></p>
        </article>
        <article class="summary-card">
          <div class="summary-card-top"><span>Recent activity</span><span class="summary-icon summary-icon-peach" aria-hidden="true">↗</span></div>
          <p class="summary-number">{{ transactions.length }}</p>
          <p class="summary-caption">Sample transactions</p>
        </article>
      </section>

      <div class="dashboard-grid">
        <div class="dashboard-column">
          <section aria-labelledby="accounts-heading" class="content-card">
            <div class="content-card-heading">
              <div><p class="section-kicker">THE BIG PICTURE</p><h2 id="accounts-heading">Your accounts</h2>
              <p>These balances are fictional.</p></div><span class="section-badge">DEMO</span>
            </div>
            <ul class="account-list">
              @for (account of accounts; track account.id) {
                <li class="account-row">
                  <div class="account-details">
                    <span aria-hidden="true" class="account-icon">{{ account.name.charAt(0).toUpperCase() }}</span>
                    <div>
                      <p class="row-title">{{ account.name }}</p>
                      <p class="row-caption">Demo account</p>
                    </div>
                  </div>
                  <span class="row-amount">{{ account.balanceCents / 100 | currency:'USD' }}</span>
                </li>
              }
            </ul>
            <form class="add-account-form" [formGroup]="accountForm" (ngSubmit)="createAccount()">
              <label for="account-name">Add a demo account</label>
              <div class="add-account-controls">
                <input id="account-name" class="text-input" formControlName="name" maxlength="40" placeholder="Give it a name">
                <button type="submit" class="small-button"><span aria-hidden="true">＋</span> Add account</button>
              </div>
              @if (accountMessage) {
                <p role="status" class="mt-2 text-sm" [class.text-red-700]="accountError" [class.text-emerald-700]="!accountError">{{ accountMessage }}</p>
              }
            </form>
          </section>

          <section aria-labelledby="activity-heading" class="content-card">
            <div class="content-card-heading">
              <div><p class="section-kicker">THE LATEST</p><h2 id="activity-heading">Recent activity</h2>
              <p>Sample and simulated transactions</p></div><span class="section-badge">DEMO</span>
            </div>
            <ul class="account-list">
              @for (transaction of transactions; track transaction.id) {
                <li class="account-row">
                  <div class="account-details">
                    <span class="activity-icon" aria-hidden="true">↗</span>
                    <div><p class="row-title">{{ transaction.description }}</p>
                    <p class="row-caption">{{ transaction.date }} · Demo</p></div>
                  </div>
                  <span class="row-amount">{{ transaction.amountCents / 100 | currency:'USD' }}</span>
                </li>
              }
            </ul>
          </section>
        </div>

        <section aria-labelledby="transfer-heading" class="content-card transfer-card">
          <div class="transfer-icon" aria-hidden="true">↗</div>
          <p class="section-kicker">MOVE SAMPLE FUNDS</p>
          <h2 id="transfer-heading">Simulate a transfer</h2>
          <p class="transfer-intro">Try moving fictional funds between demo accounts.</p>
          <form class="transfer-form" [formGroup]="transferForm" (ngSubmit)="transfer()">
            <label class="field">From
              <select formControlName="sourceId">
                <option value="">Select an account</option>
                @for (account of accounts; track account.id) { <option [value]="account.id">{{ account.name }}</option> }
              </select>
            </label>
            <label class="field">To
              <select formControlName="destinationId">
                <option value="">Select an account</option>
                @for (account of accounts; track account.id) { <option [value]="account.id">{{ account.name }}</option> }
              </select>
            </label>
            <label class="field">Amount (USD)
              <input type="text" inputmode="decimal" autocomplete="off" formControlName="amount" placeholder="0.00">
            </label>
            @if (transferMessage) {
              <p role="status" class="rounded-lg p-3 text-sm" [class.bg-red-50]="transferError" [class.text-red-700]="transferError"
                 [class.bg-emerald-50]="!transferError" [class.text-emerald-700]="!transferError">{{ transferMessage }}</p>
            }
            <button type="submit" class="primary-button"><span>Simulate transfer</span><span aria-hidden="true">→</span></button>
          </form>
        </section>
      </div>
    </div>
  `
})
export class DashboardComponent {
  private readonly fb = inject(FormBuilder);
  private nextAccountId = 3;
  private nextTransactionId = 3;

  accounts: DemoAccount[] = this.initialAccounts();
  transactions: DemoTransaction[] = this.initialTransactions();
  accountMessage = '';
  accountError = false;
  transferMessage = '';
  transferError = false;

  readonly accountForm = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(40)]]
  });
  readonly transferForm = this.fb.nonNullable.group({
    sourceId: ['', Validators.required],
    destinationId: ['', Validators.required],
    amount: ['', Validators.required]
  });

  get totalBalanceCents(): number {
    return this.accounts.reduce((total, account) => total + account.balanceCents, 0);
  }

  createAccount(): void {
    const name = this.accountForm.controls.name.value.trim();
    this.accountError = true;
    if (!name || this.accountForm.invalid) {
      this.accountMessage = 'Enter an account name of up to 40 characters.';
      return;
    }
    if (this.accounts.some(account => account.name.toLowerCase() === name.toLowerCase())) {
      this.accountMessage = 'A demo account with that name already exists.';
      return;
    }
    this.accounts = [...this.accounts, { id: this.nextAccountId++, name, balanceCents: 0 }];
    this.accountForm.reset();
    this.accountError = false;
    this.accountMessage = 'Demo account added with a $0.00 balance.';
  }

  transfer(): void {
    const { sourceId, destinationId, amount } = this.transferForm.getRawValue();
    const source = this.accounts.find(account => String(account.id) === sourceId);
    const destination = this.accounts.find(account => String(account.id) === destinationId);
    const match = /^(0|[1-9]\d*)(?:\.(\d{1,2}))?$/.exec(amount.trim());
    this.transferError = true;
    if (!source || !destination) {
      this.transferMessage = 'Select both demo accounts.';
      return;
    }
    if (source.id === destination.id) {
      this.transferMessage = 'Choose two different demo accounts.';
      return;
    }
    if (!match) {
      this.transferMessage = 'Enter an amount with at most two decimal places.';
      return;
    }
    const cents = Number(match[1]) * 100 + Number((match[2] ?? '').padEnd(2, '0'));
    if (!Number.isSafeInteger(cents) || cents <= 0) {
      this.transferMessage = 'Enter an amount greater than zero.';
      return;
    }
    if (cents > source.balanceCents) {
      this.transferMessage = 'Insufficient demo funds in the selected account.';
      return;
    }
    this.accounts = this.accounts.map(account => {
      if (account.id === source.id) return { ...account, balanceCents: account.balanceCents - cents };
      if (account.id === destination.id) return { ...account, balanceCents: account.balanceCents + cents };
      return account;
    });
    this.transactions = [{
      id: this.nextTransactionId++,
      description: `${source.name} → ${destination.name}`,
      amountCents: cents,
      date: 'Just now'
    }, ...this.transactions];
    this.transferForm.reset();
    this.transferError = false;
    this.transferMessage = 'Simulated transfer complete. No real money was moved.';
  }

  resetDemo(): void {
    this.accounts = this.initialAccounts();
    this.transactions = this.initialTransactions();
    this.nextAccountId = 3;
    this.nextTransactionId = 3;
    this.accountForm.reset();
    this.transferForm.reset();
    this.accountMessage = '';
    this.transferMessage = '';
  }

  private initialAccounts(): DemoAccount[] {
    return [
      { id: 1, name: 'Everyday checking', balanceCents: 428650 },
      { id: 2, name: 'Savings', balanceCents: 825000 }
    ];
  }

  private initialTransactions(): DemoTransaction[] {
    return [
      { id: 1, description: 'Sample deposit', amountCents: 125000, date: 'Sample' },
      { id: 2, description: 'Sample transfer', amountCents: 25000, date: 'Sample' }
    ];
  }
}
