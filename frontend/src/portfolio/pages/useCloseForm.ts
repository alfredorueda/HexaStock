import { useEffect, useRef } from 'react';
import { useLocation, useNavigate, useSearchParams } from 'react-router';

/**
 * Closes the form that is open in the address (?do=...).
 *
 * The link that opened it added a step to the history, so closing it takes that step back. An address that somebody
 * typed has no step of ours before it, so there the page only changes the address.
 */
export function useCloseForm() {
  const { key } = useLocation();
  const [, setParams] = useSearchParams();
  const navigate = useNavigate();
  // The browser goes back a moment later. Until then, a second click must not go back again.
  const closing = useRef(false);
  useEffect(() => {
    closing.current = false;
  }, [key]);
  return () => {
    if (closing.current) return;
    closing.current = true;
    if (key === 'default') setParams({}, { replace: true });
    else void navigate(-1);
  };
}
