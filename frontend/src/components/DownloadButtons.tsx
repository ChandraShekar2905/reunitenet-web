import { useState } from 'react'
import { ApiError, download } from '../api/client'

const FORMATS = ['PDF', 'HTML', 'CSV'] as const
type Format = typeof FORMATS[number]

/**
 * "Download: PDF HTML CSV" for one report. `path` is the export endpoint without its ?format=.
 * Callers show it only to users who may export.
 */
export function DownloadButtons({ path, label }: { path: string; label: string }) {
  const [pending, setPending] = useState<Format | null>(null)
  const [error, setError] = useState<string | null>(null)

  const save = async (format: Format) => {
    setPending(format)
    setError(null)
    try {
      const { blob, fileName } = await download(`${path}?format=${format}`)
      saveAs(blob, fileName ?? `report.${format.toLowerCase()}`)
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Could not download the file.')
    } finally {
      setPending(null)
    }
  }

  return (
    <div className="stack" style={{ gap: 'var(--space-xs)' }}>
      <div className="row" role="group" aria-label={label} style={{ gap: 'var(--space-xs)' }}>
        <span className="caption muted">{label}</span>
        {FORMATS.map(f => (
          <button key={f} type="button" className="btn btn-small" disabled={pending !== null} onClick={() => save(f)}>
            {pending === f ? 'Preparing…' : f}
          </button>
        ))}
      </div>
      {error && <p className="notice notice-error" role="alert">{error}</p>}
    </div>
  )
}

/** Browsers save a file when a link with a `download` name is clicked, so make one, click it and drop it. */
function saveAs(blob: Blob, fileName: string) {
  const url = URL.createObjectURL(blob)      // a temporary address for data held in this tab's memory
  const link = document.createElement('a')
  link.href = url
  link.download = fileName
  link.click()
  setTimeout(() => URL.revokeObjectURL(url), 60_000)   // free the memory, once the browser has surely read it
}
