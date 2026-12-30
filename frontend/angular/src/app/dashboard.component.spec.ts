import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { DashboardComponent } from './dashboard.component';

describe('DashboardComponent demo', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [DashboardComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()]
    }).compileComponents();
  });

  afterEach(() => {
    TestBed.inject(HttpTestingController).verify();
  });

  it('simulates a transfer without contacting banking APIs', () => {
    const fixture = TestBed.createComponent(DashboardComponent);
    const component = fixture.componentInstance;
    fixture.detectChanges();
    const originalTotal = component.totalBalanceCents;
    component.transferForm.setValue({ sourceId: '1', destinationId: '2', amount: '12.34' });
    component.transfer();
    fixture.detectChanges();

    expect(component.accounts.map(account => account.balanceCents)).toEqual([427416, 826234]);
    expect(component.totalBalanceCents).toBe(originalTotal);
    expect(component.transactions[0].description).toBe('Everyday checking → Savings');
    expect(fixture.nativeElement.textContent).toContain('No real money was moved');
    TestBed.inject(HttpTestingController).expectNone(request => request.url.startsWith('/api/'));
  });

  it('rejects invalid transfers without changing balances or activity', () => {
    const component = TestBed.createComponent(DashboardComponent).componentInstance;
    for (const [sourceId, destinationId, amount] of [
      ['1', '1', '10'],
      ['1', '2', '1.001'],
      ['1', '2', '0'],
      ['1', '2', '10000'],
      ['1', '99', '10']
    ]) {
      component.transferForm.setValue({ sourceId, destinationId, amount });
      component.transfer();
      expect(component.transferError).toBe(true);
      expect(component.accounts.map(account => account.balanceCents)).toEqual([428650, 825000]);
      expect(component.transactions).toHaveLength(2);
    }
  });

  it('creates a uniquely named demo account and rejects blank or duplicate names', () => {
    const component = TestBed.createComponent(DashboardComponent).componentInstance;
    for (const name of ['  ', ' savings ']) {
      component.accountForm.setValue({ name });
      component.createAccount();
      expect(component.accountError).toBe(true);
      expect(component.accounts).toHaveLength(2);
    }
    component.accountForm.setValue({ name: ' Travel ' });
    component.createAccount();
    expect(component.accounts[2]).toMatchObject({ name: 'Travel', balanceCents: 0 });
    expect(component.accountError).toBe(false);
  });

  it('resets the demo after changes', () => {
    const component = TestBed.createComponent(DashboardComponent).componentInstance;
    component.accountForm.setValue({ name: 'Travel' });
    component.createAccount();
    component.transferForm.setValue({ sourceId: '1', destinationId: '2', amount: '1' });
    component.transfer();
    component.resetDemo();

    expect(component.accounts.map(account => account.balanceCents)).toEqual([428650, 825000]);
    expect(component.transactions).toHaveLength(2);
    expect(component.accountMessage).toBe('');
    expect(component.transferMessage).toBe('');
  });
});
