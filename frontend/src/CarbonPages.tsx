import { useEffect, useRef, useState } from 'react'
import type { FormEvent } from 'react'
import { ConfirmDialog } from './accessibility'
import { errorMessage, jsonBody, readJson } from './api'
import type { Activity, ActivityInputs, Request } from './api'
import { Empty, Icon, Info, PageHeading, Status } from './ui'
import { formatDate, formatNumber, MAX_ACTIVITY_DATE, MIN_DATE, sourceName, sources } from './format'
import type { SourceFilter } from './format'

const commuteModes = {
  ONIBUS: 'Ônibus',
  METRO: 'Metrô',
  TREM: 'Trem',
  CARRO: 'Carro',
  MOTO: 'Moto',
  BICICLETA: 'Bicicleta sem motor',
  A_PE: 'A pé',
}

const fuels = {
  GASOLINA: 'Gasolina', ETANOL: 'Etanol', DIESEL: 'Diesel', BIODIESEL: 'Biodiesel',
  GNV: 'GNV', ELETRICO: 'Eletricidade', HIDROGENIO: 'Hidrogênio',
}

function EnergyRegionSelect({ request, value, onChange }: { request: Request; value: string; onChange: (value: string) => void }) {
  const [regions, setRegions] = useState<string[]>([])
  const [error, setError] = useState('')
  useEffect(() => {
    const controller = new AbortController()
    void request('/factors/energy-regions', { signal: controller.signal }).then(readJson<string[]>)
      .then((items) => { if (!controller.signal.aborted) setRegions(items) })
      .catch((reason: unknown) => { if (!controller.signal.aborted) setError(errorMessage(reason)) })
    return () => controller.abort()
  }, [request])
  return <label className="field">Rede elétrica *
    <select name="region" required value={regions.includes(value) ? value : ''} onChange={(event) => onChange(event.target.value)}>
      <option value="">Selecione uma rede</option>
      {value && !regions.includes(value) && <option value={value} disabled>{value} · indisponível</option>}
      {regions.map((region) => <option value={region} key={region}>{region}</option>)}
    </select>
    {error && <span role="alert">{error}</span>}
  </label>
}

