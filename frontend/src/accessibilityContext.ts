import { createContext, useContext } from 'react'

export type FontScale = 'normal' | 'large' | 'xlarge'
export type VlibrasStatus = 'idle' | 'loading' | 'ready' | 'error'

export type AccessibilityPrefs = {
  fontScale: FontScale
  highContrast: boolean
  reducedMotion: boolean
  readingSpacing: boolean
  vlibras: boolean
}

export type AccessibilityContextValue = {
  prefs: AccessibilityPrefs
  setPrefs: (updater: (current: AccessibilityPrefs) => AccessibilityPrefs) => void
  resetPrefs: () => void
  openDialog: () => void
  announce: (message: string) => void
  vlibrasStatus: VlibrasStatus
}

export const defaultPrefs: AccessibilityPrefs = {
  fontScale: 'normal',
  highContrast: false,
  reducedMotion: false,
  readingSpacing: false,
  vlibras: false,
}

export const AccessibilityContext = createContext<AccessibilityContextValue | null>(null)

export function useAccessibility() {
  const ctx = useContext(AccessibilityContext)
  if (!ctx) throw new Error('useAccessibility must be used inside AccessibilityProvider')
  return ctx
}
