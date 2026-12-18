import { Link } from 'react-router'

/** "ReuniteNet": bold sans running into serif, echoing the design's statement style. */
export function Wordmark() {
  return (
    <Link to="/" className="wordmark" aria-label="ReuniteNet home">
      Reunite<span className="serif">Net</span>
    </Link>
  )
}
