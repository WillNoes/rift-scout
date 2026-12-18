import { useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api'
import { useChampions } from '../champions'
import { shortDate } from '../format'
import { useLoad } from '../hooks'
import { fearlessLocks, seriesFinished, seriesScore } from '../series'
import { ROLE_LABEL, type Draft, type SeriesRef, type TeamDetail } from '../types'
import { ChampIcon } from './ChampIcon'
import { LockedStrip } from './LockedStrip'

/**
 * "What do we have left?" For a fearless series: every player's champion pool (role order),
 * with champions already picked in the series crossed out.
 */
export function FearlessPlanner({ team }: { team: TeamDetail }) {
  const champs = useChampions()
  const { data: drafts } = useLoad(() => api.drafts(team.id), [team.id])
  const { data: overview } = useLoad(() => api.teamOverview(team.id, ['SOLO', 'FLEX', 'SCRIM'], 15), [team.id])

  // Fearless series this team played, newest first
  const seriesList = useMemo(() => {
    const seen = new Map<number, { ref: SeriesRef; games: Draft[] }>()
    for (const d of drafts ?? []) {
      if (!d.series?.fearless) continue
      const entry = seen.get(d.series.id) ?? { ref: d.series, games: [] }
      entry.games.push(d)
      seen.set(d.series.id, entry)
    }
    return [...seen.values()]
  }, [drafts])

  const [selected, setSelected] = useState<number | null>(null)
  useEffect(() => {
    if (selected !== null || !seriesList.length) return
    const open = seriesList.find(s => !seriesFinished(s.ref.format, s.ref.games, s.games))
    setSelected((open ?? seriesList[0]).ref.id)
  }, [seriesList, selected])

  const { data: series } = useLoad(() => (selected ? api.series(selected) : Promise.resolve(null)), [selected])
  const locks = useMemo(() => fearlessLocks(series, Number.MAX_SAFE_INTEGER), [series])

  if (drafts && !seriesList.length) {
    return (
      <p className="empty">
        No fearless series with {team.name} yet. Start one under <Link to={`/drafts/new?team=${team.id}`}>Add draft</Link>:
        set Format to Best of 3 (or 3 games) and keep Fearless ticked. Then this tab shows what every player has left.
      </p>
    )
  }
  if (!series || !overview) return <p className="loading">Loading…</p>

  const describe = (s: { ref: SeriesRef; games: Draft[] }) => {
    const opp = seriesScore(s.games).map(x => x.name).filter(n => n !== team.name).join(', ') || 'unknown'
    return `${s.ref.label} vs ${opp}, ${shortDate(s.games[s.games.length - 1].playedAt)}`
  }

  return (
    <section aria-label="Fearless planner" className="fearless">
      <div className="toolbar">
        <label className="field inline">
          <span>Series</span>
          <select value={selected ?? ''} onChange={e => setSelected(Number(e.target.value))}>
            {seriesList.map(s => <option key={s.ref.id} value={s.ref.id}>{describe(s)}</option>)}
          </select>
        </label>
        <span className="muted">
          {series.finished ? 'Series finished' : `Planning game ${series.nextGameNumber}`}
          {', '}{locks.size} {locks.size === 1 ? 'champion' : 'champions'} locked
        </span>
        {!series.finished && (
          <Link className="btn small" to={`/drafts/new?series=${series.id}`}>Add game {series.nextGameNumber}</Link>
        )}
      </div>

      {locks.size > 0 && <LockedStrip locks={locks} />}

      {!overview.roster.length && (
        <p className="empty">Add {team.name}’s players on the Players tab to see what they have left.</p>
      )}
      <div className="roster-table">
        {overview.roster.map(({ player, topChampions }) => {
          const left = topChampions.filter(c => !locks.has(c.champion.toLowerCase()))
          const gone = topChampions.filter(c => locks.has(c.champion.toLowerCase()))
          return (
            <div key={player.id} className="rt-row fearless-row">
              <div className="rt-player">
                <span className="rt-player-text">
                  <span className="role-tag">{player.role ? ROLE_LABEL[player.role] : 'No role'}</span>
                  <span className="rt-name">{player.gameName}</span>
                  <span className="rt-rank">{left.length} of {topChampions.length} left</span>
                </span>
              </div>
              <div className="fl-champs">
                {left.map(c => (
                  <span key={c.champion} className="fl-chip" title={`${champs.name(c.champion)}: ${c.games} games, ${Math.round(c.winRate)}% win rate`}>
                    <ChampIcon id={c.champion} size={40} />
                    <span className="fl-games">{c.games}</span>
                  </span>
                ))}
                {gone.map(c => (
                  <span key={c.champion} className="fl-chip gone" title={`${champs.name(c.champion)}: picked in game ${locks.get(c.champion.toLowerCase())}`}>
                    <ChampIcon id={c.champion} size={40} dim />
                    <span className="fl-lock">G{locks.get(c.champion.toLowerCase())}</span>
                  </span>
                ))}
                {!topChampions.length && <span className="muted small">No games synced yet.</span>}
              </div>
            </div>
          )
        })}
      </div>
    </section>
  )
}
