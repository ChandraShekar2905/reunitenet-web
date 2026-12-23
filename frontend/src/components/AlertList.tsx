import { Link } from 'react-router'
import type { AlertView } from '../api/types'
import { formatDateTime } from '../format'

/** Re-match alerts, one ruled row each, linking to the case. */
export function AlertList({ alerts }: { alerts: AlertView[] }) {
  return (
    <ul className="alert-list">
      {alerts.map(a => (
        <li key={a.id}>
          <span className="body-sm">{a.message}</span>
          <span className="row caption muted">
            {formatDateTime(a.at)}
            {a.caseId && <Link to={`/cases/${a.caseId}`}>Open {a.caseId}</Link>}
          </span>
        </li>
      ))}
    </ul>
  )
}