function TransportFields({ inputs }: { inputs?: ActivityInputs | null }) {
  const [mode, setMode] = useState(inputs?.mode ?? '')
  const motorized = mode !== '' && mode !== 'BICICLETA' && mode !== 'A_PE'
  return <>
    <label className="field">Modalidade *
      <select name="mode" required value={mode} onChange={(event) => setMode(event.target.value)}>
        <option value="" disabled>Selecione a modalidade</option>
        {Object.entries(commuteModes).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
      </select>
    </label>
    {motorized && <label className="field">Combustível ou propulsão
      <select name="fuel" defaultValue={inputs?.fuel ?? ''}>
        <option value="">Não informado</option>
        {Object.entries(fuels).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
      </select>
    </label>}
    {(mode === 'CARRO' || mode === 'MOTO') && <label className="field">Ocupação com condutor
      <input name="occupancy" type="number" min="1" step="0.0001" defaultValue={inputs?.occupancy ?? ''}/>
    </label>}
    <label className="field">Distância de ida e volta (km) *
      <input name="distance" type="number" min="0.000001" step="0.000001" defaultValue={inputs?.roundTripDistanceKm ?? ''} required/>
    </label>
    <label className="field">Dias com deslocamento *
      <input name="days" type="number" min="0.0001" step="0.0001" defaultValue={inputs?.commutingDays ?? ''} required/>
    </label>
  </>
}

function activityPayload(fields: FormData, commute: boolean) {
  return {
    periodStart: fields.get('periodStart'),
    periodEnd: fields.get('periodEnd'),
    region: String(fields.get('region')).trim(),
    ...(commute ? {
      mode: fields.get('mode'),
      fuel: fields.get('fuel') || null,
      occupancy: fields.get('occupancy') || null,
      roundTripDistanceKm: fields.get('distance'),
      commutingDays: fields.get('days'),
    } : { consumptionKwh: fields.get('consumption') }),
  }
}

export function ActivityEntryPage({ request, kind, onCreated, goRecords }: {
  request: Request
  kind: 'energy' | 'commute'
  onCreated: (message: string) => void
  goRecords: () => void
}) {
  const commute = kind === 'commute'
  const [start, setStart] = useState('')
  const [end, setEnd] = useState('')
  const [region, setRegion] = useState('SIN')
  const [energyFactors, setEnergyFactors] = useState<Factor[] | null>(null)
  const [factorError, setFactorError] = useState('')
  const [selectedFactor, setSelectedFactor] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [formVersion, setFormVersion] = useState(0)
  const idempotencyKey = useRef<string | null>(null)

  useEffect(() => {
    if (commute || !start || !end || !region.trim() || end < start) return
    const controller = new AbortController()
    const query = new URLSearchParams({ region: region.trim(), start, end })
    void request('/factors/energy-choices?' + query, { signal: controller.signal }).then(readJson<Factor[]>).then((factors) => {
      if (!controller.signal.aborted) { setEnergyFactors(factors); setSelectedFactor(factors.find((factor) => factor.sintetico)?.id ?? ''); setFactorError('') }
    }).catch(() => {
      if (!controller.signal.aborted) { setEnergyFactors(null); setFactorError('Não foi possível consultar os fatores disponíveis.') }
    })
    return () => controller.abort()
  }, [commute, start, end, region, request])

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const form = event.currentTarget
    const fields = new FormData(form)
    setBusy(true)
    setError(null)
    try {
      idempotencyKey.current ??= crypto.randomUUID()
      const activity = {
        idempotencyKey: idempotencyKey.current,
        ...activityPayload(fields, commute),
        ...(!commute && selectedFactor ? { factorId: selectedFactor } : {}),
      }
      const path = commute ? '/carbon/activities/commutes' : '/carbon/activities/energy'
      const record = await readJson<Activity>(await request(path, jsonBody('POST', activity)))
      const message = record.emissionsKgCo2e === null
        ? `Registro salvo com cálculo pendente. ${record.justification ?? ''}`.trim()
        : `Emissão estimada registrada — ${formatNumber(record.emissionsKgCo2e)} kg CO₂e.`
      idempotencyKey.current = null
      form.reset()
      setFormVersion((version) => version + 1)
      setStart('')
      setEnd('')
      setRegion('SIN')
      setEnergyFactors(null)
      setSelectedFactor('')
      onCreated(message)
    } catch (error) {
      setError(errorMessage(error))
    } finally {
      setBusy(false)
    }
  }

  return <>
    <PageHeading title={commute ? 'Registrar deslocamento' : 'Energia elétrica'} description={commute
      ? 'Informe seus deslocamentos entre casa e trabalho no período.'
      : 'Registre o consumo elétrico da organização para o período informado.'}>
      <button className="secondary-button" onClick={goRecords}>Ver histórico</button>
    </PageHeading>
    <div className="form-layout">
      <form className="panel data-form" onSubmit={(event) => void submit(event)} onChange={() => { idempotencyKey.current = null }}>
        <div className="form-title"><span className="metric-icon"><Icon name={commute ? 'car' : 'energy'}/></span><div><h2>Novo registro</h2><p className="muted">Campos com * são obrigatórios.</p></div></div>
        <fieldset className="form-grid" disabled={busy}>
          {commute ? <TransportFields key={formVersion}/> : <label className="field">Consumo (kWh) *<input name="consumption" type="number" min="0.000001" step="0.000001" required placeholder="Ex.: 1250,5"/></label>}
          {commute ? <label className="field">Região *<input name="region" required maxLength={160} placeholder="Ex.: BR-SP"/></label> :
            <EnergyRegionSelect request={request} value={region} onChange={(value) => { setRegion(value); setEnergyFactors(null); setSelectedFactor('') }}/>}
          <label className="field">Início do período *<input name="periodStart" type="date" required value={start} onChange={(event) => { setStart(event.target.value); setEnergyFactors(null); setSelectedFactor('') }} min={MIN_DATE} max={end || MAX_ACTIVITY_DATE}/></label>
          <label className="field">Fim do período *<input name="periodEnd" type="date" required value={end} onChange={(event) => { setEnd(event.target.value); setEnergyFactors(null); setSelectedFactor('') }} min={start || MIN_DATE} max={MAX_ACTIVITY_DATE}/></label>
        </fieldset>
        {!commute && <div className="info-banner" aria-live="polite"><Icon name="info"/><div>
          <strong>Fator para a rede e o período</strong>
          {!start || !end || !region.trim() ? <p>Informe a rede e o período para consultar.</p> : factorError ? <p>{factorError}</p> : energyFactors === null ? <p>Consultando fatores…</p> : energyFactors.length === 0 ? <p>Nenhum fator disponível para esta rede e período.</p> : <label className="field">Selecione o fator<select required value={selectedFactor} onChange={(event) => setSelectedFactor(event.target.value)}><option value="">Selecione um fator</option>{energyFactors.map((factor) => <option key={factor.id} value={factor.id}>{factor.sintetico ? 'Teste sintético' : 'Aprovado'} · {factor.fonte} · {formatNumber(factor.valor)} kg CO₂e/kWh · {formatDate(factor.valido_desde)}{factor.valido_ate ? ` a ${formatDate(factor.valido_ate)}` : ' em diante'}</option>)}</select></label>}
          {energyFactors?.find((factor) => factor.id === selectedFactor) && <p>{energyFactors.find((factor) => factor.id === selectedFactor)?.premissas}</p>}
        </div></div>}
        {error && <p className="form-error" role="alert">{error}</p>}
        <div className="form-actions"><button className="primary-button" disabled={busy || (!commute && !selectedFactor)}>{busy ? 'Salvando…' : 'Salvar registro'}</button></div>
      </form>
      <aside className="panel calc-card">
        <span className="metric-icon"><Icon name="info"/></span>
        <h2>Cálculo automático</h2>
        <p>{commute
          ? 'A estimativa usa distância, dias e o fator da modalidade. Caminhada e bicicleta sem motor têm zero operacional direto.'
          : 'Escolha um fator compatível com a rede e todo o período de consumo.'}</p>
        <div className="calc-equation">E = Q × FE</div>
        <p>Sem fator compatível, o registro permanece pendente.</p>
      </aside>
    </div>
  </>
}

const historySources = ['all', 'DESLOCAMENTO', 'ENERGIA_ELETRICA'] as const satisfies readonly SourceFilter[]

export function RecordsPage({ request, records, loading, error, reload, onReprocessed, source, onSource, pendingOnly, onPendingOnly, registerCommute }: {
  request: Request
  records: Activity[]
  loading: boolean
  error: string | null
  reload: () => void
  onReprocessed?: () => void
  source: SourceFilter
  onSource: (source: SourceFilter) => void
  pendingOnly: boolean
  onPendingOnly: (value: boolean) => void
  registerCommute?: () => void
}) {
  const [selected, setSelected] = useState<Activity | null>(null)
  const visible = records.filter((item) => (source === 'all' || item.category === source) && (!pendingOnly || item.state === 'PENDENTE'))

  return <>
    <PageHeading title="Histórico" description={registerCommute
      ? 'Consulte seus deslocamentos e as estimativas com fatores fictícios.'
      : 'Consulte os registros da organização e suas estimativas.'}>
      {registerCommute && <button className="primary-button" onClick={registerCommute}><Icon name="plus"/>Registrar deslocamento</button>}
      <button className="secondary-button" onClick={reload} disabled={loading}><Icon name="refresh"/>Atualizar</button>
    </PageHeading>
    <div className="record-filters">
      {!registerCommute && <div className="switcher" role="group" aria-label="Fonte dos registros">
        {historySources.map((category) => <button key={category} type="button" aria-pressed={source === category} onClick={() => onSource(category)}>
          {category === 'all' ? 'Todos' : sourceName(category)}
        </button>)}
      </div>}
      <label className="record-pending-filter">
        <input type="checkbox" checked={pendingOnly} onChange={(event) => onPendingOnly(event.target.checked)}/>
        Somente pendentes
      </label>
    </div>
    {error ? <p className="form-error" role="alert">{error}</p>
      : loading && records.length === 0 ? <div className="panel loading-state" role="status">Carregando registros…</div>
      : visible.length === 0 ? <div className="panel"><Empty icon="cloud" title={pendingOnly ? 'Nenhum registro pendente' : 'Nenhum registro disponível'}/></div>
      : <div className="panel table-wrap" tabIndex={0} role="region" aria-label="Registros de emissão">
        <table>
          <caption className="sr-only">Histórico de atividades e estimativas de emissão</caption>
          <thead><tr><th scope="col">Fonte</th><th scope="col">Período</th><th scope="col">Quantidade</th><th scope="col">Estado</th><th scope="col">Emissões</th><th scope="col">Cálculo</th></tr></thead>
          <tbody>{visible.map((item) => <tr key={item.id}>
            <td><strong>{sourceName(item.category)}</strong></td>
            <td>{formatDate(item.periodStart)} a {formatDate(item.periodEnd)}</td>
            <td>{formatNumber(item.quantity)} {item.unit}</td>
            <td><Status state={item.state}/></td>
            <td>{item.emissionsKgCo2e === null ? '—' : `${formatNumber(item.emissionsKgCo2e)} kg CO₂e`}</td>
            <td><button className="link-button" aria-label={`Ver revisões de ${sourceName(item.category)}, ${formatDate(item.periodStart)} a ${formatDate(item.periodEnd)}`} onClick={() => setSelected(item)}>Ver revisões</button></td>
          </tr>)}</tbody>
        </table>
      </div>}
    <Info>
      {!registerCommute && source === 'DESLOCAMENTO' && 'Cada colaborador registra o próprio deslocamento pela Web ou pelo app Acorde. '}
      Uma estimativa depende de fator compatível com fonte, unidade, região e período.
    </Info>
    {selected && <CalculationDialog request={request} activity={selected} onClose={() => setSelected(null)} onDeleted={() => {
      setSelected(null)
      reload()
      onReprocessed?.()
    }} onReprocessed={(updated) => {
      setSelected(updated)
      reload()
      onReprocessed?.()
    }}/>}
  </>
}

type Calculation = {
  revision: number
  factorId: string | null
  factorValue: number | null
  factorSource: string | null
  factorVersion: string | null
  factorScope: string | null
  factorRegion: string | null
  factorAssumptions: string | null
  factorActivityUnit: string | null
  emissionsKgCo2e: number | null
  state: string
  current: boolean
  justification: string | null
  mode?: string
  fuel?: string
  occupancy?: number
  factorQuantity?: number | null
  factorValidFrom?: string
  factorValidTo?: string
  factorSourceUrl?: string
  factorSourceReference?: string
  factorBoundary?: string
  factorGases?: string
  factorMethod?: string
  roundTripDistanceKm?: number
  commutingDays?: number
}

function CalculationDialog({ request, activity, onClose, onDeleted, onReprocessed }: {
  request: Request; activity: Activity; onClose: () => void; onDeleted: () => void; onReprocessed: (activity: Activity) => void
}) {
  const dialog = useRef<HTMLDialogElement>(null)
  const [revisions, setRevisions] = useState<Calculation[] | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [reprocessError, setReprocessError] = useState<string | null>(null)
  const [reprocessing, setReprocessing] = useState(false)
  const [notice, setNotice] = useState<string | null>(null)
  const [editing, setEditing] = useState(false)
  const [confirmDelete, setConfirmDelete] = useState(false)
  const [editRegion, setEditRegion] = useState(activity.inputs?.region ?? '')
  const commute = activity.category === 'DESLOCAMENTO'

  useEffect(() => {
    const previousFocus = document.activeElement instanceof HTMLElement ? document.activeElement : null
    dialog.current?.showModal()
    return () => { requestAnimationFrame(() => previousFocus?.focus()) }
  }, [])

  useEffect(() => {
    const controller = new AbortController()
    void request(`/carbon/activities/${activity.id}/calculations`, { signal: controller.signal })
      .then(readJson<Calculation[]>)
      .then(
        (items) => { if (!controller.signal.aborted) { setError(null); setRevisions(items) } },
        (reason: unknown) => { if (!controller.signal.aborted) setError(errorMessage(reason)) },
      )
    return () => controller.abort()
  }, [activity.id, activity.revision, request])

  async function updateActivity(fields?: FormData) {
    setReprocessing(true)
    setReprocessError(null)
    setNotice(null)
    try {
      const path = `/carbon/activities/${activity.id}`
      const response = fields
        ? await request(path, jsonBody('PUT', activityPayload(fields, commute)))
        : await request(path + '/reprocess', { method: 'POST' })
      const updated = await readJson<Activity>(response)
      onReprocessed(updated)
      setEditing(false)
      setNotice(updated.emissionsKgCo2e === null
        ? updated.justification ?? 'O cálculo continua pendente.'
        : `Emissão estimada atualizada — ${formatNumber(updated.emissionsKgCo2e)} kg CO₂e.`)
    } catch (reason) {
      setReprocessError(errorMessage(reason))
    } finally {
      setReprocessing(false)
    }
  }

  async function deleteActivity() {
    setReprocessing(true)
    setReprocessError(null)
    try {
      const response = await request(`/carbon/activities/${activity.id}`, { method: 'DELETE' })
      if (!response.ok) await readJson(response)
      setConfirmDelete(false)
      onDeleted()
    } catch (reason) {
      setReprocessError(errorMessage(reason))
      setConfirmDelete(false)
    } finally {
      setReprocessing(false)
    }
  }

  return <dialog ref={dialog} className="panel detail-dialog" aria-labelledby="calculation-title" onClose={onClose} onCancel={(event) => {
    if (reprocessing) event.preventDefault()
  }}>
    <form method="dialog" className="dialog-heading">
      <div><h2 id="calculation-title">Revisões do cálculo</h2><p className="muted">{sourceName(activity.category)} · {formatDate(activity.periodStart)} a {formatDate(activity.periodEnd)}</p></div>
      <button className="secondary-button" disabled={reprocessing}>Fechar</button>
    </form>
    {activity.canReprocess && !editing && <div className="form-actions">
      {activity.inputs && <button className="secondary-button" disabled={reprocessing} onClick={() => {
        setReprocessError(null)
        setEditing(true)
      }}>Editar dados</button>}
      <button type="button" className="secondary-button" disabled={reprocessing} onClick={() => setConfirmDelete(true)}>Excluir registro</button>
      {activity.state === 'PENDENTE' && <button className="primary-button" disabled={reprocessing} onClick={() => void updateActivity()}>
        {reprocessing ? 'Recalculando…' : 'Recalcular estimativa'}
      </button>}
    </div>}
    {editing && activity.inputs && <form className="data-form" onSubmit={(event) => {
      event.preventDefault()
      void updateActivity(new FormData(event.currentTarget))
    }}>
      <fieldset className="form-grid" disabled={reprocessing}>
        {commute ? <TransportFields inputs={activity.inputs}/> :
          <label className="field">Consumo (kWh)<input name="consumption" type="number" min="0.000001" step="0.000001" defaultValue={activity.quantity} required/></label>}
        {commute ? <label className="field">Região<input name="region" maxLength={160} defaultValue={activity.inputs.region ?? ''} required/></label> : <EnergyRegionSelect request={request} value={editRegion} onChange={setEditRegion}/>}
        <label className="field">Início do período<input name="periodStart" type="date" defaultValue={activity.periodStart} min={MIN_DATE} max={MAX_ACTIVITY_DATE} required/></label>
        <label className="field">Fim do período<input name="periodEnd" type="date" defaultValue={activity.periodEnd} min={MIN_DATE} max={MAX_ACTIVITY_DATE} required/></label>
      </fieldset>
      <div className="form-actions">
        <button type="button" className="secondary-button" disabled={reprocessing} onClick={() => setEditing(false)}>Cancelar</button>
        <button className="primary-button" disabled={reprocessing}>{reprocessing ? 'Salvando…' : 'Salvar e recalcular'}</button>
      </div>
    </form>}
    {notice && <p role="status">{notice}</p>}
    {reprocessError && <p className="form-error" role="alert">{reprocessError}</p>}
    {error ? <p className="form-error" role="alert">{error}</p> : revisions === null
      ? <p role="status">Carregando revisões…</p>
      : revisions.length === 0 ? <p>{activity.justification ?? 'Nenhuma revisão disponível.'}</p>
      : revisions.map((revision) => <section className="revision-card" key={revision.revision}>
        <div className="card-heading"><h3>Revisão {revision.revision}{revision.current ? ' · vigente' : ''}</h3><Status state={revision.state}/></div>
        {revision.emissionsKgCo2e !== null && <p><strong>{formatNumber(revision.emissionsKgCo2e)} kg CO₂e</strong></p>}
        {revision.factorId && <dl className="detail-list">
          <dt>Fator</dt><dd>{revision.factorValue === null ? '—' : formatNumber(revision.factorValue)} kg CO₂e / {revision.factorActivityUnit}</dd>
          <dt>Fonte e versão</dt><dd>{revision.factorSource} · {revision.factorVersion}</dd>
          <dt>Escopo e região</dt><dd>{revision.factorScope?.replace('_', ' ')} · {revision.factorRegion}</dd>
          {revision.factorQuantity != null && <><dt>Quantidade aplicada</dt><dd>{Number(revision.factorQuantity).toLocaleString('pt-BR', { maximumFractionDigits: 12 })} {revision.factorActivityUnit}</dd></>}
          {revision.mode && <><dt>Modalidade</dt><dd>{commuteModes[revision.mode as keyof typeof commuteModes] ?? revision.mode}{revision.fuel && ` · ${fuels[revision.fuel as keyof typeof fuels] ?? revision.fuel}`}{revision.occupancy && ` · ${formatNumber(revision.occupancy)} ocupantes`}</dd></>}
          {revision.roundTripDistanceKm != null && revision.commutingDays != null &&
            <><dt>Distância e dias</dt><dd>{formatNumber(revision.roundTripDistanceKm)} km de ida e volta × {formatNumber(revision.commutingDays)} dias</dd></>}
          {revision.factorValidFrom && <><dt>Validade do fator</dt><dd>{formatDate(revision.factorValidFrom)} a {revision.factorValidTo ? formatDate(revision.factorValidTo) : 'sem fim definido'}</dd></>}
          {revision.factorMethod && <><dt>Método e cobertura</dt><dd>{revision.factorMethod} · {revision.factorGases}
            {revision.factorBoundary === 'OPERACIONAL_DIRETA' && ' · Somente propulsão, sem ciclo de vida'}</dd></>}
          {revision.factorSourceUrl && <><dt>Referência</dt><dd><a className="external-link" href={revision.factorSourceUrl} target="_blank" rel="noreferrer">{revision.factorSourceReference ?? 'Abrir fonte'} <Icon name="external"/><span className="sr-only">(abre em nova aba)</span></a></dd></>}
          {revision.factorAssumptions && <><dt>Premissas</dt><dd>{revision.factorAssumptions}</dd></>}
        </dl>}
        {revision.justification && <p className="muted">{revision.justification}</p>}
      </section>)}
    <ConfirmDialog
      open={confirmDelete}
      title="Excluir registro de emissão"
      message="Excluir este registro de emissão? Ele deixará de aparecer no histórico e nos totais."
      confirmLabel="Excluir registro"
      busy={reprocessing}
      onCancel={() => setConfirmDelete(false)}
      onConfirm={() => void deleteActivity()}
    />
  </dialog>
}

type Factor = {
  id: string
  escopo: string
  valor: number
  unidade_atividade: string
  unidade_resultado: string
  fonte: string
  versao: string
  valido_desde: string
  valido_ate: string | null
  regiao: string
  premissas: string
  categoria: string
  modalidade?: string
  combustivel?: string
  metodo?: string
  gases?: string
  fonte_url?: string
  referencia_fonte?: string
  sintetico?: boolean
}

export function FactorsPage({ request }: { request: Request }) {
  const [factors, setFactors] = useState<Factor[] | null>(null)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [showAll, setShowAll] = useState(false)
  const [showAdd, setShowAdd] = useState(false)
  const [allFactors, setAllFactors] = useState<ManagedFactor[] | null>(null)
  const [catalogRevision, setCatalogRevision] = useState(0)

  useEffect(() => {
    if (!showAll) return
    const controller = new AbortController()
    void request('/factors/catalog', { signal: controller.signal }).then(readJson<ManagedFactor[]>)
      .then((items) => { if (!controller.signal.aborted) setAllFactors(items) })
      .catch((reason: unknown) => { if (!controller.signal.aborted) setError(errorMessage(reason)) })
    return () => controller.abort()
  }, [request, showAll, catalogRevision])

  async function search(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const fields = new FormData(event.currentTarget)
    const query = new URLSearchParams({
      category: String(fields.get('category')),
      region: String(fields.get('region')).trim(),
      date: String(fields.get('date')),
    })
    setBusy(true)
    setError(null)
    setFactors(null)
    try {
      setFactors(await readJson<Factor[]>(await request('/factors?' + query)))
    } catch (error) {
      setError(errorMessage(error))
    } finally {
      setBusy(false)
    }
  }

  return <>
    <PageHeading title="Fatores de emissão" description="Consulte o catálogo e cadastre fatores para revisão.">
      <button type="button" className="secondary-button" aria-pressed={showAll} onClick={() => setShowAll(!showAll)}>{showAll ? 'Ocultar fatores' : 'Ver todos os fatores'}</button>
      <button type="button" className="primary-button" aria-pressed={showAdd} onClick={() => setShowAdd(!showAdd)}>{showAdd ? 'Fechar cadastro' : 'Adicionar fator'}</button>
      <a className="secondary-button" href="#catalog-admin-title">Revisar e aprovar</a>
    </PageHeading>
    {showAdd && <FactorAddForm request={request} onAdded={() => { setCatalogRevision((value) => value + 1); setShowAll(true) }}/>}
    {showAll && <section className="panel factor-card" aria-labelledby="all-factors-title">
      <h2 id="all-factors-title">Todos os fatores cadastrados</h2>
      {allFactors === null ? <p role="status">Carregando fatores…</p> : allFactors.length === 0 ? <p>Nenhum fator cadastrado.</p> : allFactors.map((factor) => <article className="revision-card" key={factor.id}>
        <div className="card-heading"><h3>{factor.fonte} · {factor.versao}</h3><span className="status">{factor.status}</span></div>
        <FactorDetails factor={factor}/>
      </article>)}
    </section>}
    <form className="panel data-form" onSubmit={(event) => void search(event)}>
      <fieldset className="form-grid factor-filters" disabled={busy}>
        <div className="field">
          <label htmlFor="factor-category">Fonte</label>
          <select id="factor-category" name="category">{sources.map((item) => <option key={item.category} value={item.category}>{item.name}</option>)}</select>
        </div>
        <label className="field">Rede ou região<input name="region" required maxLength={160} placeholder="Ex.: SIN ou BR-SP"/></label>
        <label className="field">Data<input name="date" type="date" required/></label>
        <button className="primary-button">{busy ? 'Consultando…' : 'Consultar fatores'}</button>
      </fieldset>
    </form>
    {error && <p className="form-error" role="alert">{error}</p>}
    {factors?.length === 0 && <div className="panel"><Empty icon="layers" title="Nenhum fator encontrado">Confira a fonte, a região e a data da consulta.</Empty></div>}
    {factors?.map((factor) => <article className="panel factor-card" key={factor.id}>
      <div className="card-heading"><h2>{factor.fonte}</h2><span className="status">Versão {factor.versao}</span></div>
      <FactorDetails factor={factor}/>
    </article>)}
    <FactorCatalogAdmin request={request} revision={catalogRevision} onChanged={() => setCatalogRevision((value) => value + 1)}/>
  </>
}

function FactorAddForm({ request, onAdded }: { request: Request; onAdded: () => void }) {
  const [category, setCategory] = useState('ENERGIA_ELETRICA')
  const [unit, setUnit] = useState('passageiro-km')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (busy) return
    const form = event.currentTarget
    const fields = new FormData(form)
    const energy = category === 'ENERGIA_ELETRICA'
    const factor = {
      id: crypto.randomUUID(), category, region: String(fields.get('region')).trim(),
      unit: energy ? 'kWh' : unit, value: fields.get('value'),
      validFrom: fields.get('validFrom'), validTo: fields.get('validTo'),
      source: String(fields.get('source')).trim(), sourceUrl: String(fields.get('sourceUrl')).trim(),
      sourceReference: String(fields.get('sourceReference')).trim(), version: String(fields.get('version')).trim(),
      gases: String(fields.get('gases')).trim(), assumptions: String(fields.get('assumptions')).trim(),
      method: energy ? 'LOCATION_BASED' : unit === 'passageiro-km' ? 'DISTANCIA_PASSAGEIRO' : 'DISTANCIA_VEICULO_ALOCADA',
      ...(!energy && { mode: fields.get('mode'), fuel: fields.get('fuel') || null }),
    }
    setBusy(true)
    setError('')
    setNotice('')
    try {
      await readJson(await request('/factors/manage/imports', jsonBody('POST', { schemaVersion: 1, batch: `CADASTRO-${factor.id}`, factors: [factor] })))
      form.reset()
      setNotice('Fator cadastrado como rascunho para revisão e aprovação.')
      onAdded()
    } catch (reason) { setError(errorMessage(reason)) } finally { setBusy(false) }
  }
  return <form className="panel data-form" onSubmit={(event) => void submit(event)}>
    <h2>Adicionar fator</h2><p className="muted">O fator será enviado para revisão antes de ser usado nos cálculos.</p>
    <fieldset className="form-grid" disabled={busy}>
      <label className="field">Fonte de emissão<select value={category} onChange={(event) => setCategory(event.target.value)}><option value="ENERGIA_ELETRICA">Energia elétrica</option><option value="DESLOCAMENTO">Deslocamento</option></select></label>
      <label className="field">Rede ou região<input name="region" maxLength={160} required placeholder="Ex.: SIN"/></label>
      {category === 'DESLOCAMENTO' && <>
        <label className="field">Modalidade<select name="mode">{Object.entries(commuteModes).filter(([code]) => code !== 'A_PE' && code !== 'BICICLETA').map(([code, label]) => <option key={code} value={code}>{label}</option>)}</select></label>
        <label className="field">Combustível ou propulsão<select name="fuel"><option value="">Não informado</option>{Object.entries(fuels).map(([code, label]) => <option key={code} value={code}>{label}</option>)}</select></label>
        <label className="field">Unidade<select value={unit} onChange={(event) => setUnit(event.target.value)}><option value="passageiro-km">passageiro-km</option><option value="veiculo-km">veículo-km</option></select></label>
      </>}
      <label className="field">Valor (kg CO₂e por {category === 'ENERGIA_ELETRICA' ? 'kWh' : unit})<input name="value" type="number" min="0" step="any" required/></label>
      <label className="field">Válido desde<input name="validFrom" type="date" required/></label><label className="field">Válido até<input name="validTo" type="date" required/></label>
      <label className="field">Fonte<input name="source" maxLength={500} required/></label><label className="field">URL da fonte<input name="sourceUrl" type="url" maxLength={1000} required placeholder="https://"/></label>
      <label className="field">Referência na fonte<input name="sourceReference" maxLength={250} required/></label><label className="field">Versão<input name="version" maxLength={100} required/></label>
      <label className="field">Gases cobertos<input name="gases" maxLength={120} required/></label><label className="field wide-field">Premissas<textarea name="assumptions" maxLength={4000} rows={3} required/></label>
    </fieldset>
    {error && <p className="form-error" role="alert">{error}</p>}{notice && <p role="status">{notice}</p>}
    <div className="form-actions"><button className="primary-button" disabled={busy}>{busy ? 'Salvando…' : 'Enviar para revisão'}</button></div>
  </form>
}

