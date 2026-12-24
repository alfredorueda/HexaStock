import { Monitor, Moon, Sun } from 'lucide-react';
import { Button } from '@/shared/ui/Button';
import { type Theme, setTheme, useTheme } from '@/shared/ui/theme';

const NEXT: Record<Theme, Theme> = { system: 'light', light: 'dark', dark: 'system' };
const ICONS = { system: Monitor, light: Sun, dark: Moon };

export function ThemeButton() {
  const theme = useTheme();
  const Icon = ICONS[theme];
  const label = `Theme: ${theme}. Change to ${NEXT[theme]}`;
  return (
    <Button look="icon" aria-label={label} title={label} onClick={() => setTheme(NEXT[theme])}>
      <Icon size={19} aria-hidden />
    </Button>
  );
}
