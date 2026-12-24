import { LayoutGrid } from 'lucide-react';
import { Suspense } from 'react';
import { Link, NavLink, Outlet, useLocation } from 'react-router';
import { useAutoRefresh, usePortfolios } from '@/api/queries';
import { AccountBar, AccountMenu } from '@/auth/Account';
import { Skeleton } from '@/shared/ui/States';
import { Logo } from './Logo';
import { PageErrors } from './PageErrors';
import { ThemeButton } from './ThemeButton';
import styles from './app.module.css';

/** What surrounds every page: a side bar with the portfolios on wide screens, a top bar on the rest. */
export function Frame() {
  useAutoRefresh();
  const { pathname } = useLocation();
  return (
    <div className={styles.frame}>
      <a className={styles.skip} href="#content">
        Skip to content
      </a>
      <aside className={styles.sidebar}>
        <Link to="/" className={styles.home}>
          <Logo />
          <span className="sr-only">All portfolios</span>
        </Link>
        <PortfolioNav />
        <AccountBar />
      </aside>
      <header className={styles.topbar}>
        <Link to="/" className={styles.home}>
          <Logo />
          <span className="sr-only">All portfolios</span>
        </Link>
        <div className={styles.topActions}>
          <ThemeButton />
          <AccountMenu />
        </div>
      </header>
      <main id="content" className={styles.main}>
        <PageErrors address={pathname}>
          <Suspense fallback={<Skeleton height={420} />}>
            <Outlet />
          </Suspense>
        </PageErrors>
      </main>
    </div>
  );
}

function PortfolioNav() {
  const portfolios = usePortfolios();
  return (
    <nav className={styles.nav} aria-label="Portfolios">
      <NavLink to="/" end>
        <LayoutGrid size={17} aria-hidden />
        All portfolios
      </NavLink>
      <ul>
        {portfolios.data?.map((portfolio) => (
          <li key={portfolio.id}>
            <NavLink to={`/portfolios/${portfolio.id}`}>
              <span className={styles.navDot} aria-hidden />
              <span className={styles.navName}>{portfolio.name}</span>
            </NavLink>
          </li>
        ))}
      </ul>
    </nav>
  );
}
