import { Wordmark } from './Wordmark'

/** The near-black band that closes every page. */
export function Footer() {
  return (
    <footer className="footer">
      <div className="container footer-row">
        <div>
          <Wordmark />
          <p className="caption" style={{ marginTop: 'var(--space-xs)' }}>Family reunification for disaster relief</p>
        </div>
        <p className="caption">All names and records in this demo are fictional.</p>
      </div>
    </footer>
  )
}
