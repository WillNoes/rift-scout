import { Link } from 'react-router-dom'
import { useChampions } from '../champions'
import { rankText, timeAgo } from '../format'
import { ROLE_LABEL, type RosterEntry } from '../types'
import { ChampArt } from './ChampArt'
import { ChampIcon } from './ChampIcon'
import { WinRate } from './WinRate'

/** One player: banner with their most played champion's splash art, then their top champions. */
export function RosterCard({ entry }: { entry: RosterEntry }) {
  const { player, topChampions, games } = entry
  const champs = useChampions()
  const main = topChampions[0]?.champion

  return (
    <article className="roster-card">
      <Link to={`/players/${player.id}`} className="rc-banner">
        {main && <ChampArt key={main} id={main} kind="splash" className="rc-splash" />}
        <span className="rc-banner-text">
          <span className="role-tag">{player.role ? ROLE_LABEL[player.role] : 'No role set'}</span>
          <span className="rc-name">{player.gameName}<span className="tag">#{player.tagLine}</span></span>
          <span className="rc-rank">{rankText(player.solo)}</span>
        </span>
      </Link>

      <div className="rc-body">
        {topChampions.length ? (
          <table className="mini-table">
            <thead><tr><th scope="col">Champion</th><th scope="col" className="r">Games</th><th scope="col">Win rate</th></tr></thead>
            <tbody>
              {topChampions.map(c => (
                <tr key={c.champion}>
                  <td><span className="mini-champ"><ChampIcon id={c.champion} size={30} />{champs.name(c.champion)}</span></td>
                  <td className="r">{c.games}</td>
                  <td><WinRate value={c.winRate} games={c.games} /></td>
                </tr>
              ))}
            </tbody>
          </table>
        ) : (
          <p className="muted small">
            {player.lastSyncError ? <span className="error-text">{player.lastSyncError}</span>
              : player.lastSyncedAt ? 'No games in the selected queues yet.' : 'Not synced yet. Use “Sync team” to pull ranked games.'}
          </p>
        )}
        <footer className="muted small">
          <span>{games} games counted</span>
          <span>Synced {timeAgo(player.lastSyncedAt)}</span>
        </footer>
      </div>
    </article>
  )
}
