import { type ReactNode, useEffect } from 'react';
import { Navigate, useLocation } from 'react-router';
import { Logo } from '@/app/Logo';
import { unreachable } from '@/api/problem';
import { Failure } from '@/shared/ui/States';
import { RegisterPage } from './RegisterPage';
import { SignInPage } from './SignInPage';
import { resume, useSession } from './session';
import styles from './auth.module.css';

/**
 * Shows the application to a signed-in user and the sign-in page to anybody else.
 *
 * The address does not change when a session ends, so signing in again shows the same page. The key
 * makes React start from nothing for each user: no data of one is ever on the screen of the next.
 */
export function SignedInOnly({ children }: { children: (userId: string) => ReactNode }) {
  const session = useSession();
  const { pathname, search } = useLocation();
  const atTheDoor = pathname === '/register' || pathname === '/sign-in';

  useEffect(() => {
    void resume();
  }, []);

  switch (session.status) {
    case 'checking':
      return (
        <div className={styles.wait} role="status">
          <Logo />
          <span className="sr-only">Opening HexaStock</span>
        </div>
      );
    case 'unreachable':
      return (
        <main className={styles.wait}>
          <Failure error={unreachable()} onRetry={() => void resume()} />
        </main>
      );
    case 'signed-out':
      // Whoever signs in next must not start on an address of the user who left, in this tab or in another one.
      if (session.reason === 'left' && !atTheDoor && pathname + search !== '/') return <Navigate to="/" replace />;
      return pathname === '/register' ? <RegisterPage /> : <SignInPage key={session.reason} />;
    case 'signed-in':
      return atTheDoor ? <Navigate to="/" replace /> : children(session.user.id);
  }
}
