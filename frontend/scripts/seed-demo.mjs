// Creates a demonstration user with two portfolios using only the public API.
//   npm run seed                              (backend on http://localhost:8081)
//   HEXASTOCK_API=http://host:port npm run seed
//
// All the orders are sent now, one after another, so there are hardly any gains yet: "npm run demo" also runs
// demo-history.mjs, which spreads them over the last twelve months.
import { DEMO, asDemoUser } from './demo-user.mjs';

const call = await asDemoUser();

const deposit = (amount) => ['deposits', { amount }];
const withdraw = (amount) => ['withdrawals', { amount }];
const buy = (ticker, quantity) => ['purchases', { ticker, quantity }];
const sell = (ticker, quantity) => ['sales', { ticker, quantity }];

// The prices of the demonstration grow from year to year. The first deposits leave room for that.
const PORTFOLIOS = [
  {
    name: 'Long-term savings',
    steps: [
      deposit(28000),
      buy('AAPL', 20),
      buy('MSFT', 10),
      buy('KO', 40),
      deposit(4000),
      buy('NVDA', 30),
      buy('ADBE', 12),
      sell('AAPL', 5),
      deposit(4000),
      buy('AMZN', 18),
      sell('NVDA', 10),
      buy('KO', 25),
      sell('MSFT', 4),
      deposit(3000),
      buy('GOOGL', 14),
      sell('KO', 30),
      withdraw(1500),
      buy('NVDA', 15),
      sell('ADBE', 5),
      sell('AMZN', 6),
      deposit(3000),
      buy('AAPL', 10),
      buy('TSLA', 8),
      sell('NVDA', 12),
      sell('TSLA', 8),
      deposit(2500),
      buy('MSFT', 5),
      sell('GOOGL', 4),
      withdraw(2000),
      sell('AAPL', 6),
      deposit(2500),
      buy('ADBE', 8),
      sell('KO', 10),
      buy('AMZN', 5),
    ],
  },
  {
    name: 'Short-term trades',
    steps: [
      deposit(8000),
      buy('TSLA', 9),
      buy('F', 200),
      sell('TSLA', 4),
      deposit(1500),
      buy('META', 4),
      sell('F', 100),
      sell('META', 2),
      withdraw(800),
      buy('NVDA', 10),
    ],
  },
];

async function fill({ name, steps }) {
  const { id } = await call('POST', '/api/portfolios', { name });
  for (const [resource, body] of steps) await call('POST', `/api/portfolios/${id}/${resource}`, body);
  console.log(`${name}: ${steps.length} movements`);
}

await Promise.all(PORTFOLIOS.map(fill));
console.log(`Sign in as ${DEMO.email} with the password ${DEMO.password}`);
