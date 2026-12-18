import { Link } from 'react-router-dom'
import { useChampions } from '../champions'
import { shortDate } from '../format'
import type { Draft, Side } from '../types'
import { ChampArt } from './ChampArt'
import { ChampIcon } from './ChampIcon'

/** Read-only draft: each side's picks as loading-screen portraits, bans small and greyed. */
export function DraftCard({ draft, focusTeamId }: { draft: Draft; focusTeamId?: number }) {
  const champs = useChampions()
  const focusSide: Side | null = focusTeamId === draft.blueTeamId ? 'BLUE' : focusTeamId === draft.redTeamId ? 'RED' : null
  const result = !draft.winner || !focusSide ? null : draft.winner === focusSide ? 'Win' : 'Loss'

  const side = (s: Side, name: string) => {
    const picks = draft.picks.filter(p => p.side === s).sort((a, b) => a.order - b.order)
    const bans = draft.bans.filter(b => b.side === s).sort((a, b) => a.order - b.order)
    const won = draft.winner === s
    return (
      <div className={`dc-side ${s.toLowerCase()}${won ? ' won' : ''}`}>
        <div className="dc-head">
          <span className="dc-team">{name}</span>
          {won && <span className="dc-won">Victory</span>}
        </div>
        <ul className="dc-picks" aria-label={`${name} picks`}>
          {picks.map(p => (
            <li key={p.order} className="dc-pick" title={champs.name(p.champion) + (p.playerName ? ` (${p.playerName})` : '')}>
              <span className="dc-pick-fallback">{champs.name(p.champion)}</span>
              <ChampArt key={p.champion} id={p.champion} kind="loading" className="dc-portrait" />
              <span className="dc-pick-name">{champs.name(p.champion)}</span>
            </li>
          ))}
        </ul>
        <div className="dc-bans" aria-label={`${name} bans: ${bans.map(b => champs.name(b.champion)).join(', ') || 'none'}`}>
          {bans.map(b => <ChampIcon key={b.order} id={b.champion} size={24} dim />)}
        </div>
      </div>
    )
  }

  return (
    <Link to={`/drafts/${draft.id}`} className="draft-card">
      <div className="dc-meta">
        {draft.gameNumber && <span className="dc-game">Game {draft.gameNumber}</span>}
        <span>{shortDate(draft.playedAt)}</span>
        <span>{draft.type === 'SCRIM' ? 'Scrim' : 'Official'}</span>
        {draft.patch && <span>Patch {draft.patch}</span>}
        {draft.durationMin && <span>{draft.durationMin} min</span>}
        {result && <span className={'dc-result ' + result.toLowerCase()}>{result}</span>}
      </div>
      <div className="dc-board">
        {side('BLUE', draft.blueTeamName)}
        <span className="dc-vs" aria-hidden="true">vs</span>
        {side('RED', draft.redTeamName)}
      </div>
      {draft.notes && <p className="dc-notes">{draft.notes}</p>}
    </Link>
  )
}
