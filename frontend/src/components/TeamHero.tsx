import { useState, type FormEvent, type ReactNode } from 'react'
import { api } from '../api'
import { ChampArt } from './ChampArt'
import { useLoad } from '../hooks'
import { ROLES, type TeamDetail } from '../types'

/** Tell the sidebar (and anything else listening) that team names changed. */
export const teamsChanged = () => window.dispatchEvent(new Event('teams-changed'))

/**
 * Team page header: one skewed slice of splash art per player (their most played champion, in role order),
 * with the team name over it. Opponents without tracked players get their most picked draft champions.
 * The name can be renamed in place.
 */
export function TeamHero({ team, onRenamed, children }: { team: TeamDetail; onRenamed: () => void; children?: ReactNode }) {
  const { data: overview } = useLoad(() => api.teamOverview(team.id, ['SOLO', 'FLEX', 'SCRIM']), [team.id])
  const { data: draftStats } = useLoad(() => api.teamDraftStats(team.id, '', ''), [team.id])
  const [editing, setEditing] = useState(false)
  const [name, setName] = useState(team.name)
  const [error, setError] = useState<string | null>(null)

  const roleIndex = (r: string | null) => (r ? ROLES.indexOf(r as (typeof ROLES)[number]) : 99)
  const fromRoster = (overview?.roster ?? [])
    .slice()
    .sort((a, b) => roleIndex(a.player.role) - roleIndex(b.player.role))
    .map(e => e.topChampions[0]?.champion)
    .filter((c): c is string => !!c)
  const fromDrafts = (draftStats?.picks ?? []).map(p => p.champion)
  const slices = (fromRoster.length >= 3 ? fromRoster : [...fromRoster, ...fromDrafts.filter(c => !fromRoster.includes(c))]).slice(0, 5)

  const save = async (e: FormEvent) => {
    e.preventDefault()
    setError(null)
    try {
      await api.updateTeam(team.id, name.trim(), team.notes)
      setEditing(false)
      onRenamed()
      teamsChanged()
    } catch (err) {
      setError((err as Error).message)
    }
  }

  return (
    <header className={'team-hero' + (team.ours ? ' ours' : ' opp')}>
      <div className="team-hero-slices" aria-hidden="true">
        {slices.map((c, i) => (
          <div key={c} className="slice" style={{ animationDelay: `${i * 70}ms` }}>
            <ChampArt id={c} kind="splash" className="slice-art" />
          </div>
        ))}
      </div>
      <div className="team-hero-content">
        <span className={'team-badge ' + (team.ours ? 'ours' : 'opp')}>{team.ours ? 'Your team' : 'Opponent'}</span>
        {editing ? (
          <form className="rename-form" onSubmit={save}>
            <input aria-label="Team name" value={name} onChange={e => setName(e.target.value)} maxLength={80} required autoFocus />
            <button className="btn" type="submit">Save name</button>
            <button className="btn ghost" type="button" onClick={() => { setEditing(false); setName(team.name); setError(null) }}>Cancel</button>
          </form>
        ) : (
          <div className="team-title">
            <h1>{team.name}</h1>
            <button type="button" className="rename-btn" onClick={() => setEditing(true)} aria-label={`Rename ${team.name}`}>
              <svg viewBox="0 0 20 20" width="16" height="16" aria-hidden="true"><path fill="currentColor" d="M13.6 2.6a2 2 0 0 1 2.8 0l1 1a2 2 0 0 1 0 2.8L7.2 16.6 3 17.5l.9-4.2L13.6 2.6Zm-8 11.5-.4 1.7 1.7-.4 7.9-7.9-1.3-1.3-7.9 7.9Z" /></svg>
              Rename
            </button>
          </div>
        )}
        {error && <p className="error-box" role="alert">{error}</p>}
        <p className="team-sub">
          {team.players.length} {team.players.length === 1 ? 'player' : 'players'}
          {team.notes && <> — {team.notes}</>}
        </p>
        {children && <div className="actions">{children}</div>}
      </div>
    </header>
  )
}
