import { useEffect } from 'react'

/** Names the browser tab, so open tabs, bookmarks and the history can be told apart: "Audit trail · ReuniteNet". */
export function usePageTitle(title: string) {
  useEffect(() => {
    document.title = `${title} · ReuniteNet`
  }, [title])
}
