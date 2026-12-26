import type { ReactNode } from 'react'

/** The top of a working page: a compact title with a serif line under it, and the page's actions on the right. */
export function PageHeader({ title, back, figure, actions, children }: {
  title: ReactNode
  back?: ReactNode
  /** A picture to the left of the title. */
  figure?: ReactNode
  actions?: ReactNode
  children?: ReactNode
}) {
  const text = (
    <div className="page-head-text">
      <h1 className="heading-md">{title}</h1>
      {children}
    </div>
  )
  return (
    <div className="page-head">
      {back}
      <div className="page-head-row">
        {figure ? <div className="page-head-figure">{figure}{text}</div> : text}
        {actions && <div className="page-head-actions">{actions}</div>}
      </div>
    </div>
  )
}
