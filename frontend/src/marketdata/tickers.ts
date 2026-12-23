/** Suggestions for the order form. Any other ticker of one to five letters works as well. */
export const SUGGESTED: { ticker: string; name: string }[] = [
  { ticker: 'AAPL', name: 'Apple' },
  { ticker: 'AMZN', name: 'Amazon' },
  { ticker: 'F', name: 'Ford' },
  { ticker: 'GOOGL', name: 'Alphabet' },
  { ticker: 'KO', name: 'Coca-Cola' },
  { ticker: 'MCD', name: 'McDonald’s' },
  { ticker: 'META', name: 'Meta Platforms' },
  { ticker: 'MSFT', name: 'Microsoft' },
  { ticker: 'NVDA', name: 'Nvidia' },
  { ticker: 'TSLA', name: 'Tesla' },
];

const NAMES = new Map(SUGGESTED.map(({ ticker, name }) => [ticker, name]));

export const companyName = (ticker: string) => NAMES.get(ticker) ?? '';

export const isTicker = (text: string) => /^[A-Z]{1,5}$/.test(text);
