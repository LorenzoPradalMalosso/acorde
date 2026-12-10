import { useCallback, useEffect, useRef, useState } from 'react'
import type { FormEvent } from 'react'
import { AccessibilityButton, AccessibilityProvider } from './accessibility'
import { useAccessibility } from './accessibilityContext'
import { api, errorMessage, jsonBody, readJson } from './api'
import type { Action, Activity, ApiError, Goal, Member, Membership, Request, Session } from './api'
import { ActivityEntryPage, FactorsPage, RecordsPage } from './CarbonPages'
import { DashboardPage } from './DashboardPage'
import { periodQuery } from './dashboard'
import type { Dashboard, PeriodFilter } from './dashboard'
import type { SourceFilter } from './format'
import { AssignedActionsPage, GoalsActionsPage } from './GoalsActionsPage'
import { MembersPage } from './MembersPage'
import { Icon } from './ui'
import type { IconName } from './ui'
import './App.css'

const brand = '/branding/acorde-horizontal-principal.svg'
const inverseBrand = '/branding/acorde-horizontal-inverso.svg'
const navigation = [
  { id: 'dashboard', label: 'Dashboard', icon: 'dashboard', role: 'GESTOR' },
  { id: 'mobilidade', label: 'Registrar deslocamento', icon: 'car', role: 'COLABORADOR' },
  { id: 'historico', label: 'Histórico', icon: 'cloud', role: null },
  { id: 'acoes', label: 'Minhas ações', icon: 'actions', role: 'COLABORADOR' },
  { id: 'energia', label: 'Energia elétrica', icon: 'energy', role: 'GESTOR' },
  { id: 'fatores', label: 'Fatores de emissão', icon: 'layers', role: 'GESTOR' },
  { id: 'metas', label: 'Metas e ações', icon: 'goals', role: 'GESTOR' },
  { id: 'equipe', label: 'Equipe', icon: 'team', role: 'GESTOR' },
] as const satisfies readonly { id: string; label: string; icon: IconName; role: Session['profile']['role'] | null }[]

type Section = typeof navigation[number]['id']
type Notice = { kind: 'success' | 'error'; text: string }
type ThemeProps = { dark: boolean; toggleTheme: () => void }

export default function App() {
  const [session, setSession] = useState<Session | null>(null)
  const [restoring, setRestoring] = useState(true)
  const [restoreError, setRestoreError] = useState(false)
  const [restoreAttempt, setRestoreAttempt] = useState(0)
  const [expired, setExpired] = useState(false)
  const [dark, setDark] = useState(() => localStorage.getItem('acorde-theme') === 'dark')

  useEffect(() => {
    document.documentElement.dataset.theme = dark ? 'dark' : 'light'
    localStorage.setItem('acorde-theme', dark ? 'dark' : 'light')
  }, [dark])

  useEffect(() => {
    const controller = new AbortController()
    void fetch(api + '/auth/web/session', { credentials: 'same-origin', signal: controller.signal })
      .then(async (response) => {
        if (response.status === 401) return
        setSession(await readJson<Session>(response))
      })
      .catch(() => { if (!controller.signal.aborted) setRestoreError(true) })
      .finally(() => { if (!controller.signal.aborted) setRestoring(false) })
    return () => controller.abort()
  }, [restoreAttempt])

  const closeSession = useCallback((expired: boolean) => {
    setExpired(expired)
    setSession(null)
  }, [])
  const toggleTheme = () => setDark((value) => !value)

  if (restoring || restoreError) return <main className="login-shell"><div className="login-form-side">
    <div className="panel login-form" role={restoreError ? 'alert' : 'status'}>
      {restoreError ? <><p>Não foi possível verificar sua sessão. Confira a conexão e tente novamente.</p><button className="primary-button" onClick={() => { setRestoreError(false); setRestoring(true); setRestoreAttempt((value) => value + 1) }}>Tentar novamente</button></> : <p>Verificando sua sessão…</p>}
    </div>
  </div></main>

  return (
    <AccessibilityProvider>
      {session
        ? <Workspace key={session.profile.memberId} session={session} closeSession={closeSession} dark={dark} toggleTheme={toggleTheme}/>
        : <Login onLogin={setSession} expired={expired} dark={dark} toggleTheme={toggleTheme}/>}
    </AccessibilityProvider>
  )
}

