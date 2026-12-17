import { Link } from 'react-router-dom'
import { useChampions } from '../champions'
import { rankText, timeAgo } from '../format'
import { ROLE_LABEL, type RosterEntry } from '../types'
import { ChampIcon } from './ChampIcon'
import { WinRate } from './WinRate'

export function RosterCard({ entry }: { entry: RosterEntry }) {
  const { player, topChampions, games } = entry
  const champs = useChampions()
  return (
    <article className="roster-card">
      <header>
        <span className="role-tag">{player.role ? ROLE_LABEL[player.role] : 'No role'}</span>
        <Link to={`/players/${player.id}`} className="roster-name">{player.gameName}<span className="tag">#{player.tagLine}</span></Link>
        <span className="roster-rank">{rankText(player.solo)}</span>
      </header>
      {topChampions.length ? (
        <table className="mini-table">
          <thead><tr><th scope="col">Champion</th><th scope="col" className="r">Games</th><th scope="col">Win rate</th></tr></thead>
          <tbody>
            {topChampions.map(c => (
              <tr key={c.champion}>
                <td><span className="mini-champ"><ChampIcon id={c.champion} size={26} />{champs.name(c.champion)}</span></td>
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
    </article>
  )
}
