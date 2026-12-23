import type { ButtonHTMLAttributes } from 'react';
import { Link, type LinkProps } from 'react-router';
import styles from './ui.module.css';

type Look = 'primary' | 'accent' | 'quiet' | 'icon';
type Extra = { look?: Look; wide?: boolean };

const classes = (look: Look, wide?: boolean, className?: string) =>
  [styles.button, styles[look], wide && styles.wide, className].filter(Boolean).join(' ');

export function Button({
  look = 'primary',
  wide,
  className,
  type = 'button',
  ...rest
}: ButtonHTMLAttributes<HTMLButtonElement> & Extra) {
  return <button type={type} className={classes(look, wide, className)} {...rest} />;
}

export function ButtonLink({ look = 'primary', wide, className, ...rest }: LinkProps & Extra) {
  return <Link className={classes(look, wide, className as string | undefined)} {...rest} />;
}
