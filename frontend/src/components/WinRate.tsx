import { pct } from '../format'

/** Win rate as text plus a thin bar; the bar's 50% mark is the reference line. */
export function WinRate({ value, games }: { value: number; games: number }) {
  const tone = games < 3 ? 'neutral' : value >= 55 ? 'good' : value < 45 ? 'bad' : 'neutral'
  return (
    <span className={'winrate ' + tone}>
      <span className="winrate-num">{pct(value)}</span>
      <span className="winrate-bar" aria-hidden="true"><span style={{ width: `${Math.max(2, value)}%` }} /></span>
    </span>
  )
}