function FactorDetails({ factor }: { factor: Factor }) {
  return <dl className="detail-list">
    <dt>Valor</dt><dd>{Number(factor.valor).toLocaleString('pt-BR', { maximumFractionDigits: 10 })} {factor.unidade_resultado} / {factor.unidade_atividade}
      {factor.sintetico && ' · Demonstração sintética'}</dd>
    <dt>Aplicação</dt><dd>{sourceName(factor.categoria)} · {factor.escopo.replace('_', ' ')} · {factor.regiao === '*' ? 'Todas as regiões' : factor.regiao}
      {factor.modalidade && ` · ${commuteModes[factor.modalidade as keyof typeof commuteModes] ?? factor.modalidade}`}
      {factor.combustivel && ` · ${fuels[factor.combustivel as keyof typeof fuels] ?? factor.combustivel}`}</dd>
    <dt>Validade</dt><dd>{formatDate(factor.valido_desde)} a {factor.valido_ate ? formatDate(factor.valido_ate) : 'sem fim definido'}</dd>
    {factor.metodo && <><dt>Método e cobertura</dt><dd>{factor.metodo} · {factor.gases}</dd></>}
    {factor.fonte_url && <><dt>Referência</dt><dd><a className="external-link" href={factor.fonte_url} target="_blank" rel="noreferrer">{factor.referencia_fonte ?? 'Abrir fonte'} <Icon name="external"/><span className="sr-only">(abre em nova aba)</span></a></dd></>}
    <dt>Premissas</dt><dd>{factor.premissas}</dd>
  </dl>
}

