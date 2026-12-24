import { useEffect, useRef, useState, type ReactNode } from 'react'

const PANEL_MAX = 280      // max-width of .menu-panel

/**
 * A button that opens a small panel under itself. Choosing something, Esc, clicking elsewhere or tabbing out closes it.
 * The panel holds ordinary buttons, so Tab moves through them.
 */
export function Menu({ label, ariaLabel, className, children }: {
  label: ReactNode
  ariaLabel?: string
  className: string
  children: ReactNode
}) {
  const [open, setOpen] = useState(false)
  const [toRight, setToRight] = useState(false)
  const root = useRef<HTMLDivElement>(null)
  const trigger = useRef<HTMLButtonElement>(null)

  useEffect(() => {
    if (!open) return
    const outside = (e: PointerEvent) => { if (!root.current?.contains(e.target as Node)) setOpen(false) }
    document.addEventListener('pointerdown', outside)
    return () => document.removeEventListener('pointerdown', outside)
  }, [open])

  /** The clicked item disappears with the panel, so the focus goes back to the button. */
  const close = () => {
    setOpen(false)
    trigger.current?.focus()
  }

  /** The panel lines up with the button's right edge, unless that would push it off the left of the screen. */
  const toggle = () => {
    setToRight((trigger.current?.getBoundingClientRect().right ?? 0) < PANEL_MAX + 16)
    setOpen(o => !o)
  }

  return (
    <div ref={root} className="menu"
         onKeyDown={e => { if (open && e.key === 'Escape') close() }}
         onBlur={e => { if (e.relatedTarget && !e.currentTarget.contains(e.relatedTarget)) setOpen(false) }}>
      <button ref={trigger} type="button" className={className} aria-label={ariaLabel} aria-expanded={open}
              onClick={toggle}>{label}</button>
      {open && (
        <div className={`menu-panel${toRight ? ' to-right' : ''}`} onClick={e => { if ((e.target as Element).closest('button')) close() }}>{children}</div>
      )}
    </div>
  )
}
