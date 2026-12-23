import { CircleCheck } from 'lucide-react';
import { type ReactNode, createContext, useCallback, useContext, useState } from 'react';
import styles from './ui.module.css';

const ToastContext = createContext<(message: string) => void>(() => undefined);

export const useToast = () => useContext(ToastContext);

type Toast = { id: number; message: string };
let nextId = 1;

export function ToastProvider({ children }: { children: ReactNode }) {
  const [toasts, setToasts] = useState<Toast[]>([]);
  const show = useCallback((message: string) => {
    const id = nextId++;
    setToasts((current) => [...current.slice(-2), { id, message }]);
    setTimeout(() => setToasts((current) => current.filter((toast) => toast.id !== id)), 5000);
  }, []);
  return (
    <ToastContext value={show}>
      {children}
      <div className={styles.toasts} role="status">
        {toasts.map((toast) => (
          <div key={toast.id} className={styles.toast}>
            <CircleCheck size={18} aria-hidden />
            {toast.message}
          </div>
        ))}
      </div>
    </ToastContext>
  );
}
