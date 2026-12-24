import { useState } from 'react'
import { ApiError, download } from '../api/client'
import { Menu } from './Menu'

type Format = 'PDF' | 'HTML' | 'CSV'
const FORMATS: { format: Format; use: string }[] = [
  { format: 'PDF', use: 'to print or send' },
  { format: 'HTML', use: 'to open in a browser' },
  { format: 'CSV', use: 'for spreadsheets' },
]

/**
 * One "Download" button that offers a report in its three formats. `path` is the export endpoint without its ?format=.
 * Callers show it only to users who may export.
 */
export function DownloadMenu({ path, label }: { path: string; label: string }) {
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
      <Menu className="btn btn-secondary btn-menu" label={pending ? 'Preparing…' : label}>
        {FORMATS.map(({ format, use }) => (
          <button key={format} type="button" className="menu-item" disabled={pending !== null} onClick={() => save(format)}>
            <strong>{format}</strong> <span className="muted">{use}</span>
          </button>
        ))}
      </Menu>
      <span className="visually-hidden" role="status">{pending && `Preparing the ${pending} file`}</span>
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
