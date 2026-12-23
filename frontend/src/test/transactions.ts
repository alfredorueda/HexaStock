import type { Transaction, TransactionType } from '@/api/types';

let next = 1;

/** Builds one movement; what a test does not say gets a harmless value. */
export function movement(type: TransactionType, createdAt: string, rest: Partial<Transaction> = {}): Transaction {
  return {
    id: `t${next++}`,
    portfolioId: 'p1',
    type,
    ticker: null,
    quantity: 0,
    unitPrice: null,
    totalAmount: 0,
    profit: 0,
    createdAt,
    ...rest,
  };
}

export const purchase = (at: string, ticker: string, quantity: number, unitPrice: number) =>
  movement('PURCHASE', at, { ticker, quantity, unitPrice, totalAmount: quantity * unitPrice });

export const sale = (at: string, ticker: string, quantity: number, unitPrice: number, profit: number) =>
  movement('SALE', at, { ticker, quantity, unitPrice, totalAmount: quantity * unitPrice, profit });

export const deposit = (at: string, totalAmount: number) => movement('DEPOSIT', at, { totalAmount });
export const withdrawal = (at: string, totalAmount: number) => movement('WITHDRAWAL', at, { totalAmount });
