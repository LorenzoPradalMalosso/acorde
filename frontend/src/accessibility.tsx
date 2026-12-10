import { useCallback, useEffect, useId, useRef, useState } from 'react'
import type { ReactNode } from 'react'
import { AccessibilityContext, defaultPrefs, useAccessibility } from './accessibilityContext'
import type { AccessibilityPrefs, FontScale, VlibrasStatus } from './accessibilityContext'
import { Icon } from './ui'

const STORAGE_KEY = 'acorde-a11y'
const VLIBRAS_ROOT = 'https://vlibras.gov.br/app'
const VLIBRAS_SCRIPT = 'https://vlibras.gov.br/app/vlibras-plugin.js'

declare global {
  interface Window {
    VLibras?: {
      Widget: new (rootPath: string) => unknown
    }
  }
}

function readStoredPrefs(): AccessibilityPrefs {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    if (!raw) return defaultPrefs
    const parsed = JSON.parse(raw) as Partial<AccessibilityPrefs>
    const fontScale: FontScale = parsed.fontScale === 'large' || parsed.fontScale === 'xlarge' ? parsed.fontScale : 'normal'
    return {
      fontScale,
      highContrast: Boolean(parsed.highContrast),
      reducedMotion: Boolean(parsed.reducedMotion),
      readingSpacing: Boolean(parsed.readingSpacing),
      vlibras: Boolean(parsed.vlibras),
    }
  } catch {
    return defaultPrefs
  }
}

export function AccessibilityProvider({ children }: { children: ReactNode }) {
  const [prefs, setPrefs] = useState<AccessibilityPrefs>(readStoredPrefs)
  const [dialogOpen, setDialogOpen] = useState(false)
  const [announcement, setAnnouncement] = useState('')
  const [vlibrasStatus, setVlibrasStatus] = useState<VlibrasStatus>('idle')
  const lastTriggerRef = useRef<HTMLElement | null>(null)
  const announceTimeoutRef = useRef<number | null>(null)

  useEffect(() => {
    const root = document.documentElement
    root.dataset.fontScale = prefs.fontScale
    if (prefs.highContrast) root.dataset.contrast = 'high'
    else delete root.dataset.contrast
    if (prefs.reducedMotion) root.dataset.motion = 'reduced'
    else delete root.dataset.motion
    if (prefs.readingSpacing) root.dataset.reading = 'spacious'
    else delete root.dataset.reading
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(prefs))
    } catch {
      // Ignore storage quota errors in restricted environments
    }
  }, [prefs])

  useEffect(() => {
    const existingRoot = document.querySelector<HTMLElement>('[vw]')
    if (!prefs.vlibras) {
      if (existingRoot) existingRoot.hidden = true
      return
    }
    if (existingRoot) existingRoot.hidden = false
    if (window.VLibras) {
      queueMicrotask(() => setVlibrasStatus('ready'))
      return
    }

    if (!existingRoot) {
      const container = document.createElement('div')
      container.setAttribute('vw', '')
      container.className = 'enabled'
      container.innerHTML = '<div vw-access-button class="active"></div><div vw-plugin-wrapper><div class="vw-plugin-top-wrapper"></div></div>'
      document.body.appendChild(container)
    }

    const existingScript = document.querySelector<HTMLScriptElement>(`script[src="${VLIBRAS_SCRIPT}"]`)
    if (existingScript) {
      queueMicrotask(() => setVlibrasStatus('loading'))
      const onLoad = () => {
        if (window.VLibras) {
          new window.VLibras.Widget(VLIBRAS_ROOT)
          setVlibrasStatus('ready')
        } else {
          setVlibrasStatus('error')
        }
      }
      const onError = () => setVlibrasStatus('error')
      existingScript.addEventListener('load', onLoad, { once: true })
      existingScript.addEventListener('error', onError, { once: true })
      return
    }

    queueMicrotask(() => setVlibrasStatus('loading'))
    const script = document.createElement('script')
    script.src = VLIBRAS_SCRIPT
    script.async = true
    script.onload = () => {
      try {
        if (window.VLibras) {
          new window.VLibras.Widget(VLIBRAS_ROOT)
          setVlibrasStatus('ready')
        } else {
          setVlibrasStatus('error')
        }
      } catch {
        setVlibrasStatus('error')
      }
    }
    script.onerror = () => setVlibrasStatus('error')
    document.body.appendChild(script)
  }, [prefs.vlibras])

  const openDialog = useCallback(() => {
    lastTriggerRef.current = document.activeElement instanceof HTMLElement ? document.activeElement : null
    setDialogOpen(true)
  }, [])

  const closeDialog = useCallback(() => {
    setDialogOpen(false)
    requestAnimationFrame(() => lastTriggerRef.current?.focus())
  }, [])

  useEffect(() => {
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.altKey && !event.ctrlKey && !event.metaKey && event.key.toLowerCase() === 'a') {
        event.preventDefault()
        if (dialogOpen) closeDialog()
        else openDialog()
      }
    }
    window.addEventListener('keydown', onKeyDown)
    return () => window.removeEventListener('keydown', onKeyDown)
  }, [closeDialog, dialogOpen, openDialog])

  const announce = useCallback((message: string) => {
    if (announceTimeoutRef.current) window.clearTimeout(announceTimeoutRef.current)
    setAnnouncement('')
    announceTimeoutRef.current = window.setTimeout(() => setAnnouncement(message), 40)
  }, [])

  const resetPrefs = useCallback(() => {
    setPrefs(defaultPrefs)
    announce('Preferências de acessibilidade restauradas para o padrão.')
  }, [announce])

  return (
    <AccessibilityContext.Provider value={{ prefs, setPrefs, resetPrefs, openDialog, announce, vlibrasStatus }}>
      {children}
      <div className="sr-only" aria-live="polite" aria-atomic="true">{announcement}</div>
      {dialogOpen && <AccessibilityDialog onClose={closeDialog} />}
    </AccessibilityContext.Provider>
  )
}

