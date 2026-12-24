import { X } from 'lucide-react';
import { type ReactNode, useLayoutEffect, useRef } from 'react';
import { Button } from './Button';
import styles from './ui.module.css';

type Props = { title: string; onClose: () => void; children: ReactNode };

/**
 * A side panel on wide screens and a bottom panel on phones. It is a native modal <dialog>:
 * the browser keeps the focus inside, closes it with Escape and gives the focus back.
 */
export function Sheet({ title, onClose, children }: Props) {
  const dialog = useRef<HTMLDialogElement>(null);
  const pressedOutside = useRef(false);

  // The browser gives the focus back only if the dialog is closed while it is still in the page. The cleanup of a
  // layout effect runs just before React removes it; the one of a plain effect would run too late.
  useLayoutEffect(() => {
    const element = dialog.current;
    if (element && !element.open) {
      element.showModal();
      // With a mouse and a keyboard, start in the first field to fill. On a touch screen that would
      // open the on-screen keyboard over the panel before anybody has read it.
      const finePointer = globalThis.matchMedia('(pointer: fine)').matches;
      const start = finePointer ? element.querySelector<HTMLElement>('[data-start]') : null;
      (start ?? element).focus();
    }
    return () => element?.close();
  }, []);

  return (
    <dialog
      ref={dialog}
      className={styles.sheet}
      tabIndex={-1}
      aria-label={title}
      onCancel={(event) => {
        event.preventDefault();
        onClose();
      }}
      // The backdrop belongs to the dialog itself. Selecting text may start in a field and end outside: that is no click.
      onPointerDown={(event) => {
        pressedOutside.current = event.target === dialog.current;
      }}
      onClick={(event) => {
        if (event.target === dialog.current && pressedOutside.current) onClose();
      }}
    >
      <header className={styles.sheetHead}>
        <h2>{title}</h2>
        <Button look="icon" aria-label="Close" onClick={onClose}>
          <X size={20} aria-hidden />
        </Button>
      </header>
      <div className={styles.sheetBody}>{children}</div>
    </dialog>
  );
}
