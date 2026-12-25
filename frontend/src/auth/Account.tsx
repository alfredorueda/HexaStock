import { useMutation } from '@tanstack/react-query';
import { LogOut } from 'lucide-react';
import { usePortfolios } from '@/api/queries';
import type { User } from '@/api/types';
import { ThemeButton } from '@/app/ThemeButton';
import { Button } from '@/shared/ui/Button';
import { ProblemBanner } from '@/shared/ui/States';
import { signOut, useUser } from './session';
import styles from './auth.module.css';

/** To sign out. A failure is forgotten when the server answers again, so that no old error stays on the screen. */
function useLeave() {
  const leave = useMutation({ mutationFn: signOut });
  const { dataUpdatedAt } = usePortfolios();
  return { ...leave, isError: leave.isError && leave.submittedAt > dataUpdatedAt };
}

const initials = (name: string) =>
  name
    .split(/\s+/)
    .slice(0, 2)
    .map((word) => [...word][0]?.toLocaleUpperCase() ?? '')
    .join('');

const Avatar = ({ name }: { name: string }) => (
  <span className={styles.avatar} aria-hidden>
    {initials(name)}
  </span>
);

const Who = ({ user }: { user: User }) => (
  <span className={styles.who}>
    <strong>{user.displayName}</strong>
    <span>{user.email}</span>
  </span>
);

/** The foot of the side bar: who is signed in, the theme and the way out. */
export function AccountBar() {
  const user = useUser();
  const leave = useLeave();
  if (!user) return null;
  return (
    <div className={styles.account}>
      {leave.isError && <ProblemBanner error={leave.error} />}
      <div className={styles.accountRow}>
        <Avatar name={user.displayName} />
        <Who user={user} />
      </div>
      <div className={styles.accountRow}>
        <Button look="quiet" className={styles.out} disabled={leave.isPending} onClick={() => leave.mutate()}>
          <LogOut size={16} aria-hidden />
          Sign out
        </Button>
        <ThemeButton />
      </div>
    </div>
  );
}

/** The same, behind a button, for the top bar of phones and tablets. */
export function AccountMenu() {
  const user = useUser();
  const leave = useLeave();
  if (!user) return null;
  return (
    <>
      <button type="button" className={styles.menuButton} popoverTarget="account-menu">
        <span className="sr-only">Account of {user.displayName}</span>
        <Avatar name={user.displayName} />
      </button>
      <div id="account-menu" popover="auto" className={styles.menu}>
        <Who user={user} />
        {leave.isError && <ProblemBanner error={leave.error} />}
        <Button look="quiet" wide disabled={leave.isPending} onClick={() => leave.mutate()}>
          <LogOut size={16} aria-hidden />
          Sign out
        </Button>
      </div>
    </>
  );
}
