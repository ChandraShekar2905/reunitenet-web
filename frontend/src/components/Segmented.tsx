import { useSlidingChip } from './useSlidingChip'

/**
 * One choice out of a few, as joined segments. Underneath these are ordinary radio buttons (visually hidden),
 * so the arrow keys, Tab and screen readers work without any extra code.
 */
export function Segmented<T extends string>({ name, label, options, value, onChange }: {
  name: string
  label: string
  options: { value: T; label: string }[]
  value: T
  onChange: (value: T) => void
}) {
  const track = useSlidingChip<HTMLDivElement>('.segment:has(input:checked)')
  return (
    <div ref={track} className="segmented chip-track" role="radiogroup" aria-label={label}>
      {options.map(o => (
        <label key={o.value} className="segment">
          <input type="radio" name={name} value={o.value} checked={value === o.value} onChange={() => onChange(o.value)} />
          <span>{o.label}</span>
        </label>
      ))}
    </div>
  )
}
