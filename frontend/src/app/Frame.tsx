import { LayoutGrid } from 'lucide-react';
import { Suspense } from 'react';
import { Link, NavLink, Outlet } from 'react-router';
import { usePortfolios } from '@/api/queries';
import { Skeleton } from '@/shared/ui/States';
import { Logo } from './Logo';
import { ThemeButton } from './ThemeButton';
import styles from './app.module.css';

/** What surrounds every page: a side bar with the portfolios on wide screens, a top bar on the rest. */
export function Frame() {
  return (
    <div className={styles.frame}>
      <a className={styles.skip} href="#content">
        Skip to content
      </a>
      <aside className={styles.sidebar}>
        <Link to="/" className={styles.home} aria-label="HexaStock, all portfolios">
          <Logo />
        </Link>
        <PortfolioNav />
        <div className={styles.sidebarFoot}>
          <ThemeButton />
        </div>
      </aside>
      <header className={styles.topbar}>
        <Link to="/" className={styles.home} aria-label="HexaStock, all portfolios">
          <Logo />
        </Link>
        <ThemeButton />
      </header>
      <main id="content" className={styles.main}>
        <Suspense fallback={<Skeleton height={420} />}>
          <Outlet />
        </Suspense>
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
              <span className={styles.navHex} aria-hidden />
              <span className={styles.navName}>{portfolio.ownerName}</span>
            </NavLink>
          </li>
        ))}
      </ul>
    </nav>
  );
}
