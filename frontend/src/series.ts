import type { Draft, Series, SeriesFormat, Side } from './types'

/** Same identity the backend uses: a tracked team, or "enemy" for untracked opponents. */
export const sideKey = (d: Draft, side: Side) => {
  const id = side === 'BLUE' ? d.blueTeamId : d.redTeamId
  return id == null ? 'enemy' : `team:${id}`
}

/** Champion (lower case) -> game it was picked in, for games before `beforeGame`. Empty if not fearless. */
export function fearlessLocks(series: Series | null, beforeGame: number): Map<string, number> {
  const locks = new Map<string, number>()
  if (!series?.fearless) return locks
  for (const d of [...series.drafts].sort((a, b) => (a.gameNumber ?? 1) - (b.gameNumber ?? 1))) {
    if ((d.gameNumber ?? 1) >= beforeGame) continue
    for (const p of d.picks) {
      const k = p.champion.toLowerCase()
      if (!locks.has(k)) locks.set(k, d.gameNumber ?? 1)
    }
  }
  return locks
}

export interface Score { key: string; name: string; wins: number }

/** Wins per team in a list of games of one series, in order of first appearance. */
export function seriesScore(games: Draft[]): Score[] {
  const scores = new Map<string, Score>()
  for (const d of games) {
    for (const side of ['BLUE', 'RED'] as Side[]) {
      const key = sideKey(d, side)
      if (!scores.has(key)) scores.set(key, { key, name: side === 'BLUE' ? d.blueTeamName : d.redTeamName, wins: 0 })
    }
    if (d.winner) scores.get(sideKey(d, d.winner))!.wins++
  }
  return [...scores.values()]
}

export function seriesFinished(format: SeriesFormat, games: number, played: Draft[]): boolean {
  if (played.length >= games) return true
  if (format === 'FIXED') return false
  const needed = Math.floor(games / 2) + 1
  return seriesScore(played).some(s => s.wins >= needed)
}

export const FORMAT_OPTIONS = [
  { value: 'single', label: 'Single game' },
  { value: 'BEST_OF:3', label: 'Best of 3' },
  { value: 'BEST_OF:5', label: 'Best of 5' },
  { value: 'FIXED:3', label: '3 games' },
  { value: 'FIXED:5', label: '5 games' },
] as const
