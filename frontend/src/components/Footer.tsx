import { Wordmark } from './Wordmark'

const DEMO_NOTE = 'All names and records in this demo are fictional.'

/** Closes the page: the near-black band on the public sign-in page, one quiet line (`slim`) on working pages. */
export function Footer({ slim = false }: { slim?: boolean }) {
  if (slim) {
    return (
      <footer className="footer-slim caption muted">
        <div className="container footer-row">
          <span>ReuniteNet · Family reunification for disaster relief</span>
          <span>{DEMO_NOTE}</span>
        </div>
      </footer>
    )
  }
  return (
    <footer className="footer">
      <div className="container footer-row">
        <div>
          <Wordmark />
          <p className="caption" style={{ marginTop: 'var(--space-xs)' }}>Family reunification for disaster relief</p>
        </div>
        <p className="caption">{DEMO_NOTE}</p>
      </div>
    </footer>
  )
}