type ManagedFactor = Factor & {
  status: string
  lote: string | null
  regra_operacional: boolean
  referencia_aprovacao: string | null
  motivo_retirada: string | null
}

function FactorCatalogAdmin({ request, revision: externalRevision, onChanged }: { request: Request; revision: number; onChanged: () => void }) {
  const [filter, setFilter] = useState('RASCUNHO')
  const [offset, setOffset] = useState(0)
  const [revision, setRevision] = useState(0)
  const [page, setPage] = useState<{ factors: ManagedFactor[]; hasMore: boolean } | null>(null)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [notice, setNotice] = useState<string | null>(null)

  useEffect(() => {
    const controller = new AbortController()
    const query = new URLSearchParams({ offset: String(offset) })
    if (filter) query.set('status', filter)
    void request('/factors/manage?' + query, { signal: controller.signal })
      .then(readJson<{ factors: ManagedFactor[]; hasMore: boolean }>)
      .then((result) => { if (!controller.signal.aborted) setPage(result) })
      .catch((reason: unknown) => { if (!controller.signal.aborted) setError(errorMessage(reason)) })
    return () => controller.abort()
  }, [request, filter, offset, revision, externalRevision])

  async function run(action: () => Promise<string>) {
    setBusy(true)
    setError(null)
    setNotice(null)
    try {
      setNotice(await action())
      setPage(null)
      setRevision((current) => current + 1)
      onChanged()
    } catch (reason) {
      setError(reason instanceof SyntaxError ? 'O arquivo precisa conter um manifesto JSON válido.' : errorMessage(reason))
    } finally {
      setBusy(false)
    }
  }

  function upload(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const form = event.currentTarget
    const file = new FormData(form).get('manifest')
    if (!(file instanceof File) || file.size === 0 || file.size > 3 * 1024 * 1024) {
      setError('Selecione um manifesto JSON de até 3 MB.')
      return
    }
    void run(async () => {
      const body = await file.text()
      JSON.parse(body)
      const response = await request('/factors/manage/imports', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body })
      const result = await readJson<{ inserted: number; unchanged: number }>(response)
      form.reset()
      setFilter('RASCUNHO')
      setOffset(0)
      return `${result.inserted} rascunhos importados. ${result.unchanged} fatores já cadastrados.`
    })
  }

  function decide(event: FormEvent<HTMLFormElement>, id: string) {
    event.preventDefault()
    const form = event.currentTarget
    const action = (event.nativeEvent as SubmitEvent).submitter?.getAttribute('value')
    if (action !== 'approve' && action !== 'retire') return
    const reference = String(new FormData(form).get('reference')).trim()
    void run(async () => {
      const response = await request(`/factors/manage/${id}/${action}`, jsonBody('POST', { reference }))
      if (!response.ok) await readJson(response)
      form.reset()
      setOffset(0)
      return action === 'approve' ? 'Fator aprovado.' : 'Fator retirado da curadoria.'
    })
  }

  return <section aria-labelledby="catalog-admin-title" className="panel factor-card">
    <h2 id="catalog-admin-title">Revisar e aprovar fatores</h2>
    <form className="data-form" onSubmit={upload}>
      <fieldset className="form-grid" disabled={busy}>
        <label className="field">Manifesto de fatores<input type="file" name="manifest" accept=".json,application/json" required/></label>
        <button className="primary-button">Importar rascunhos</button>
      </fieldset>
    </form>
    {error && <p className="form-error" role="alert">{error}</p>}
    {notice && <p role="status">{notice}</p>}
    <label className="field">Situação do fator
      <select value={filter} disabled={busy} onChange={(event) => {
        setFilter(event.target.value)
        setOffset(0)
        setPage(null)
        setError(null)
      }}>
        <option value="">Todos</option>
        <option value="RASCUNHO">Rascunhos</option>
        <option value="APROVADO">Aprovados</option>
        <option value="RETIRADO">Retirados</option>
        <option value="LEGADO">Legados</option>
      </select>
    </label>
    {page?.factors.length === 0 && <p>Nenhum fator nesta situação.</p>}
    {page?.factors.map((factor) => <article key={factor.id} className="revision-card">
      <div className="card-heading"><h3>{factor.fonte} · {factor.versao}</h3><Status state={factor.status}/></div>
      <FactorDetails factor={factor}/>
      {factor.lote && <p className="muted">Lote {factor.lote}</p>}
      {factor.referencia_aprovacao && <p>Aprovação registrada em {factor.referencia_aprovacao}</p>}
      {factor.motivo_retirada && <p>Motivo da retirada — {factor.motivo_retirada}</p>}
      {!factor.regra_operacional && (factor.status === 'RASCUNHO' || factor.status === 'APROVADO') &&
        <form onSubmit={(event) => decide(event, factor.id)}>
          <label className="field">{factor.status === 'RASCUNHO' ? 'Referência de aprovação ou motivo de retirada' : 'Motivo de retirada'}
            <input name="reference" required maxLength={250} disabled={busy}/>
          </label>
          <div className="form-actions">
            <button className="secondary-button" value="retire" disabled={busy}>Retirar fator</button>
            {factor.status === 'RASCUNHO' && <button className="primary-button" value="approve" disabled={busy}>Aprovar e publicar fator</button>}
          </div>
        </form>}
    </article>)}
    {page && (offset > 0 || page.hasMore) && <div className="form-actions">
      <button className="secondary-button" disabled={offset === 0 || busy} onClick={() => { setPage(null); setOffset(offset - 50) }}>Página anterior</button>
      <button className="secondary-button" disabled={!page.hasMore || busy} onClick={() => { setPage(null); setOffset(offset + 50) }}>Próxima página</button>
    </div>}
  </section>
}
