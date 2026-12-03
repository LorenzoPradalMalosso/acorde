import { useState } from 'react'
import type { FormEvent } from 'react'
import { errorMessage, jsonBody, readJson } from './api'
import type { Member, Request } from './api'
import { Empty, Icon, PageHeading } from './ui'

type Props = {
  request: Request
  path: string
  organizationName: string
  members: Member[] | null
  loading: boolean
  listError: string | null
  reload: () => void
  onCreated: () => void
}

const roleLabel = (role: Member['role']) => role === 'GESTOR' ? 'Gestor' : 'Colaborador'

export function MembersPage({ request, path, organizationName, members, loading, listError, reload, onCreated }: Props) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [showPassword, setShowPassword] = useState(false)

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (busy) return
    const form = event.currentTarget
    const fields = new FormData(form)
    const name = String(fields.get('name')).trim()
    const password = String(fields.get('password'))
    setSuccess('')
    if (!name) {
      setError('Informe o nome do membro.')
      return
    }
    if (!password.trim() || new TextEncoder().encode(password).length > 72) {
      setError('Informe uma senha inicial válida com até 72 bytes.')
      return
    }
    setError('')
    setBusy(true)
    try {
      const member = await readJson<Member>(await request(path, jsonBody('POST', {
        name, email: String(fields.get('email')).trim(), password, role: fields.get('role'),
      })))
      form.reset()
      setShowPassword(false)
      setSuccess(`${member.name} foi cadastrado com o perfil ${roleLabel(member.role)}.`)
      onCreated()
    } catch (reason) {
      setError(errorMessage(reason))
    } finally {
      setBusy(false)
    }
  }

  return <>
    <PageHeading title="Equipe" description={`Cadastre e consulte membros de ${organizationName}.`}/>
    <form className="panel data-form" onSubmit={(event) => void submit(event)}>
      <div className="form-title"><span className="metric-icon"><Icon name="team"/></span><h2>Cadastrar membro</h2></div>
      <fieldset className="form-grid" disabled={busy}>
        <label className="field">Nome<input name="name" autoComplete="off" maxLength={160} required/></label>
        <label className="field">E-mail<input name="email" type="email" autoComplete="off" maxLength={255} required/></label>
        <div className="field">
          <label htmlFor="member-password">Senha inicial</label>
          <div className="password-field">
            <input id="member-password" name="password" type={showPassword ? 'text' : 'password'} autoComplete="new-password" aria-describedby="member-password-help" minLength={12} maxLength={72} required/>
            <button type="button" className="icon-button" aria-label={showPassword ? 'Ocultar senha inicial' : 'Mostrar senha inicial'} onClick={() => setShowPassword(!showPassword)}>
              <Icon name={showPassword ? 'eyeOff' : 'eye'}/>
            </button>
          </div>
          <small id="member-password-help" className="muted">Use pelo menos 12 caracteres e compartilhe a senha por um canal privado.</small>
        </div>
        <div className="field">
          <label htmlFor="member-role">Perfil</label>
          <select id="member-role" name="role" defaultValue="COLABORADOR" aria-describedby="member-role-help">
            <option value="COLABORADOR">Colaborador</option>
            <option value="GESTOR">Gestor</option>
          </select>
          <small id="member-role-help" className="muted">Gestores podem administrar a equipe.</small>
        </div>
      </fieldset>
      {error && <p className="form-error" role="alert">{error}</p>}
      <div className="form-actions"><button className="primary-button" disabled={busy}>{busy ? 'Cadastrando…' : 'Cadastrar membro'}</button></div>
    </form>
    {success && <div className="notice success member-notice" role="status"><Icon name="check"/>{success}</div>}
    <section className="panel factor-card" aria-labelledby="members-title">
      <div className="card-heading">
        <h2 id="members-title">Membros da organização</h2>
        <button className="secondary-button" disabled={loading} onClick={reload}><Icon name="refresh"/>Atualizar membros</button>
      </div>
      {listError && !loading && <p className="form-error" role="alert">{listError}</p>}
      {loading && <p className="loading-state" role="status">Carregando membros…</p>}
      {members && (members.length === 0 ? <Empty icon="team" title="Nenhum membro encontrado"/> :
        <div className="table-wrap member-table" tabIndex={0} role="region" aria-labelledby="members-title">
          <table aria-labelledby="members-title">
            <thead><tr><th scope="col">Nome</th><th scope="col">E-mail</th><th scope="col">Perfil</th></tr></thead>
            <tbody>{members.map((member) => <tr key={member.id}><td>{member.name}</td><td>{member.email}</td><td>{roleLabel(member.role)}</td></tr>)}</tbody>
          </table>
        </div>)}
    </section>
  </>
}
