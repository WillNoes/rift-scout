import { useEffect, useState, type FormEvent } from 'react'
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom'
import { api } from '../api'
import { useChampions } from '../champions'
import { ChampIcon, ChampName } from '../components/ChampIcon'
import { DraftList } from '../components/DraftList'
import { FearlessPlanner } from '../components/FearlessPlanner'
import { RosterCard } from '../components/RosterCard'
import { RosterTable } from '../components/RosterTable'
import { SourceFilter } from '../components/SourceFilter'
import { TeamHero, teamsChanged } from '../components/TeamHero'
import { useSync } from '../components/Sync'
import { WinRate } from '../components/WinRate'
import { pct, rankText } from '../format'
import { useLoad } from '../hooks'
import {
  ROLE_LABEL, ROLES, type ChampCount, type DraftType, type GameSource, type Player, type Role, type TeamDetail,
} from '../types'

type Tab = 'pools' | 'fearless' | 'drafts-stats' | 'drafts' | 'players'
const TABS: { id: Tab; label: string }[] = [
  { id: 'pools', label: 'Champion pools' },
  { id: 'fearless', label: 'Fearless planner' },
  { id: 'drafts-stats', label: 'Pick & ban stats' },
  { id: 'drafts', label: 'Drafts' },
  { id: 'players', label: 'Players' },
]

export default function TeamPage() {
  const id = Number(useParams().id)
  const [params, setParams] = useSearchParams()
  const tab = (params.get('tab') as Tab) || 'pools'
  const { data: team, error, reload } = useLoad(() => api.team(id), [id])
  const { status, start, finishedCount } = useSync()

  useEffect(() => { if (finishedCount) reload() }, [finishedCount, reload])

  if (error) return <p className="error-box">{error}</p>
  if (!team) return <p className="loading">Loading…</p>

  return (
    <div className="page">
      <TeamHero key={`${team.id}-${team.name}-${finishedCount}`} team={team} onRenamed={reload}>
        <button type="button" className="btn" disabled={status?.running || !team.players.length}
                onClick={() => start(() => api.syncTeam(team.id))}>
          {status?.running ? 'Syncing…' : 'Sync team'}
        </button>
        <Link className="btn ghost" to={`/drafts/new?team=${team.id}`}>Add draft</Link>
      </TeamHero>

      <div className="tabs" role="tablist">
        {TABS.map(t => (
          <button key={t.id} type="button" role="tab" aria-selected={tab === t.id}
                  onClick={() => setParams(t.id === 'pools' ? {} : { tab: t.id }, { replace: true })}>
            {t.label}
          </button>
        ))}
      </div>

      {tab === 'pools' && <PoolsTab teamId={team.id} finishedCount={finishedCount} />}
      {tab === 'fearless' && <FearlessPlanner team={team} />}
      {tab === 'drafts-stats' && <DraftStatsTab team={team} />}
      {tab === 'drafts' && <DraftsTab teamId={team.id} />}
      {tab === 'players' && <PlayersTab team={team} onChange={reload} />}
    </div>
  )
}

// ---------------- champion pools ----------------

function PoolsTab({ teamId, finishedCount }: { teamId: number; finishedCount: number }) {
  const [sources, setSources] = useState<GameSource[]>(['SOLO', 'FLEX', 'SCRIM'])
  const [view, setViewState] = useState<'compact' | 'cards'>(() => {
    try { return localStorage.getItem('rosterView') === 'cards' ? 'cards' : 'compact' } catch { return 'compact' }
  })
  const setView = (v: 'compact' | 'cards') => {
    setViewState(v)
    try { localStorage.setItem('rosterView', v) } catch { /* storage unavailable */ }
  }
  const { data, error } = useLoad(() => api.teamOverview(teamId, sources), [teamId, sources.join(), finishedCount])

  return (
    <section aria-label="Champion pools">
      <div className="toolbar">
        <SourceFilter value={sources} onChange={setSources} />
        <div className="segmented view-toggle" role="group" aria-label="Layout">
          <button type="button" aria-pressed={view === 'compact'} onClick={() => setView('compact')}>Whole team</button>
          <button type="button" aria-pressed={view === 'cards'} onClick={() => setView('cards')}>Cards</button>
        </div>
      </div>
      {error && <p className="error-box">{error}</p>}
      {data && !data.roster.length && (
        <p className="empty">No players on this team yet. Add them on the <Link to="?tab=players">Players</Link> tab.</p>
      )}
      {data && data.roster.length > 0 && (view === 'compact'
        ? <RosterTable roster={data.roster} />
        : <div className="roster-grid">{data.roster.map(e => <RosterCard key={e.player.id} entry={e} />)}</div>)}
    </section>
  )
}

// ---------------- pick & ban stats ----------------

