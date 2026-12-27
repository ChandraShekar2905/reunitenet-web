import { useLayoutEffect, useRef } from 'react'

/** Tells CSS where the chosen option is. With none chosen, the highlight fades out where it was. */
function place(track: HTMLElement, chosen: string) {
  const option = track.querySelector<HTMLElement>(chosen)
  track.classList.toggle('has-chip', !!option)
  if (!option) return
  track.style.setProperty('--chip-x', `${option.offsetLeft}px`)
  track.style.setProperty('--chip-w', `${option.offsetWidth}px`)
}

/**
 * One highlight that slides between options, instead of each option painting its own. `chosen` is a selector for the
 * current option. This only measures; the ".chip-track" styles draw the highlight and animate it.
 */
export function useSlidingChip<T extends HTMLElement>(chosen: string) {
  const track = useRef<T>(null)

  // After every render, because any of them may have moved the choice. A layout effect runs before the browser paints.
  useLayoutEffect(() => { if (track.current) place(track.current, chosen) })

  // Sizes also change without a render: the window, or the font arriving.
  useLayoutEffect(() => {
    const element = track.current
    if (!element) return
    const observer = new ResizeObserver(() => place(element, chosen))
    observer.observe(element)
    return () => observer.disconnect()
  }, [chosen])

  return track
}