function Workspace({ session, closeSession, dark, toggleTheme }: ThemeProps & {
  session: Session
  closeSession: (expired: boolean) => void
}) {
  const { openDialog, announce } = useAccessibility()
  const profile = session.profile
  const isManager = profile.role === 'GESTOR'
  const membersPath = `/organizations/${profile.organizationId}/members`
  const [section, setSection] = useState<Section>(isManager ? 'dashboard' : 'mobilidade')
  const [pendingOnly, setPendingOnly] = useState(false)
  const [recordSource, setRecordSource] = useState<SourceFilter>('all')
  const [period, setPeriod] = useState<PeriodFilter>('all')
  const [notice, setNotice] = useState<Notice | null>(null)
  const [accountMenuOpen, setAccountMenuOpen] = useState(false)
  const content = useRef<HTMLDivElement>(null)
  const accountRef = useRef<HTMLDivElement>(null)
  const accountButtonRef = useRef<HTMLButtonElement>(null)
  const focusHeading = useRef(false)
  const endingSession = useRef(false)

  const request: Request = useCallback(async (path, options) => {
    const headers = new Headers(options?.headers)
    headers.set('X-Acorde-Request', '1')
    const response = await fetch(api + path, { ...options, headers, credentials: 'same-origin' })
    if (response.status === 401 && !endingSession.current) {
      endingSession.current = true
      closeSession(true)
    }
    return response
  }, [closeSession])

  useEffect(() => {
    const timeout = window.setTimeout(() => {
      endingSession.current = true
      closeSession(true)
    }, Math.max(0, Date.parse(session.expiresAt) - Date.now()))
    return () => window.clearTimeout(timeout)
  }, [closeSession, session.expiresAt])

  useEffect(() => {
    const label = navigation.find((item) => item.id === section)?.label ?? 'Espaço de trabalho'
    document.title = `${label} — Acorde 2.0`
    if (!focusHeading.current) return
    content.current?.querySelector('h1')?.focus()
    window.scrollTo({ top: 0 })
    announce(`Página ${label} exibida.`)
    focusHeading.current = false
  }, [announce, section])

  useEffect(() => {
    if (!accountMenuOpen) return
    const onPointerDown = (event: MouseEvent) => {
      if (accountRef.current && !accountRef.current.contains(event.target as Node)) setAccountMenuOpen(false)
    }
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        setAccountMenuOpen(false)
        accountButtonRef.current?.focus()
      }
    }
    document.addEventListener('mousedown', onPointerDown)
    window.addEventListener('keydown', onKeyDown)
    return () => {
      document.removeEventListener('mousedown', onPointerDown)
      window.removeEventListener('keydown', onKeyDown)
    }
  }, [accountMenuOpen])

  const fetchDashboard = useCallback(async (signal: AbortSignal) => {
    return readJson<Dashboard>(await request('/dashboard' + periodQuery(period), { signal }))
  }, [period, request])
  const fetchRecords = useCallback(async (signal: AbortSignal) => {
    return readJson<Activity[]>(await request('/carbon/activities', { signal }))
  }, [request])
  const fetchMembers = useCallback(async (signal: AbortSignal) => {
    return readJson<Member[]>(await request(membersPath, { signal }))
  }, [membersPath, request])
  const fetchPlans = useCallback(async (signal: AbortSignal) => {
    const [goals, actions, members] = await Promise.all([
      request('/goals', { signal }).then(readJson<Goal[]>),
      request('/actions', { signal }).then(readJson<Action[]>),
      fetchMembers(signal),
    ])
    return { goals, actions, members }
  }, [fetchMembers, request])
  const fetchAssignedActions = useCallback(async (signal: AbortSignal) => {
    return readJson<Action[]>(await request('/actions', { signal }))
  }, [request])

  const dashboard = useResource(isManager ? fetchDashboard : null)
  const records = useResource(fetchRecords)
  const plans = useResource(isManager ? fetchPlans : null)
  const members = useResource(isManager && section === 'equipe' ? fetchMembers : null)
  const assignedActions = useResource(!isManager && section === 'acoes' ? fetchAssignedActions : null)

  function navigate(next: Section, pending = false, source: SourceFilter = 'all') {
    if (next !== section) focusHeading.current = true
    if (next === 'historico') records.reload()
    if (next === 'metas') plans.reload()
    if (next === 'equipe') members.reload()
    if (next === 'acoes') assignedActions.reload()
    setSection(next)
    setPendingOnly(pending)
    setRecordSource(source)
    setNotice(null)
  }

  async function logout() {
    endingSession.current = true
    try {
      const response = await request('/auth/logout', { method: 'POST' })
      if (!response.ok && response.status !== 401) throw new Error('Não foi possível sair. Tente novamente.')
      closeSession(false)
    } catch {
      endingSession.current = false
      setNotice({ kind: 'error', text: 'Não foi possível sair. Confira a conexão e tente novamente.' })
    }
  }

  const initials = profile.name.trim().split(/\s+/).slice(0, 2).map((word) => word[0]).join('').toUpperCase()
  const organization = <><Icon name="building"/><span>{profile.organizationName}</span></>

  return <div className="app-shell">
    <div className="skip-links">
      <a className="skip-link" href="#main-content">Ir para o conteúdo principal</a>
      <a className="skip-link" href="#main-nav">Ir para o menu</a>
      <button type="button" className="skip-link" onClick={openDialog}>Acessibilidade</button>
    </div>
    <aside className="sidebar">
      <div className="sidebar-brand"><img className="brand-logo" src={inverseBrand} alt="Acorde"/><p>Gestão em sintonia.</p></div>
      <p className="nav-caption">Espaço de trabalho</p>
      <nav id="main-nav" aria-label="Navegação principal" tabIndex={-1}>
        {navigation.filter(({ role }) => role === null || role === profile.role).map(({ id, label, icon }) => <button key={id} className="nav-item" aria-current={section === id ? 'page' : undefined} onClick={() => navigate(id)}>
          <Icon name={icon}/><span>{label}</span>
        </button>)}
      </nav>
      <div className="sidebar-footer">
        <button type="button" className="nav-item" onClick={() => void logout()}><Icon name="exit"/><span>Sair da conta</span></button>
        <div className="org-badge">{organization}</div>
      </div>
    </aside>
    <main className="workspace" id="workspace">
      <header className="topbar">
        <div className="workspace-context"><span className="context-label">Sua organização</span><div className="compact-org">{organization}</div></div>
        <div className="top-actions">
          <AccessibilityButton/>
          <ThemeButton dark={dark} toggleTheme={toggleTheme}/>
          <div className="account" ref={accountRef}>
            <button
              ref={accountButtonRef}
              type="button"
              className="avatar"
              aria-label={`Opções da conta de ${profile.name}`}
              aria-expanded={accountMenuOpen}
              aria-controls="account-menu"
              onClick={() => setAccountMenuOpen((open) => !open)}
            >{initials}</button>
            {accountMenuOpen && <div id="account-menu" className="account-panel panel">
              <strong>{profile.name}</strong><span>{isManager ? 'Gestor' : 'Colaborador'} · {profile.organizationName}</span>
              <button type="button" className="secondary-button" onClick={() => void logout()}><Icon name="exit"/>Sair da conta</button>
            </div>}
          </div>
        </div>
      </header>
      <div className="content" id="main-content" tabIndex={-1} ref={content}>
        {notice && <div className={`notice ${notice.kind}`} role={notice.kind === 'error' ? 'alert' : 'status'}>
          <Icon name={notice.kind === 'success' ? 'check' : 'info'}/>{notice.text}
          <button type="button" className="icon-button" aria-label="Fechar aviso" onClick={() => setNotice(null)}><Icon name="close"/></button>
        </div>}
        {isManager && section === 'dashboard' && <DashboardPage dashboard={dashboard.data} loading={dashboard.loading} error={dashboard.error} period={period} onPeriod={setPeriod} onRetry={dashboard.reload} goRecords={(pending) => navigate('historico', pending)} goEnergy={() => navigate('energia')}/>}
        {isManager && section === 'energia' && <ActivityEntryPage kind="energy" request={request} onCreated={(text) => {
          setNotice({ kind: 'success', text })
          records.reload()
          dashboard.reload()
        }} goRecords={() => navigate('historico', false, 'ENERGIA_ELETRICA')}/>}
        {!isManager && section === 'mobilidade' && <ActivityEntryPage kind="commute" request={request} onCreated={(text) => {
          navigate('historico')
          setNotice({ kind: 'success', text })
        }} goRecords={() => navigate('historico')}/>}
        {section === 'historico' && <RecordsPage
          request={request}
          records={records.data ?? []}
          loading={records.loading}
          error={records.error}
          reload={records.reload}
          onReprocessed={isManager ? dashboard.reload : undefined}
          source={isManager ? recordSource : 'DESLOCAMENTO'}
          onSource={setRecordSource}
          pendingOnly={pendingOnly}
          onPendingOnly={setPendingOnly}
          registerCommute={isManager ? undefined : () => navigate('mobilidade')}
        />}
        {!isManager && section === 'acoes' && <AssignedActionsPage
          request={request}
          actions={assignedActions.data}
          loading={assignedActions.loading}
          error={assignedActions.error}
          onRefresh={assignedActions.reload}
        />}
        {isManager && section === 'fatores' && <FactorsPage request={request}/>}
        {isManager && section === 'metas' && <GoalsActionsPage request={request} data={plans.data} loading={plans.loading} error={plans.error} onRefresh={plans.reload} onSuccess={(text) => {
          setNotice({ kind: 'success', text })
          plans.reload()
        }}/>}
        {isManager && section === 'equipe' && <MembersPage request={request} path={membersPath} organizationName={profile.organizationName} members={members.data} loading={members.loading} listError={members.error} reload={members.reload} onCreated={() => {
          members.reload()
          plans.reload()
        }}/>}
      </div>
    </main>
  </div>
}

