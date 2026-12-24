import { useMutation } from '@tanstack/react-query';
import { Clock } from 'lucide-react';
import { type FormEvent, useState } from 'react';
import { Link } from 'react-router';
import { Button } from '@/shared/ui/Button';
import { Field } from '@/shared/ui/Field';
import { ProblemBanner } from '@/shared/ui/States';
import { AuthScreen } from './AuthScreen';
import { PasswordField } from './PasswordField';
import { looksLikeEmail } from './input';
import { signIn, useSession } from './session';
import styles from './auth.module.css';

export function SignInPage() {
  const session = useSession();
  const [ended] = useState(session.status === 'signed-out' && session.reason === 'ended');
  const [left] = useState(session.status === 'signed-out' && session.reason === 'left');
  const [email, setEmail] = useState((session.status === 'signed-out' && session.email) || '');
  const [password, setPassword] = useState('');
  const [checked, setChecked] = useState(false);
  const enter = useMutation({ mutationFn: () => signIn(email.trim(), password) });

  const emailError =
    checked && !looksLikeEmail(email) ? 'Write your e-mail address, such as name@example.com.' : undefined;
  const passwordError = checked && password === '' ? 'Write your password.' : undefined;

  const submit = (event: FormEvent) => {
    event.preventDefault();
    setChecked(true);
    if (looksLikeEmail(email) && password !== '') enter.mutate();
  };

  return (
    <AuthScreen
      title={ended ? 'Sign in again' : 'Sign in'}
      intro={!ended && !left && 'Continue to your portfolios.'}
      footer={
        <>
          New to HexaStock? <Link to="/register">Create an account</Link>
        </>
      }
    >
      {ended && (
        <div className={styles.notice} role="status">
          <Clock size={18} aria-hidden />
          <p>
            <strong>Your session has ended.</strong> Sign in and you will be back on the same page.
          </p>
        </div>
      )}
      {left && (
        <p className={styles.intro} role="status">
          You have signed out.
        </p>
      )}
      <form className={styles.form} onSubmit={submit} noValidate>
        <Field
          label="E-mail"
          type="email"
          name="email"
          autoComplete="username"
          autoCapitalize="none"
          autoFocus={email === ''}
          value={email}
          onChange={(event) => setEmail(event.target.value)}
          error={emailError}
        />
        <PasswordField
          label="Password"
          name="password"
          autoComplete="current-password"
          autoFocus={email !== ''}
          value={password}
          onChange={(event) => setPassword(event.target.value)}
          error={passwordError}
        />
        {enter.isError && <ProblemBanner error={enter.error} />}
        <Button type="submit" look="accent" wide disabled={enter.isPending}>
          {enter.isPending ? 'Signing in' : 'Sign in'}
        </Button>
      </form>
    </AuthScreen>
  );
}
