import { X } from 'lucide-react';
import { type ReactNode, useEffect, useRef } from 'react';
import { Button } from './Button';
import styles from './ui.module.css';

type Props = { title: string; onClose: () => void; children: ReactNode };

/**
 * A side panel on wide screens and a bottom panel on phones. It is a native modal <dialog>:
 * the browser keeps the focus inside, closes it with Escape and gives the focus back.
 */
export function Sheet({ title, onClose, children }: Props) {
  const dialog = useRef<HTMLDialogElement>(null);

  useEffect(() => {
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
      onClick={(event) => {
        if (event.target === dialog.current) onClose();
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