function useResource<T>(load: ((signal: AbortSignal) => Promise<T>) | null) {
  const [revision, setRevision] = useState(0)
  const [result, setResult] = useState<{ load: NonNullable<typeof load>; revision: number; data: T | null; error: string | null } | null>(null)

  useEffect(() => {
    if (!load) return
    const controller = new AbortController()
    const complete = (data: T | null, error: string | null) => {
      if (!controller.signal.aborted) setResult({ load, revision, data, error })
    }
    void load(controller.signal).then((data) => complete(data, null), (error: unknown) => complete(null, errorMessage(error)))
    return () => controller.abort()
  }, [load, revision])

  const current = result?.load === load ? result : null
  return {
    data: current?.data ?? null,
    error: current?.error ?? null,
    loading: load !== null && current?.revision !== revision,
    reload: () => setRevision((value) => value + 1),
  }
}

function ThemeButton({ dark, toggleTheme }: ThemeProps) {
  return <button className="icon-button theme-button" onClick={toggleTheme} type="button" aria-label={dark ? 'Ativar modo claro' : 'Ativar modo escuro'}>
    <Icon name={dark ? 'sun' : 'moon'}/>
  </button>
}

function Login({ onLogin, expired, dark, toggleTheme }: ThemeProps & { onLogin: (session: Session) => void; expired: boolean }) {
  const [registering, setRegistering] = useState(false)
  const [success, setSuccess] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const [organization, setOrganization] = useState('')
  const [memberships, setMemberships] = useState<Membership[]>([])
  const [error, setError] = useState(expired ? 'Sua sessão expirou. Entre novamente.' : '')
  const [busy, setBusy] = useState(false)
  const organizationInput = useRef<HTMLSelectElement>(null)

  useEffect(() => {
    document.title = `${registering ? 'Cadastrar empresa' : 'Acesse sua conta'} — Acorde 2.0`
  }, [registering])

  useEffect(() => {
    if (memberships.length) organizationInput.current?.focus()
  }, [memberships])

  async function submit(event: FormEvent) {
    event.preventDefault()
    setBusy(true)
    setError('')
    try {
      const response = await fetch(api + '/auth/web/login', { ...jsonBody('POST', {
        email: email.trim(),
        password,
        ...(organization ? { organizationId: organization } : {}),
      }), credentials: 'same-origin', headers: { 'Content-Type': 'application/json', 'X-Acorde-Request': '1' } })
      if (response.status === 409) {
        const data = await response.json() as ApiError
        setMemberships(data.memberships ?? [])
        setError(data.message ?? 'Selecione uma organização.')
        return
      }
      onLogin(await readJson<Session>(response))
    } catch (reason) {
      setError(errorMessage(reason))
    } finally {
      setBusy(false)
    }
  }

  async function register(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (busy) return
    const fields = new FormData(event.currentTarget)
    const password = String(fields.get('password'))
    const organizationName = String(fields.get('organizationName')).trim()
    const managerName = String(fields.get('managerName')).trim()
    if (!organizationName || !managerName || !password.trim() || new TextEncoder().encode(password).length > 72) {
      setError('Confira os nomes e use uma senha com até 72 bytes.')
      return
    }
    if (password !== fields.get('confirmPassword')) {
      setError('As senhas informadas não coincidem.')
      return
    }
    setBusy(true)
    setError('')
    try {
      const newEmail = String(fields.get('email')).trim()
      const response = await fetch(api + '/organizations', { ...jsonBody('POST', { organizationName, managerName, email: newEmail, password }), headers: { 'Content-Type': 'application/json', 'X-Acorde-Request': '1' } })
      if (!response.ok) await readJson(response)
      setEmail(newEmail)
      setPassword('')
      setRegistering(false)
      setSuccess('Empresa cadastrada. Entre com seu e-mail e senha de gestor.')
    } catch (reason) {
      setError(errorMessage(reason))
    } finally {
      setBusy(false)
    }
  }

  return <main className="login-shell">
    <section className="login-visual" aria-label="Acorde">
      <img className="login-logo" src={inverseBrand} alt="Acorde"/>
      <div className="login-brand">
        <span className="eyebrow">Gestão em sintonia</span>
        <p className="login-headline">Dados que orientam.<br/>Ações que transformam.</p>
        <p>Monitore fontes da pegada de carbono operacional e organize os próximos passos da sua equipe.</p>
        <div className="login-pillars">
          <div><Icon name="energy"/><span>Energia elétrica</span></div>
          <div><Icon name="car"/><span>Mobilidade</span></div>
          <div><Icon name="goals"/><span>Metas e ações</span></div>
        </div>
      </div>
      <p className="login-footnote">Clareza para acompanhar. Colaboração para agir.</p>
    </section>
    <section className="login-form-side">
      <div className="login-theme"><AccessibilityButton/><ThemeButton dark={dark} toggleTheme={toggleTheme}/></div>
      {registering ? <form className="panel login-form" onSubmit={(event) => void register(event)}>
        <img className="compact-brand" src={dark ? inverseBrand : brand} alt="Acorde"/>
        <div><h1>Cadastrar empresa</h1><p>Crie a empresa e sua conta de gestor.</p></div>
        <fieldset disabled={busy}>
          <label htmlFor="register-company">Nome da empresa</label>
          <input id="register-company" name="organizationName" maxLength={160} required/>
          <label htmlFor="register-name">Nome do gestor</label>
          <input id="register-name" name="managerName" autoComplete="name" maxLength={160} required/>
          <label htmlFor="register-email">E-mail do gestor</label>
          <input id="register-email" name="email" type="email" autoComplete="email" maxLength={255} required/>
          <label htmlFor="register-password">Senha</label>
          <input id="register-password" name="password" type="password" autoComplete="new-password" minLength={12} maxLength={72} required aria-describedby="register-password-help"/>
          <small id="register-password-help">Use pelo menos 12 caracteres e até 72 bytes.</small>
          <label htmlFor="register-confirm">Confirmar senha</label>
          <input id="register-confirm" name="confirmPassword" type="password" autoComplete="new-password" required/>
        </fieldset>
        {error && <div className="form-error" role="alert">{error}</div>}
        <button className="primary-button" disabled={busy}>{busy ? 'Cadastrando…' : 'Cadastrar empresa'}</button>
        <button type="button" className="secondary-button" disabled={busy} onClick={() => { setRegistering(false); setError('') }}>Voltar ao login</button>
      </form> : <form className="panel login-form" onSubmit={(event) => void submit(event)}>
        <img className="compact-brand" src={dark ? inverseBrand : brand} alt="Acorde"/>
        <div><h1>Acesse sua conta</h1><p>Entre para acessar o Acorde pela sua organização.</p></div>
        <fieldset disabled={busy}>
          <label htmlFor="login-email">E-mail</label>
          <input id="login-email" autoComplete="username" type="email" required value={email} onChange={(event) => {
            setEmail(event.target.value)
            setMemberships([])
            setOrganization('')
          }} placeholder="seu.email@organizacao.com"/>
          <label htmlFor="login-password">Senha</label>
          <div className="password-field">
            <input id="login-password" autoComplete="current-password" type={showPassword ? 'text' : 'password'} required value={password} onChange={(event) => setPassword(event.target.value)}/>
            <button type="button" className="icon-button" aria-label={showPassword ? 'Ocultar senha' : 'Mostrar senha'} aria-pressed={showPassword} onClick={() => setShowPassword(!showPassword)}>
              <Icon name={showPassword ? 'eyeOff' : 'eye'}/>
            </button>
          </div>
          {memberships.length > 0 && <>
            <label htmlFor="login-org">Organização</label>
            <select id="login-org" ref={organizationInput} value={organization} onChange={(event) => setOrganization(event.target.value)} required>
              <option value="">Selecione uma organização</option>
              {memberships.map((item) => <option value={item.organizationId} key={item.organizationId}>{item.organizationName} · {item.role}</option>)}
            </select>
          </>}
        </fieldset>
        {error && <div className="form-error" role="alert">{error}</div>}
        {success && <div className="notice success" role="status">{success}</div>}
        <button className="primary-button" disabled={busy}>{busy ? 'Entrando…' : 'Entrar'}</button>
        <button type="button" className="secondary-button" disabled={busy} onClick={() => { setRegistering(true); setError(''); setSuccess('') }}>Cadastrar empresa</button>
      </form>}
    </section>
  </main>
}
