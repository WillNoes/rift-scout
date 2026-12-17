import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { api } from '../api'
import { useLoad } from '../hooks'

export default function TeamsPage() {
  const { data: teams, error } = useLoad(api.teams, [])
  const navigate = useNavigate()
  const [name, setName] = useState('')
  const [formError, setFormError] = useState<string | null>(null)

  const create = async (e: FormEvent) => {
    e.preventDefault()
    setFormError(null)
    try {
      const t = await api.createTeam(name.trim(), false)
      navigate(`/teams/${t.id}?tab=players`)
    } catch (err) { setFormError((err as Error).message) }
  }

  return (
    <div className="page">
      <header className="page-head">
        <div>
          <h1>Teams</h1>
          <p className="muted">Your team and every opponent you scout. Add an opponent’s players to see their solo queue pools.</p>
        </div>
      </header>

      {error && <p className="error-box">{error}</p>}
      <table className="table">
        <thead><tr><th scope="col">Team</th><th scope="col" className="r">Players</th><th scope="col" className="r">Drafts</th></tr></thead>
        <tbody>
          {teams?.map(t => (
            <tr key={t.id}>
              <td>
                <Link to={`/teams/${t.id}`} className="strong">{t.name}</Link>
                {t.ours && <span className="pill">Your team</span>}
                {t.notes && <span className="muted small block">{t.notes}</span>}
              </td>
              <td className="r">{t.playerCount}</td>
              <td className="r">{t.draftCount}</td>
            </tr>
          ))}
        </tbody>
      </table>

      <h2 className="section-title">Add an opponent</h2>
      <form className="inline-form" onSubmit={create}>
        <label className="field grow">
          <span>Team name</span>
          <input value={name} onChange={e => setName(e.target.value)} required maxLength={80} placeholder="e.g. Copenhagen Wolves Academy" />
        </label>
        <button className="btn" type="submit">Create team</button>
      </form>
      {formError && <p className="error-box" role="alert">{formError}</p>}
    </div>
  )
}
