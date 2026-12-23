import type { components } from './schema';

type Schemas = components['schemas'];

/**
 * The OpenAPI document does not say which fields of a response are always present, so the
 * generated types mark all of them as optional. The server does send every field; the ones
 * that can really be null are listed by hand below.
 */
type Sent<T> = { [K in keyof T]-?: NonNullable<T[K]> };

export type User = Sent<Schemas['UserDTO']>;
export type SignedIn = Omit<Sent<Schemas['SignedInDTO']>, 'user'> & { user: User };
export type Portfolio = Sent<Schemas['PortfolioResponseDTO']>;
export type CreatedPortfolio = Sent<Schemas['CreatePortfolioResponseDTO']>;
export type Holding = Sent<Schemas['HoldingDTO']>;
export type ClosingValue = Sent<Schemas['ClosingValueDTO']>;
export type ClosingPrice = Sent<Schemas['ClosingPriceDTO']>;
export type Quote = Sent<Schemas['StockPriceDTO']>;
export type SaleReceipt = Sent<Schemas['SaleResponseDTO']>;

export type TransactionType = 'DEPOSIT' | 'WITHDRAWAL' | 'PURCHASE' | 'SALE';

/** Deposits and withdrawals have no ticker and no unit price. */
export type Transaction = Omit<Sent<Schemas['TransactionDTO']>, 'type' | 'ticker' | 'unitPrice'> & {
  type: TransactionType;
  ticker: string | null;
  unitPrice: number | null;
};

/** RFC 7807 Problem Details, the error format of the whole API. */
export type Problem = { title: string; detail: string; status: number };
