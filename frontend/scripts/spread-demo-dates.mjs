// OPTIONAL, for demonstrations only. Spreads the movements of the demo over the last twelve months.
//
// The API dates every movement "now", as it should, so a fresh demo has its whole history in one
// minute and the monthly charts show a single bar. This script reads the movements through the API
// and rewrites their dates in the disposable MySQL database. Amounts, prices and order stay as they are.
//
//   npm run seed:dates              rewrite them in the "mysql" service of docker-compose.yml
//   npm run seed:dates -- --print   only print the SQL
import { spawnSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';

const BASE = process.env.HEXASTOCK_API ?? 'http://localhost:8081';
const DAY = 86_400_000;
const SPAN_DAYS = 355;

const get = async (path) => {
  const response = await fetch(BASE + path);
  if (!response.ok) throw new Error(`GET ${path} answered ${response.status}`);
  return response.json();
};

const two = (n) => String(n).padStart(2, '0');
const sqlDate = (date) =>
  `${date.getFullYear()}-${two(date.getMonth() + 1)}-${two(date.getDate())} ` +
  `${two(date.getHours())}:${two(date.getMinutes())}:00`;
const isId = (id) => /^[0-9a-f-]{36}$/.test(id);

function spread(transactions) {
  const ordered = [...transactions].sort((a, b) => a.createdAt.localeCompare(b.createdAt));
  const first = Date.parse(ordered[0].createdAt);
  const length = Date.parse(ordered.at(-1).createdAt) - first || 1;
  const latestMinute = new Map();
  return ordered.map((t, i) => {
    const daysAgo = Math.round(SPAN_DAYS * (1 - (Date.parse(t.createdAt) - first) / length)) + 1;
    // Some time between 9:35 and 15:35, always after the previous movement of the same day.
    const minute = Math.max(575 + ((i * 97) % 360), (latestMinute.get(daysAgo) ?? 0) + 11);
    latestMinute.set(daysAgo, minute);
    const date = new Date(Date.now() - daysAgo * DAY);
    date.setHours(0, minute, 0, 0);
    return { id: t.id, date };
  });
}

const lines = [];
for (const portfolio of await get('/api/portfolios')) {
  const transactions = await get(`/api/portfolios/${portfolio.id}/transactions`);
  if (transactions.length === 0 || !isId(portfolio.id)) continue;
  const dated = spread(transactions).filter((t) => isId(t.id));
  lines.push(`UPDATE portfolio SET created_at = '${sqlDate(dated[0].date)}' WHERE id = '${portfolio.id}';`);
  for (const t of dated) {
    lines.push(`UPDATE portfolio_transaction SET created_at = '${sqlDate(t.date)}' WHERE id = '${t.id}';`);
  }
}
const sql = lines.join('\n');

if (process.argv.includes('--print')) {
  console.log(sql);
} else {
  const root = fileURLToPath(new URL('../..', import.meta.url));
  const args = ['compose', 'exec', '-T', 'mysql', 'sh', '-c', 'exec mysql -uroot -p"$MYSQL_ROOT_PASSWORD" hexaStock'];
  const { status } = spawnSync('docker', args, { cwd: root, input: sql, stdio: ['pipe', 'inherit', 'inherit'] });
  if (status !== 0) throw new Error('The dates were not changed. Is the mysql service running?');
  console.log(`Spread ${lines.length} dates over the last twelve months.`);
}
