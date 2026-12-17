import { Link } from 'react-router-dom'
import { useChampions } from '../champions'
import { pct, rankText } from '../format'
import { ROLE_LABEL, type RosterEntry } from '../types'
import { ChampArt } from './ChampArt'
import { ChampIcon } from './ChampIcon'

/** Whole team on one screen: one row per player, their top champions as chips. */
export function RosterTable({ roster }: { roster: RosterEntry[] }) {
  const champs = useChampions()
  return (
    <div className="roster-table" role="table" aria-label="Team champion pools">
      {roster.map(({ player, games, topChampions }) => {
        const main = topChampions[0]?.champion
        return (
          <div key={player.id} className="rt-row" role="row">
            <Link to={`/players/${player.id}`} className="rt-player" role="rowheader">
              {main && <ChampArt key={main} id={main} kind="splash" className="rt-splash" />}
              <span className="rt-player-text">
                <span className="role-tag">{player.role ? ROLE_LABEL[player.role] : 'No role'}</span>
                <span className="rt-name">{player.gameName}<span className="tag">#{player.tagLine}</span></span>
                <span className="rt-rank">{rankText(player.solo)}, {games} games</span>
              </span>
            </Link>
            <div className="rt-champs" role="cell">
              {topChampions.length ? topChampions.map(c => {
                const tone = c.games < 3 ? '' : c.winRate >= 55 ? ' good' : c.winRate < 45 ? ' bad' : ''
                return (
                  <div key={c.champion} className="rt-chip"
                       title={`${champs.name(c.champion)}: ${c.games} games, ${pct(c.winRate)} win rate${c.kda != null ? `, ${c.kda} KDA` : ''}`}>
                    <ChampIcon id={c.champion} size={44} />
                    <span className="rt-chip-text">
                      <span className="rt-chip-name">{champs.name(c.champion)}</span>
                      <span className="rt-chip-stats">
                        <span>{c.games}g</span>
                        <span className={'rt-wr' + tone}>{pct(c.winRate)}</span>
                      </span>
                    </span>
                  </div>
                )
              }) : (
                <span className="muted small">
                  {player.lastSyncError ? <span className="error-text">{player.lastSyncError}</span>
                    : player.lastSyncedAt ? 'No games in the selected queues yet.' : 'Not synced yet.'}
                </span>
              )}
            </div>
          </div>
        )
      })}
    </div>
  )
}
