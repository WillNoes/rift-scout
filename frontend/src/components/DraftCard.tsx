import { Link } from 'react-router-dom'
import { useChampions } from '../champions'
import { shortDate } from '../format'
import type { Draft, Side } from '../types'
import { ChampIcon } from './ChampIcon'

/** Compact read-only draft: one row per side with picks in order, bans to the right. */
export function DraftCard({ draft, focusTeamId }: { draft: Draft; focusTeamId?: number }) {
  const champs = useChampions()
  const focusSide: Side | null = focusTeamId === draft.blueTeamId ? 'BLUE' : focusTeamId === draft.redTeamId ? 'RED' : null
  const result = !draft.winner ? null : focusSide ? (draft.winner === focusSide ? 'Win' : 'Loss') : null

  const row = (side: Side, name: string) => {
    const picks = draft.picks.filter(p => p.side === side).sort((a, b) => a.order - b.order)
    const bans = draft.bans.filter(b => b.side === side).sort((a, b) => a.order - b.order)
    const won = draft.winner === side
    return (
      <div className={`dc-row ${side.toLowerCase()}`}>
        <span className="dc-team">
          {name}
          {won && <span className="dc-won" title="Won this game">won</span>}
        </span>
        <span className="dc-picks" aria-label={`${name} picks: ${picks.map(p => champs.name(p.champion)).join(', ')}`}>
          {picks.map(p => <ChampIcon key={p.order} id={p.champion} size={34} />)}
        </span>
        <span className="dc-bans" aria-label={`${name} bans: ${bans.map(b => champs.name(b.champion)).join(', ')}`}>
          {bans.map(b => <ChampIcon key={b.order} id={b.champion} size={22} dim />)}
        </span>
      </div>
    )
  }

  return (
    <Link to={`/drafts/${draft.id}`} className="draft-card">
      <div className="dc-meta">
        <span>{shortDate(draft.playedAt)}</span>
        <span>{draft.type === 'SCRIM' ? 'Scrim' : 'Official'}</span>
        {draft.patch && <span>Patch {draft.patch}</span>}
        {draft.durationMin && <span>{draft.durationMin} min</span>}
        {result && <span className={'dc-result ' + result.toLowerCase()}>{result}</span>}
      </div>
      {row('BLUE', draft.blueTeamName)}
      {row('RED', draft.redTeamName)}
      {draft.notes && <p className="dc-notes">{draft.notes}</p>}
    </Link>
  )
}
