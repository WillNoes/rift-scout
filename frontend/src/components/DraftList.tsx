import { Link } from 'react-router-dom'
import { seriesFinished, seriesScore } from '../series'
import type { Draft } from '../types'
import { DraftCard } from './DraftCard'

type Group = { key: string; drafts: Draft[] }

/** Drafts newest first; games of the same series are kept together as one block with its score. */
export function DraftList({ drafts, focusTeamId }: { drafts: Draft[]; focusTeamId?: number }) {
  const groups: Group[] = []
  const byKey = new Map<string, Group>()
  for (const d of drafts) {
    const key = d.series ? `s${d.series.id}` : `d${d.id}`
    let g = byKey.get(key)
    if (!g) { g = { key, drafts: [] }; byKey.set(key, g); groups.push(g) }
    g.drafts.push(d)
  }

  return (
    <div className="draft-list">
      {groups.map(g => {
        const first = g.drafts[0]
        if (!first.series) return <DraftCard key={g.key} draft={first} focusTeamId={focusTeamId} />
        const s = first.series
        const games = [...g.drafts].sort((a, b) => (a.gameNumber ?? 1) - (b.gameNumber ?? 1))
        const score = seriesScore(games)
        const done = seriesFinished(s.format, s.games, games)
        const next = Math.max(...games.map(d => d.gameNumber ?? 1)) + 1
        return (
          <section key={g.key} className={'series-block' + (s.fearless ? ' fearless' : '')} aria-label={`${s.label} series`}>
            <header className="series-head">
              <span className="series-label">{s.label}</span>
              <span className="series-score" aria-label="Score">
                {score.map((t, i) => (
                  <span key={t.key}>
                    {i > 0 && <span className="series-dash">–</span>}
                    <span className="series-team">{t.name}</span> <strong>{t.wins}</strong>
                  </span>
                ))}
              </span>
              {done
                ? <span className="series-status">Finished</span>
                : <Link className="btn small" to={`/drafts/new?series=${s.id}`}>Add game {next}</Link>}
            </header>
            <div className="series-games">
              {games.map(d => <DraftCard key={d.id} draft={d} focusTeamId={focusTeamId} />)}
            </div>
          </section>
        )
      })}
    </div>
  )
}
