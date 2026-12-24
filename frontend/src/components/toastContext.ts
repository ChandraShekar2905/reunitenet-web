import { createContext, useContext } from 'react'

export const ToastContext = createContext<(message: string) => void>(() => {})

/** Shows a short message at the bottom of the page after something worked. Errors stay next to what failed. */
export function useToast() {
  return useContext(ToastContext)
}
