import type { ReactNode } from 'react'

/** The top of a working page: a compact title with a serif line under it, and the page's actions on the right. */
export function PageHeader({ title, back, actions, children }: {
  title: ReactNode
  back?: ReactNode
  actions?: ReactNode
  children?: ReactNode
}) {
  return (
    <div className="page-head">
      {back}
      <div className="page-head-row">
        <div className="page-head-text">
          <h1 className="heading-md">{title}</h1>
          {children}
        </div>
        {actions && <div className="page-head-actions">{actions}</div>}
      </div>
    </div>
  )
}
