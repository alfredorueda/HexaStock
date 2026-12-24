import 'react';

declare module 'react' {
  interface CSSProperties {
    /** Custom properties, for the values that only the data knows. */
    [name: `--${string}`]: string | number | undefined;
  }
}
