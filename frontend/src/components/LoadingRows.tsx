/** Grey placeholder rows in the shape of the list to come, so the page doesn't jump. Screen readers hear `label` instead. */
export function LoadingRows({ label, rows = 5 }: { label: string; rows?: number }) {
  return (
    <div className="loading-rows">
      <span className="visually-hidden" role="status">{label}</span>
      {Array.from({ length: rows }, (_, i) => (
        <div key={i} className="loading-row" aria-hidden="true"><span /><span /><span /></div>
      ))}
    </div>
  )
}