export function AccessibilityButton({ className = '' }: { className?: string }) {
  const { openDialog, prefs } = useAccessibility()
  const activeCount = [
    prefs.fontScale !== 'normal',
    prefs.highContrast,
    prefs.reducedMotion,
    prefs.readingSpacing,
    prefs.vlibras,
  ].filter(Boolean).length

  return (
    <button
      type="button"
      className={`secondary-button a11y-trigger ${className}`.trim()}
      onClick={openDialog}
      aria-haspopup="dialog"
      aria-label={activeCount > 0 ? `Acessibilidade (${activeCount} recursos ativos)` : 'Acessibilidade'}
      title="Preferências de acessibilidade (Alt + A)"
    >
      <Icon name="accessibility" />
      <span>Acessibilidade</span>
      {activeCount > 0 && <span className="a11y-badge" aria-hidden="true">{activeCount}</span>}
    </button>
  )
}

function AccessibilityDialog({ onClose }: { onClose: () => void }) {
  const { prefs, setPrefs, resetPrefs, announce, vlibrasStatus } = useAccessibility()
  const dialogRef = useRef<HTMLDialogElement>(null)
  const titleId = useId()

  useEffect(() => {
    const dialog = dialogRef.current
    if (dialog && !dialog.open) dialog.showModal()
  }, [])

  const fontSizes: { value: FontScale; label: string }[] = [
    { value: 'normal', label: 'Padrão (100%)' },
    { value: 'large', label: 'Grande (115%)' },
    { value: 'xlarge', label: 'Extra (130%)' },
  ]

  function togglePref(key: 'highContrast' | 'reducedMotion' | 'readingSpacing' | 'vlibras', label: string) {
    setPrefs((current) => {
      const next = !current[key]
      announce(`${label} ${next ? 'ativado' : 'desativado'}.`)
      return { ...current, [key]: next }
    })
  }

  return (
    <dialog ref={dialogRef} className="panel detail-dialog a11y-dialog" aria-labelledby={titleId} onClose={onClose}>
      <form method="dialog" className="dialog-heading">
        <div>
          <h2 id={titleId}>Acessibilidade</h2>
          <p className="muted">Ajuste leitura, contraste, movimento e tradução em Libras.</p>
        </div>
        <button className="secondary-button" aria-label="Fechar preferências de acessibilidade">Fechar</button>
      </form>

      <div className="a11y-options">
        <section className="a11y-group" aria-labelledby="a11y-font-label">
          <div>
            <strong id="a11y-font-label">Tamanho do texto</strong>
            <p className="muted">Amplia textos e controles sem perder a organização da página.</p>
          </div>
          <div className="switcher a11y-font-switcher" role="group" aria-labelledby="a11y-font-label">
            {fontSizes.map((option) => (
              <button
                key={option.value}
                type="button"
                aria-pressed={prefs.fontScale === option.value}
                onClick={() => {
                  setPrefs((current) => ({ ...current, fontScale: option.value }))
                  announce(`Tamanho do texto alterado para ${option.label}.`)
                }}
              >
                {option.label}
              </button>
            ))}
          </div>
        </section>

        <SwitchRow
          title="Alto contraste"
          description="Reforça contraste de textos, bordas e foco em temas claro e escuro."
          checked={prefs.highContrast}
          onToggle={() => togglePref('highContrast', 'Alto contraste')}
        />

        <SwitchRow
          title="Reduzir animações"
          description="Desativa transições e deslocamentos visuais na interface."
          checked={prefs.reducedMotion}
          onToggle={() => togglePref('reducedMotion', 'Reduzir animações')}
        />

        <SwitchRow
          title="Espaçamento de leitura"
          description="Amplia distância entre linhas e letras para facilitar a leitura."
          checked={prefs.readingSpacing}
          onToggle={() => togglePref('readingSpacing', 'Espaçamento de leitura')}
        />

        <SwitchRow
          title="Tradutor em Libras (VLibras)"
          description="Exibe o assistente oficial do VLibras para tradução em tempo real na Web."
          checked={prefs.vlibras}
          onToggle={() => togglePref('vlibras', 'Tradutor em Libras')}
        >
          {prefs.vlibras && (
            <p className="a11y-vlibras-status" role="status">
              {vlibrasStatus === 'loading' && 'Carregando widget oficial do VLibras…'}
              {vlibrasStatus === 'ready' && 'VLibras ativo no canto da tela. Selecione textos para traduzir.'}
              {vlibrasStatus === 'error' && 'Não foi possível carregar o VLibras agora. Confira sua conexão com a internet.'}
            </p>
          )}
        </SwitchRow>
      </div>

      <aside className="info-banner a11y-shortcuts">
        <Icon name="info" />
        <div>
          <strong>Atalhos úteis de teclado (eMAG / WCAG)</strong>
          <p><code>Alt + A</code> abre ou fecha este painel · <code>Tab</code> navega pelos controles · <code>Esc</code> fecha diálogos.</p>
        </div>
      </aside>

      <div className="form-actions">
        <button type="button" className="secondary-button" onClick={resetPrefs}>Restaurar padrão</button>
      </div>
    </dialog>
  )
}