function DraftStatsTab({ team }: { team: TeamDetail }) {
  const [type, setType] = useState<DraftType | ''>('')
  const [last, setLast] = useState<number | ''>('')
  const [game, setGame] = useState<number | ''>('')
  const { data: s, error } = useLoad(() => api.teamDraftStats(team.id, type, last, game), [team.id, type, last, game])
  const champs = useChampions()

  return (
    <section aria-label="Pick and ban stats">
      <div className="toolbar">
        <label className="field inline">
          <span>Games</span>
          <select value={type} onChange={e => setType(e.target.value as DraftType | '')}>
            <option value="">Scrims and official</option>
            <option value="SCRIM">Scrims only</option>
            <option value="OFFICIAL">Official only</option>
          </select>
        </label>
        <label className="field inline">
          <span>Range</span>
          <select value={last} onChange={e => setLast(e.target.value ? Number(e.target.value) : '')}>
            <option value="">All drafts</option>
            <option value="5">Last 5</option>
            <option value="10">Last 10</option>
            <option value="20">Last 20</option>
          </select>
        </label>
        <label className="field inline">
          <span>Game</span>
          <select value={game} onChange={e => setGame(e.target.value ? Number(e.target.value) : '')}>
            <option value="">All games</option>
            <option value="1">Game 1 (and single games)</option>
            {[2, 3, 4, 5].map(n => <option key={n} value={n}>Game {n} of a series</option>)}
          </select>
        </label>
      </div>
      {error && <p className="error-box">{error}</p>}
      {s && s.games === 0 && (type || last || game) && <p className="empty">No drafts match these filters.</p>}
      {s && s.games === 0 && !(type || last || game) && (
        <p className="empty">
          No drafts with {team.name} yet. <Link to={`/drafts/new?team=${team.id}`}>Add the first one</Link> to see what they pick and ban.
        </p>
      )}
      {s && s.games > 0 && (
        <>
          <div className="record-strip">
            <Record label="Record" wins={s.wins} games={s.games} />
            <Record label="On blue side" wins={s.blue.wins} games={s.blue.games} side="blue" />
            <Record label="On red side" wins={s.red.wins} games={s.red.games} side="red" />
          </div>

          <div className="stat-grid">
            <CountTable title={`Picked by ${team.name}`} rows={s.picks} showWr />
            <CountTable title="First pick" rows={s.firstPicks} showWr />
            <CountTable title={`Banned by ${team.name}`} rows={s.bans} />
            <CountTable title={`Banned against ${team.name}`} rows={s.bansAgainst} />
          </div>

          <h2 className="section-title">Picks by role</h2>
          <div className="role-columns">
            {ROLES.map(r => (
              <div key={r} className="role-col">
                <h3>{ROLE_LABEL[r]}</h3>
                {(s.picksByRole[r] ?? []).slice(0, 6).map(c => (
                  <div key={c.champion} className="role-pick" title={`${champs.name(c.champion)}: ${c.count} games, ${pct(c.winRate)} win rate`}>
                    <ChampIcon id={c.champion} size={28} />
                    <span>{champs.name(c.champion)}</span>
                    <span className="muted">{c.count}</span>
                  </div>
                ))}
                {!(s.picksByRole[r] ?? []).length && <p className="muted small">No picks with this role set</p>}
              </div>
            ))}
          </div>

          <h2 className="section-title">Most contested champions</h2>
          <p className="muted small">Share of {team.name}’s drafts where the champion was picked by them, banned by them or banned against them.</p>
          <table className="table">
            <thead>
              <tr>
                <th scope="col">Champion</th><th scope="col">Presence</th>
                <th scope="col" className="r">Picked</th><th scope="col" className="r">Banned by them</th>
                <th scope="col" className="r">Banned against</th>
              </tr>
            </thead>
            <tbody>
              {s.presence.slice(0, 15).map(p => (
                <tr key={p.champion}>
                  <td><ChampName id={p.champion} /></td>
                  <td>
                    <span className="presence">
                      <span className="presence-bar" aria-hidden="true"><span style={{ width: `${p.presence}%` }} /></span>
                      <span className="strong">{pct(p.presence)}</span>
                    </span>
                  </td>
                  <td className="r">{p.picks || ''}</td>
                  <td className="r">{p.bans || ''}</td>
                  <td className="r">{p.bansAgainst || ''}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </>
      )}
    </section>
  )
}

function Record({ label, wins, games, side }: { label: string; wins: number; games: number; side?: 'blue' | 'red' }) {
  return (
    <div className={'record ' + (side ?? '')}>
      <span className="record-label">{label}</span>
      <span className="record-value">{wins}–{games - wins}</span>
      <span className="record-sub">{games ? pct((100 * wins) / games) : '–'} win rate</span>
    </div>
  )
}

function CountTable({ title, rows, showWr }: { title: string; rows: ChampCount[]; showWr?: boolean }) {
  return (
    <div className="count-table">
      <h3>{title}</h3>
      {rows.length ? (
        <table className="table compact">
          <thead>
            <tr><th scope="col">Champion</th><th scope="col" className="r">Games</th>{showWr && <th scope="col">Win rate</th>}</tr>
          </thead>
          <tbody>
            {rows.slice(0, 8).map(r => (
              <tr key={r.champion}>
                <td><ChampName id={r.champion} /></td>
                <td className="r">{r.count}</td>
                {showWr && <td><WinRate value={r.winRate} games={r.count} /></td>}
              </tr>
            ))}
          </tbody>
        </table>
      ) : <p className="muted small">Nothing yet</p>}
    </div>
  )
}

// ---------------- drafts ----------------

function DraftsTab({ teamId }: { teamId: number }) {
  const { data, error } = useLoad(() => api.drafts(teamId), [teamId])
  if (error) return <p className="error-box">{error}</p>
  if (!data) return <p className="loading">Loading…</p>
  if (!data.length) return <p className="empty">No drafts yet. <Link to={`/drafts/new?team=${teamId}`}>Add one</Link>.</p>
  return <DraftList drafts={data} focusTeamId={teamId} />
}

// ---------------- players (manage) ----------------

function PlayersTab({ team, onChange }: { team: TeamDetail; onChange: () => void }) {
  const navigate = useNavigate()
  const [riotId, setRiotId] = useState('')
  const [role, setRole] = useState<Role | ''>('')
  const [error, setError] = useState<string | null>(null)
  const [name, setName] = useState(team.name)
  const [notes, setNotes] = useState(team.notes ?? '')

  const add = async (e: FormEvent) => {
    e.preventDefault()
    setError(null)
    try {
      await api.addPlayer(team.id, riotId, role || null)
      setRiotId(''); setRole('')
      onChange()
    } catch (err) { setError((err as Error).message) }
  }

  const saveTeam = async (e: FormEvent) => {
    e.preventDefault()
    setError(null)
    try { await api.updateTeam(team.id, name, notes || null); onChange(); teamsChanged() } catch (err) { setError((err as Error).message) }
  }

  const removeTeam = async () => {
    if (!confirm(`Delete ${team.name} and its players? Their stored ranked games are deleted too.`)) return
    try { await api.deleteTeam(team.id); navigate('/teams') } catch (err) { setError((err as Error).message) }
  }

  return (
    <section aria-label="Manage players" className="manage">
      {error && <p className="error-box" role="alert">{error}</p>}

      <table className="table">
        <thead><tr><th scope="col">Riot ID</th><th scope="col">Role</th><th scope="col">Solo/Duo</th><th scope="col" className="r">Stored games</th><th /></tr></thead>
        <tbody>
          {team.players.map(p => <PlayerRow key={p.id} player={p} onChange={onChange} onError={setError} />)}
        </tbody>
      </table>

      <form className="inline-form" onSubmit={add}>
        <label className="field">
          <span>Riot ID</span>
          <input value={riotId} onChange={e => setRiotId(e.target.value)} placeholder="name#tag" required />
        </label>
        <label className="field">
          <span>Role</span>
          <select value={role} onChange={e => setRole(e.target.value as Role | '')}>
            <option value="">Not set</option>
            {ROLES.map(r => <option key={r} value={r}>{ROLE_LABEL[r]}</option>)}
          </select>
        </label>
        <button className="btn" type="submit">Add player</button>
      </form>

      <h2 className="section-title">Team details</h2>
      <form className="inline-form" onSubmit={saveTeam}>
        <label className="field">
          <span>Name</span>
          <input value={name} onChange={e => setName(e.target.value)} required maxLength={80} />
        </label>
        <label className="field grow">
          <span>Notes</span>
          <input value={notes} onChange={e => setNotes(e.target.value)} placeholder="e.g. plays scrims Tue/Thu, likes early dragon" />
        </label>
        <button className="btn" type="submit">Save team</button>
      </form>
      <button type="button" className="btn danger" onClick={removeTeam}>Delete team</button>
    </section>
  )
}

function PlayerRow({ player, onChange, onError }: { player: Player; onChange: () => void; onError: (m: string) => void }) {
  const setRole = async (role: Role | '') => {
    try { await api.updatePlayer(player.id, player.riotId, role || null); onChange() } catch (e) { onError((e as Error).message) }
  }
  const remove = async () => {
    if (!confirm(`Remove ${player.riotId}? Their stored ranked games are deleted; scrim picks keep the champion but lose the player link.`)) return
    try { await api.deletePlayer(player.id); onChange() } catch (e) { onError((e as Error).message) }
  }
  return (
    <tr>
      <td><Link to={`/players/${player.id}`}>{player.riotId}</Link></td>
      <td>
        <select aria-label={`Role for ${player.riotId}`} value={player.role ?? ''} onChange={e => setRole(e.target.value as Role | '')}>
          <option value="">Not set</option>
          {ROLES.map(r => <option key={r} value={r}>{ROLE_LABEL[r]}</option>)}
        </select>
      </td>
      <td>{rankText(player.solo)}</td>
      <td className="r">{player.rankedGamesStored}</td>
      <td className="r"><button type="button" className="btn ghost small" onClick={remove}>Remove</button></td>
    </tr>
  )
}
