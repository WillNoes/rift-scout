import { useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api'
import { DraftCard } from '../components/DraftCard'
import { useLoad } from '../hooks'

export default function DraftsPage() {
  const { data: teams } = useLoad(api.teams, [])
  const [teamId, setTeamId] = useState<number | ''>('')
  const { data: drafts, error } = useLoad(() => api.drafts(teamId || undefined), [teamId])

  return (
    <div className="page">
      <header className="page-head">
        <div>
          <h1>Drafts</h1>
          <p className="muted">Pick and ban phases from your scrims and from opponents’ games you’ve scouted.</p>
        </div>
        <div className="actions"><Link className="btn" to="/drafts/new">Add draft</Link></div>
      </header>
      <div className="toolbar">
        <label className="field inline">
          <span>Team</span>
          <select value={teamId} onChange={e => setTeamId(e.target.value ? Number(e.target.value) : '')}>
            <option value="">All teams</option>
            {teams?.map(t => <option key={t.id} value={t.id}>{t.name}</option>)}
          </select>
        </label>
      </div>
      {error && <p className="error-box">{error}</p>}
      {drafts && !drafts.length && <p className="empty">No drafts yet. <Link to="/drafts/new">Add your first one</Link> after your next scrim.</p>}
      <div className="draft-list">
        {drafts?.map(d => <DraftCard key={d.id} draft={d} focusTeamId={teamId || teams?.find(t => t.ours)?.id} />)}
      </div>
    </div>
  )
}
