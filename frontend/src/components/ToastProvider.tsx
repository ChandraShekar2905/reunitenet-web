import { useCallback, useEffect, useState, type ReactNode } from 'react'
import { ToastContext } from './toastContext'

const SHOWN_MS = 6000

/**
 * Holds the one success message on screen. It sits above the pages, so a message survives going to another page
 * ("Report filed" shows on the new case). The role="status" box is always there: screen readers only announce
 * text that changes inside a box they already know.
 */
export function ToastProvider({ children }: { children: ReactNode }) {
  const [toast, setToast] = useState<{ text: string } | null>(null)
  const show = useCallback((text: string) => setToast({ text }), [])      // a new object restarts the timer

  useEffect(() => {
    if (!toast) return
    const timer = window.setTimeout(() => setToast(null), SHOWN_MS)
    return () => window.clearTimeout(timer)
  }, [toast])

  return (
    <ToastContext value={show}>
      {children}
      <div className="toast-area" role="status">
        {toast && (
          <div className="toast">
            <span>{toast.text}</span>
            <button type="button" className="toast-close" aria-label="Dismiss" onClick={() => setToast(null)}>×</button>
          </div>
        )}
      </div>
    </ToastContext>
  )
}
