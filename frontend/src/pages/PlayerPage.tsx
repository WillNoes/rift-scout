import { useEffect, useMemo, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { api } from '../api'
import { useChampions } from '../champions'
import { ChampIcon, ChampName } from '../components/ChampIcon'
import { SourceFilter } from '../components/SourceFilter'
import { useSync } from '../components/Sync'
import { WinRate } from '../components/WinRate'
import { num, pct, rankText, shortDate, timeAgo } from '../format'
import { useLoad } from '../hooks'
import { ROLE_LABEL, SOURCE_LABEL, type ChampionStats, type GameSource } from '../types'

type SortKey = 'games' | 'winRate' | 'kda' | 'csPerMin'

export default function PlayerPage() {
  const id = Number(useParams().id)
  const [sources, setSources] = useState<GameSource[]>(['SOLO', 'FLEX', 'SCRIM'])
  const { status, start, finishedCount } = useSync()
  const { data, error, reload } = useLoad(() => api.playerStats(id, sources), [id, sources.join()])
  const [sort, setSort] = useState<SortKey>('games')
  const champs = useChampions()

  useEffect(() => { if (finishedCount) reload() }, [finishedCount, reload])

  const rows = useMemo(() => {
    const list = [...(data?.champions ?? [])]
    const val = (c: ChampionStats) => (c[sort] ?? -1) as number
    return list.sort((a, b) => val(b) - val(a) || b.games - a.games)
  }, [data, sort])

  if (error) return <p className="error-box">{error}</p>
  if (!data) return <p className="loading">Loading…</p>
  const p = data.player
  const opgg = `https://op.gg/lol/summoners/euw/${encodeURIComponent(p.gameName)}-${encodeURIComponent(p.tagLine)}`

  const th = (key: SortKey, label: string) => (
    <th scope="col" className="r" aria-sort={sort === key ? 'descending' : 'none'}>
      <button type="button" className="sort" onClick={() => setSort(key)}>{label}</button>
    </th>
  )

  return (
    <div className="page">
      <header className="page-head">
        <div>
          <h1>{p.gameName}<span className="tag">#{p.tagLine}</span></h1>
          <p className="muted">
            {p.role ? ROLE_LABEL[p.role] : 'No role set'} for <Link to={`/teams/${p.teamId}`}>{p.teamName}</Link>.
            {' '}Solo/Duo {rankText(p.solo)}{p.solo?.wins != null && ` (${p.solo.wins}W ${p.solo.losses}L)`}.
            {' '}Flex {rankText(p.flex)}.
          </p>
          <p className="muted small">
            Synced {timeAgo(p.lastSyncedAt)}. {p.lastSyncError && <span className="error-text">{p.lastSyncError}</span>}
          </p>
        </div>
        <div className="actions">
          <button type="button" className="btn" disabled={status?.running} onClick={() => start(() => api.syncPlayer(p.id))}>
            {status?.running ? 'Syncing…' : 'Sync player'}
          </button>
          <a className="btn ghost" href={opgg} target="_blank" rel="noreferrer">Open op.gg</a>
        </div>
      </header>

      <div className="toolbar">
        <SourceFilter value={sources} onChange={setSources} />
        <span className="muted">{data.games} games, {pct(data.winRate)} win rate</span>
      </div>

      {rows.length ? (
        <table className="table">
          <thead>
            <tr>
              <th scope="col">Champion</th>
              {th('games', 'Games')}
              <th scope="col" aria-sort={sort === 'winRate' ? 'descending' : 'none'}>
                <button type="button" className="sort" onClick={() => setSort('winRate')}>Win rate</button>
              </th>
              <th scope="col" className="r">K / D / A</th>
              {th('kda', 'KDA')}
              {th('csPerMin', 'CS/min')}
              <th scope="col">From</th>
            </tr>
          </thead>
          <tbody>
            {rows.map(c => (
              <tr key={c.champion}>
                <td><ChampName id={c.champion} /></td>
                <td className="r strong">{c.games}</td>
                <td><WinRate value={c.winRate} games={c.games} /></td>
                <td className="r">{c.avgKills == null ? '–' : `${num(c.avgKills)} / ${num(c.avgDeaths)} / ${num(c.avgAssists)}`}</td>
                <td className="r">{num(c.kda, 2)}</td>
                <td className="r">{num(c.csPerMin)}</td>
                <td className="muted small">
                  {(Object.entries(c.gamesBySource) as [GameSource, number][])
                    .map(([s, n]) => `${SOURCE_LABEL[s]} ${n}`).join(', ')}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      ) : (
        <p className="empty">{p.lastSyncedAt ? 'No games in the selected queues.' : 'No games yet. Sync this player to pull ranked games.'}</p>
      )}

      {data.recent.length > 0 && (
        <>
          <h2 className="section-title">Recent games</h2>
          <ul className="recent">
            {data.recent.map((g, i) => (
              <li key={i} className={g.win ? 'win' : 'loss'}>
                <ChampIcon id={g.champion} size={30} />
                <span className="strong">{champs.name(g.champion)}</span>
                <span className="muted">{g.source === 'SCRIM' ? 'Scrim' : SOURCE_LABEL[g.source]}{g.opponent && ` vs ${g.opponent}`}</span>
                <span>{g.kills != null ? `${g.kills}/${g.deaths}/${g.assists}` : ''}</span>
                <span className="result">{g.win ? 'Win' : 'Loss'}</span>
                <span className="muted">
                  {g.draftId ? <Link to={`/drafts/${g.draftId}`}>{g.playedOn && shortDate(g.playedOn)}</Link>
                    : g.playedAt && shortDate(g.playedAt)}
                </span>
              </li>
            ))}
          </ul>
        </>
      )}
    </div>
  )
}
