import { useState, type ChangeEvent } from 'react'

const size = (bytes: number) => bytes < 1024 * 1024 ? `${Math.max(1, Math.round(bytes / 1024))} KB` : `${(bytes / 1024 / 1024).toFixed(1)} MB`

/**
 * A drop area for one file. An ordinary, invisible file input covers all of it, so clicking, the keyboard and dropping
 * a file are the browser's own behaviour; this only draws it and checks the file (browsers ignore `accept` on a drop).
 */
export function FileDrop({ id, label, hint, extensions, maxMb, file, onFile, onReject }: {
  id: string
  label: string
  hint: string
  extensions: string[]
  maxMb: number
  file: File | null
  onFile: (file: File | null) => void
  onReject: (reason: string) => void
}) {
  const [over, setOver] = useState(false)

  function pick(e: ChangeEvent<HTMLInputElement>) {
    const f = e.target.files?.[0] ?? null
    const problem = !f ? null
      : !extensions.some(x => f.name.toLowerCase().endsWith(x)) ? `${f.name} is not one of: ${extensions.join(', ')}.`
      : f.size > maxMb * 1024 * 1024 ? `${f.name} is larger than ${maxMb} MB.`
      : null
    if (problem) {
      e.target.value = ''          // so choosing the same file again counts as a change
      onFile(null)
      onReject(problem)
    } else {
      onFile(f)
    }
  }

  return (
    <div className={`file-drop${over ? ' over' : ''}`}>
      <input id={id} type="file" accept={extensions.join(',')} aria-describedby={`${id}-hint`} onChange={pick}
             onDragEnter={() => setOver(true)} onDragLeave={() => setOver(false)} onDrop={() => setOver(false)} />
      <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.5"
           strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
        {file ? <path d="M5 12.5l4.5 4.5L19 7.5" /> : <path d="M12 16V4m0 0L7.5 8.5M12 4l4.5 4.5M4 16v3a1 1 0 001 1h14a1 1 0 001-1v-3" />}
      </svg>
      <label htmlFor={id} className="title-sm">{file ? file.name : label}</label>
      <span id={`${id}-hint`} className="caption muted">{file ? `${size(file.size)}. Choose or drop another file to replace it.` : hint}</span>
    </div>
  )
}