function SwitchRow({
  title,
  description,
  checked,
  onToggle,
  children,
}: {
  title: string
  description: string
  checked: boolean
  onToggle: () => void
  children?: ReactNode
}) {
  const id = useId()
  const descId = useId()
  return (
    <div className="a11y-switch-row">
      <div>
        <label htmlFor={id} className="a11y-switch-label">{title}</label>
        <p id={descId} className="muted">{description}</p>
        {children}
      </div>
      <button
        id={id}
        type="button"
        role="switch"
        aria-checked={checked}
        aria-describedby={descId}
        className={`a11y-switch ${checked ? 'is-on' : ''}`}
        onClick={onToggle}
      >
        <span className="a11y-switch-thumb" aria-hidden="true" />
        <span className="sr-only">{checked ? 'Ativado' : 'Desativado'}</span>
      </button>
    </div>
  )
}

export function ConfirmDialog({
  open,
  title,
  message,
  confirmLabel = 'Confirmar',
  cancelLabel = 'Cancelar',
  busy = false,
  onConfirm,
  onCancel,
}: {
  open: boolean
  title: string
  message: string
  confirmLabel?: string
  cancelLabel?: string
  busy?: boolean
  onConfirm: () => void
  onCancel: () => void
}) {
  const dialogRef = useRef<HTMLDialogElement>(null)
  const cancelRef = useRef<HTMLButtonElement>(null)
  const titleId = useId()
  const descId = useId()

  useEffect(() => {
    const dialog = dialogRef.current
    if (!open || !dialog) return
    const previousFocus = document.activeElement instanceof HTMLElement ? document.activeElement : null
    if (!dialog.open) dialog.showModal()
    cancelRef.current?.focus()
    return () => {
      if (dialog.open) dialog.close()
      requestAnimationFrame(() => previousFocus?.focus())
    }
  }, [open])

  if (!open) return null

  return (
    <dialog
      ref={dialogRef}
      className="panel detail-dialog confirm-dialog"
      aria-labelledby={titleId}
      aria-describedby={descId}
      onClose={onCancel}
      onCancel={(event) => {
        if (busy) event.preventDefault()
      }}
    >
      <div className="dialog-heading">
        <h2 id={titleId}>{title}</h2>
      </div>
      <p id={descId}>{message}</p>
      <div className="form-actions">
        <button ref={cancelRef} type="button" className="secondary-button" disabled={busy} onClick={onCancel}>
          {cancelLabel}
        </button>
        <button type="button" className="primary-button" disabled={busy} onClick={onConfirm}>
          {busy ? 'Processando…' : confirmLabel}
        </button>
      </div>
    </dialog>
  )
}
