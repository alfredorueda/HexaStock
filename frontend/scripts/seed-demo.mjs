// Fills two demonstration portfolios using only the public API, in about 50 seconds.
//   npm run seed                              (backend on http://localhost:8081)
//   HEXASTOCK_API=http://host:port npm run seed
//
// It waits between orders on purpose: with the demomarket profile the prices move with the
// clock, so orders sent at different moments get different prices and there are gains and losses.
const BASE = process.env.HEXASTOCK_API ?? 'http://localhost:8081';
const PACE_MS = Number(process.env.SEED_PACE_MS ?? 1500);

async function call(method, path, body) {
  const response = await fetch(BASE + path, {
    method,
    headers: { 'Content-Type': 'application/json' },
    body: body && JSON.stringify(body),
  });
  const text = await response.text();
  if (!response.ok) throw new Error(`${method} ${path} answered ${response.status}: ${text}`);
  return text ? JSON.parse(text) : null;
}

const deposit = (amount) => ['deposits', { amount }];
const withdraw = (amount) => ['withdrawals', { amount }];
const buy = (ticker, quantity) => ['purchases', { ticker, quantity }];
const sell = (ticker, quantity) => ['sales', { ticker, quantity }];

const PORTFOLIOS = [
  {
    name: 'Long-term savings',
    steps: [
      deposit(20000),
      buy('AAPL', 20),
      buy('MSFT', 10),
      buy('KO', 40),
      deposit(4000),
      buy('NVDA', 30),
      buy('MCD', 12),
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
      sell('MCD', 5),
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
      buy('MCD', 8),
      sell('KO', 10),
      buy('AMZN', 5),
    ],
  },
  {
    name: 'Weekend trades',
    steps: [
      deposit(6000),
      buy('TSLA', 9),
      buy('F', 200),
      sell('TSLA', 4),
      deposit(1500),
      buy('META', 4),
      sell('F', 120),
      sell('META', 2),
      withdraw(800),
      buy('NVDA', 10),
    ],
  },
];

const pause = (ms) => new Promise((resolve) => setTimeout(resolve, ms));

async function fill({ name, steps }, totalMs) {
  const { id } = await call('POST', '/api/portfolios', { ownerName: name });
  for (const [resource, body] of steps) {
    await call('POST', `/api/portfolios/${id}/${resource}`, body);
    await pause(totalMs / steps.length);
  }
  console.log(`${name}: ${steps.length} movements  ${id}`);
}

const duration = PACE_MS * Math.max(...PORTFOLIOS.map((p) => p.steps.length));
console.log(`Filling ${PORTFOLIOS.length} portfolios. This takes about ${Math.round(duration / 1000)} seconds.`);
await Promise.all(PORTFOLIOS.map((portfolio) => fill(portfolio, duration)));
