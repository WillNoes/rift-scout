import type {
  Draft, DraftInput, DraftType, GameSource, Player, PlayerStats, Role, Series, Settings, SyncStatus,
  TeamDetail, TeamDraftStats, TeamOverview, TeamSummary,
} from './types'

export class ApiError extends Error {
  constructor(public status: number, message: string) { super(message) }
}

async function request<T>(method: string, path: string, body?: unknown): Promise<T> {
  const res = await fetch('/api' + path, {
    method,
    headers: body === undefined ? undefined : { 'Content-Type': 'application/json' },
    body: body === undefined ? undefined : JSON.stringify(body),
  })
  if (!res.ok) {
    let message = `Request failed (${res.status})`
    try {
      const err = await res.json()
      if (err?.message) message = err.message
    } catch { /* not JSON */ }
    throw new ApiError(res.status, message)
  }
  if (res.status === 204) return undefined as T
  return res.json() as Promise<T>
}

const qs = (params: Record<string, string | number | undefined | null>) => {
  const p = new URLSearchParams()
  for (const [k, v] of Object.entries(params)) if (v !== undefined && v !== null && v !== '') p.set(k, String(v))
  const s = p.toString()
  return s ? '?' + s : ''
}

export const api = {
  teams: () => request<TeamSummary[]>('GET', '/teams'),
  team: (id: number) => request<TeamDetail>('GET', `/teams/${id}`),
  createTeam: (name: string, ours: boolean, notes?: string) => request<TeamDetail>('POST', '/teams', { name, ours, notes }),
  updateTeam: (id: number, name: string, notes: string | null) => request<TeamDetail>('PUT', `/teams/${id}`, { name, notes }),
  deleteTeam: (id: number) => request<void>('DELETE', `/teams/${id}`),
  teamOverview: (id: number, sources: GameSource[], top = 6) =>
    request<TeamOverview>('GET', `/teams/${id}/overview${qs({ sources: sources.join(','), top })}`),
  teamDraftStats: (id: number, type: DraftType | '', last: number | '', game: number | '' = '') =>
    request<TeamDraftStats>('GET', `/teams/${id}/draft-stats${qs({ type, last, game })}`),
  series: (id: number) => request<Series>('GET', `/series/${id}`),

  addPlayer: (teamId: number, riotId: string, role: Role | null) =>
    request<Player>('POST', `/teams/${teamId}/players`, { riotId, role }),
  updatePlayer: (id: number, riotId: string, role: Role | null) => request<Player>('PUT', `/players/${id}`, { riotId, role }),
  deletePlayer: (id: number) => request<void>('DELETE', `/players/${id}`),
  playerStats: (id: number, sources: GameSource[]) =>
    request<PlayerStats>('GET', `/players/${id}/champions${qs({ sources: sources.join(',') })}`),

  drafts: (teamId?: number) => request<Draft[]>('GET', `/drafts${qs({ teamId })}`),
  draft: (id: number) => request<Draft>('GET', `/drafts/${id}`),
  createDraft: (d: DraftInput) => request<Draft>('POST', '/drafts', d),
  updateDraft: (id: number, d: DraftInput) => request<Draft>('PUT', `/drafts/${id}`, d),
  deleteDraft: (id: number) => request<void>('DELETE', `/drafts/${id}`),

  syncStatus: () => request<SyncStatus>('GET', '/sync/status'),
  syncAll: () => request<SyncStatus>('POST', '/sync'),
  syncTeam: (id: number) => request<SyncStatus>('POST', `/sync/teams/${id}`),
  syncPlayer: (id: number) => request<SyncStatus>('POST', `/sync/players/${id}`),

  settings: () => request<Settings>('GET', '/settings'),
  saveRiotKey: (apiKey: string) => request<Settings>('PUT', '/settings/riot-key', { apiKey }),
  testRiotKey: () => request<{ ok: boolean; status: number; message: string }>('POST', '/settings/riot-key/test'),
}
