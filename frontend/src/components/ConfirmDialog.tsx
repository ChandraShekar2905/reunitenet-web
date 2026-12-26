import { useId, useLayoutEffect, useRef, type ReactNode } from 'react'

/**
 * Asks before an action that is final or throws work away. The browser's own <dialog> keeps the focus inside,
 * blocks the page behind it and closes on Esc. Cancel comes first, so it has the focus when the dialog opens,
 * unless the dialog holds fields: then the first field has it, and Enter confirms once the browser finds them valid.
 */
export function ConfirmDialog({ title, confirmLabel, confirmDisabled = false, busy, error, onConfirm, onCancel, children }: {
  title: string
  confirmLabel: string
  confirmDisabled?: boolean
  busy: boolean
  error: string | null
  onConfirm: () => void
  onCancel: () => void
  children: ReactNode
}) {
  const ref = useRef<HTMLDialogElement>(null)
  const titleId = useId()

  // A layout effect, because its cleanup runs while the dialog is still on the page; after useEffect it would be gone.
  useLayoutEffect(() => {
    const dialog = ref.current
    dialog?.showModal()
    return () => dialog?.close()      // closing gives the focus back to the button that opened it
  }, [])

  return (
    <dialog ref={ref} className="dialog" aria-labelledby={titleId}
            onCancel={e => { if (busy) e.preventDefault() }}
            onClose={e => { if (!e.currentTarget.open) onCancel() }}>
      <form className="stack" onSubmit={e => { e.preventDefault(); onConfirm() }}>
        <h2 id={titleId} className="heading-sm">{title}</h2>
        {children}
        {error && <p className="notice notice-error" role="alert">{error}</p>}
        <div className="dialog-actions">
          <button type="button" className="btn btn-secondary" disabled={busy} onClick={onCancel}>Cancel</button>
          <button type="submit" className="btn btn-primary" disabled={busy || confirmDisabled}>
            {busy ? 'Saving…' : confirmLabel}
          </button>
        </div>
      </form>
    </dialog>
  )
}
