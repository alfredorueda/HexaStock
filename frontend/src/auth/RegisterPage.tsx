import { useMutation } from '@tanstack/react-query';
import { type FormEvent, useState } from 'react';
import { Link } from 'react-router';
import { Button } from '@/shared/ui/Button';
import { Field } from '@/shared/ui/Field';
import { ProblemBanner } from '@/shared/ui/States';
import { AuthScreen } from './AuthScreen';
import { PasswordField } from './PasswordField';
import { MIN_PASSWORD, looksLikeEmail } from './input';
import { register } from './session';
import styles from './auth.module.css';

export function RegisterPage() {
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [checked, setChecked] = useState(false);
  const create = useMutation({ mutationFn: () => register(name.trim(), email.trim(), password) });

  const errors = {
    name: name.trim() === '' ? 'Write the name you want to see here.' : undefined,
    email: looksLikeEmail(email) ? undefined : 'Write an e-mail address, such as name@example.com.',
    password: password.length < MIN_PASSWORD ? `Use at least ${MIN_PASSWORD} characters.` : undefined,
  };

  const submit = (event: FormEvent) => {
    event.preventDefault();
    setChecked(true);
    if (!errors.name && !errors.email && !errors.password) create.mutate();
  };

  return (
    <AuthScreen
      title="Create your account"
      intro="Only you will see your portfolios."
      footer={
        <>
          Already have an account? <Link to="/sign-in">Sign in</Link>
        </>
      }
    >
      <form className={styles.form} onSubmit={submit} noValidate>
        <Field
          label="Your name"
          name="name"
          autoComplete="name"
          maxLength={60}
          autoFocus
          value={name}
          onChange={(event) => setName(event.target.value)}
          error={checked ? errors.name : undefined}
        />
        <Field
          label="E-mail"
          type="email"
          name="email"
          autoComplete="username"
          autoCapitalize="none"
          value={email}
          onChange={(event) => setEmail(event.target.value)}
          error={checked ? errors.email : undefined}
        />
        <PasswordField
          label="Password"
          name="password"
          autoComplete="new-password"
          value={password}
          onChange={(event) => setPassword(event.target.value)}
          hint={`At least ${MIN_PASSWORD} characters. A few words work well.`}
          error={checked ? errors.password : undefined}
        />
        {create.isError && <ProblemBanner error={create.error} />}
        <Button type="submit" look="accent" wide disabled={create.isPending}>
          {create.isPending ? 'Creating your account' : 'Create account'}
        </Button>
      </form>
    </AuthScreen>
  );
}
