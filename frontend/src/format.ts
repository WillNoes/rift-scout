import type { Rank } from './types'

export const pct = (v: number) => `${Math.round(v)}%`
export const num = (v: number | null | undefined, digits = 1) => (v === null || v === undefined ? '–' : v.toFixed(digits))

const TIER: Record<string, string> = {
  IRON: 'Iron', BRONZE: 'Bronze', SILVER: 'Silver', GOLD: 'Gold', PLATINUM: 'Platinum', EMERALD: 'Emerald',
  DIAMOND: 'Diamond', MASTER: 'Master', GRANDMASTER: 'Grandmaster', CHALLENGER: 'Challenger',
}
const APEX = new Set(['MASTER', 'GRANDMASTER', 'CHALLENGER'])

export function rankText(r: Rank | null): string {
  if (!r) return 'Unranked'
  const tier = TIER[r.tier] ?? r.tier
  const div = APEX.has(r.tier) ? '' : ` ${r.division}`
  return `${tier}${div} ${r.lp ?? 0} LP`
}

export function timeAgo(iso: string | null): string {
  if (!iso) return 'never'
  const s = Math.round((Date.now() - new Date(iso).getTime()) / 1000)
  if (s < 60) return 'just now'
  if (s < 3600) return `${Math.round(s / 60)} min ago`
  if (s < 86400) return `${Math.round(s / 3600)} h ago`
  return `${Math.round(s / 86400)} d ago`
}

export function shortDate(iso: string): string {
  return new Date(iso).toLocaleDateString(undefined, { day: 'numeric', month: 'short' })
}
