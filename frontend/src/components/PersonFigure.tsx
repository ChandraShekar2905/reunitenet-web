/**
 * Stands where a person's photo would be. It is a plain figure on purpose: a drawn face could be taken for evidence
 * when someone decides whether two records are the same person. It shows only what the record says about age:
 * a child, an adult, or a dashed outline when the age is not known.
 */
export function PersonFigure({ age, large = false }: { age: number | null; large?: boolean }) {
  const kind = age === null ? 'unknown' : age < 18 ? 'child' : 'adult'
  const label = `No photo, ${LABEL[kind]}`
  return (
    <span className={`person-figure${large ? ' large' : ''}`}>
      <svg className={kind} viewBox="0 0 48 60" role="img" aria-label={label}>
        <title>{label}</title>
        {kind === 'child' ? (
          <>
            <circle cx="24" cy="31" r="9" />
            <path d="M11 61C11 50 16 44 24 44S37 50 37 61Z" />
          </>
        ) : (
          <>
            <circle cx="24" cy="21" r="10" />
            <path d="M5 61C5 44 12 36 24 36S43 44 43 61Z" />
          </>
        )}
      </svg>
      {large && <span className="caption muted" aria-hidden="true">No photo</span>}
    </span>
  )
}

const LABEL = { child: 'child', adult: 'adult', unknown: 'age unknown' }
