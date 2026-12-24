// For demonstrations only. Gives the demonstration user a past: spreads the movements over the last twelve months
// and puts on every order the closing price of its new day, as if it had been sent then.
//
// The API dates every movement "now", as it should, so a fresh demo has its whole history in one second. This script
// reads the movements through the API and rewrites them in the disposable MySQL database: dates, prices, the profit of
// each sale and the cash. Which shares were bought and sold, and in which order, stays as it is.
//
//   npm run seed:history              rewrite them in the "mysql" service of docker-compose.yml
//   npm run seed:history -- --print   only print the SQL
import { spawnSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';
import { asDemoUser } from './demo-user.mjs';

const SPAN_DAYS = 355;

const call = await asDemoUser();
const get = (path) => call('GET', path);

const two = (n) => String(n).padStart(2, '0');
const sqlDay = (date) => `${date.getFullYear()}-${two(date.getMonth() + 1)}-${two(date.getDate())}`;
const sqlDate = (date) => `${sqlDay(date)} ${two(date.getHours())}:${two(date.getMinutes())}:00`;
const isId = (id) => /^[0-9a-f-]{36}$/.test(id);
const dollars = (cents) => (cents / 100).toFixed(2);

/** One weekday for each movement, about evenly apart, from a year ago to yesterday. Same day: ten minutes later. */
function days(count) {
  const daysAgo = Array.from({ length: count }, (_, i) => {
    const even = SPAN_DAYS * (1 - i / Math.max(count - 1, 1));
    return Math.max(1, Math.round(even) + ((i * 5) % 7) - 3);
  }).sort((a, b) => b - a);
  let previous = 0;
  return daysAgo.map((ago, i) => {
    const date = new Date();
    date.setDate(date.getDate() - ago);
    while (date.getDay() % 6 === 0) date.setDate(date.getDate() - 1);
    date.setHours(9, 35 + ((i * 97) % 360), 0, 0);
    if (date.getTime() <= previous) date.setTime(previous + 600_000);
    previous = date.getTime();
    return date;
  });
}

const closes = new Map();
/** The closing price of a day, in cents. Prices are asked for once per stock. */
async function closeOn(ticker, date) {
  if (!closes.has(ticker)) {
    const from = new Date();
    from.setDate(from.getDate() - SPAN_DAYS - 10);
    const prices = await get(`/api/stocks/${ticker}/closing-prices?from=${sqlDay(from)}&to=${sqlDay(new Date())}`);
    closes.set(
      ticker,
      prices.map((close) => ({ day: close.date, cents: Math.round(close.price * 100) })),
    );
  }
  return closes.get(ticker).findLast((close) => close.day <= sqlDay(date)).cents;
}

/** Takes shares from the oldest lots first, as the application does, and returns what they had cost. */
function takeFrom(lots, quantity) {
  let cost = 0;
  for (let left = quantity; left > 0;) {
    const taken = Math.min(left, lots[0].shares);
    cost += taken * lots[0].cents;
    left -= taken;
    lots[0].shares -= taken;
    if (lots[0].shares === 0) lots.shift();
  }
  return cost;
}

/** The SQL that gives one portfolio its past. */
async function rewrite(portfolio, transactions) {
  const ordered = [...transactions].sort((a, b) => a.createdAt.localeCompare(b.createdAt));
  const dates = days(ordered.length);
  const lots = new Map(ordered.map((t) => [t.ticker, []]));
  const lines = [];
  let cash = 0;
  for (const [i, t] of ordered.entries()) {
    const changes = [`created_at = '${sqlDate(dates[i])}'`];
    if (t.ticker) {
      const cents = await closeOn(t.ticker, dates[i]);
      const total = cents * t.quantity;
      cash += t.type === 'SALE' ? total : -total;
      changes.push(`unit_price = ${dollars(cents)}`, `total_amount = ${dollars(total)}`);
      if (t.type === 'SALE') changes.push(`profit = ${dollars(total - takeFrom(lots.get(t.ticker), t.quantity))}`);
      else lots.get(t.ticker).push({ shares: t.quantity, cents });
    } else {
      cash += Math.round(t.totalAmount * 100) * (t.type === 'DEPOSIT' ? 1 : -1);
    }
    if (cash < 0) throw new Error(`${portfolio.name} could not have paid for movement ${i + 1}, ${t.type} ${t.ticker}`);
    lines.push(`UPDATE portfolio_transaction SET ${changes.join(', ')} WHERE id = '${t.id}';`);
  }
  lines.push(
    `UPDATE portfolio SET created_at = '${sqlDate(dates[0])}', balance = ${dollars(cash)} WHERE id = '${portfolio.id}';`,
    // The lots that are left are the latest purchases, because the oldest are sold first.
    `UPDATE lot
       JOIN (SELECT l.id, h.ticker, ROW_NUMBER() OVER (PARTITION BY h.id ORDER BY l.purchased_at DESC) AS place
               FROM lot l JOIN holding h ON h.id = l.holding_id WHERE h.portfolio_id = '${portfolio.id}') AS held
         ON held.id = lot.id
       JOIN (SELECT ticker, unit_price, created_at, ROW_NUMBER() OVER (PARTITION BY ticker ORDER BY created_at DESC) AS place
               FROM portfolio_transaction WHERE portfolio_id = '${portfolio.id}' AND type = 'PURCHASE') AS bought
         ON bought.ticker = held.ticker AND bought.place = held.place
        SET lot.unit_price = bought.unit_price, lot.purchased_at = bought.created_at;`,
  );
  return lines;
}

const lines = [];
for (const portfolio of await get('/api/portfolios')) {
  const transactions = await get(`/api/portfolios/${portfolio.id}/transactions`);
  if (transactions.length === 0) continue;
  if (![portfolio, ...transactions].every(({ id }) => isId(id))) throw new Error('Unexpected id');
  lines.push(...(await rewrite(portfolio, transactions)));
}
const sql = ['START TRANSACTION;', ...lines, 'COMMIT;'].join('\n');

if (process.argv.includes('--print')) {
  console.log(sql);
} else {
  const root = fileURLToPath(new URL('../..', import.meta.url));
  const args = [
    'compose',
    'exec',
    '-T',
    'mysql',
    'sh',
    '-c',
    'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysql -uroot hexaStock',
  ];
  const { status } = spawnSync('docker', args, { cwd: root, input: sql, stdio: ['pipe', 'inherit', 'inherit'] });
  if (status !== 0) throw new Error('The history was not changed. Is the mysql service running?');
  console.log('The movements now cover the last twelve months.');
}
