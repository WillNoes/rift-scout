// Mirrors the backend's ApiDtos / stats records.

export type Role = 'TOP' | 'JUNGLE' | 'MID' | 'BOT' | 'SUPPORT'
export type Side = 'BLUE' | 'RED'
export type GameSource = 'SOLO' | 'FLEX' | 'SCRIM'
export type DraftType = 'SCRIM' | 'OFFICIAL'

export const ROLES: Role[] = ['TOP', 'JUNGLE', 'MID', 'BOT', 'SUPPORT']
export const ROLE_LABEL: Record<Role, string> = { TOP: 'Top', JUNGLE: 'Jungle', MID: 'Mid', BOT: 'Bot', SUPPORT: 'Support' }
export const SOURCE_LABEL: Record<GameSource, string> = { SOLO: 'Solo/Duo', FLEX: 'Flex', SCRIM: 'Scrims' }

export interface TeamSummary { id: number; name: string; ours: boolean; notes: string | null; playerCount: number; draftCount: number }
export interface Rank { tier: string; division: string; lp: number | null; wins: number | null; losses: number | null }
export interface Player {
  id: number; teamId: number; teamName: string; gameName: string; tagLine: string; riotId: string
  role: Role | null; resolved: boolean; solo: Rank | null; flex: Rank | null
  lastSyncedAt: string | null; lastSyncError: string | null; rankedGamesStored: number
}
export interface TeamDetail { id: number; name: string; ours: boolean; notes: string | null; players: Player[] }

export interface ChampionStats {
  champion: string; games: number; wins: number; winRate: number
  avgKills: number | null; avgDeaths: number | null; avgAssists: number | null
  kda: number | null; csPerMin: number | null; gamesBySource: Partial<Record<GameSource, number>>
}
export interface RecentGame {
  source: GameSource; playedAt: string | null; playedOn: string | null; champion: string; role: Role | null
  win: boolean; kills: number | null; deaths: number | null; assists: number | null; cs: number | null
  durationSec: number | null; draftId: number | null; opponent: string | null
}
export interface PlayerStats {
  player: Player; sources: GameSource[]; games: number; wins: number; winRate: number
  champions: ChampionStats[]; recent: RecentGame[]
}
export interface RosterEntry { player: Player; games: number; topChampions: ChampionStats[] }
export interface TeamOverview { team: TeamDetail; sources: GameSource[]; roster: RosterEntry[] }

export interface Pick {
  side: Side; order: number; role: Role | null; champion: string; playerId: number | null; playerName: string | null
  kills: number | null; deaths: number | null; assists: number | null; cs: number | null
}
export interface Ban { side: Side; order: number; champion: string }
export interface Draft {
  id: number; playedAt: string; patch: string | null; type: DraftType
  blueTeamId: number | null; blueTeamName: string; blueLabel: string | null
  redTeamId: number | null; redTeamName: string; redLabel: string | null
  winner: Side | null; durationMin: number | null; notes: string | null; picks: Pick[]; bans: Ban[]
  series: SeriesRef | null; gameNumber: number | null
}
export type SeriesFormat = 'BEST_OF' | 'FIXED'
export interface SeriesRef { id: number; format: SeriesFormat; games: number; fearless: boolean; label: string }
export interface Series extends SeriesRef { finished: boolean; nextGameNumber: number; drafts: Draft[] }
export interface NewSeries { format: SeriesFormat; games: number; fearless: boolean }
export type DraftInput = Omit<Draft, 'id' | 'blueTeamName' | 'redTeamName' | 'picks' | 'series' | 'gameNumber'> & {
  picks: Omit<Pick, 'playerName'>[]
  seriesId?: number | null
  newSeries?: NewSeries | null
  gameNumber?: number | null
}

export interface ChampCount { champion: string; count: number; wins: number; winRate: number }
export interface Presence { champion: string; picks: number; bans: number; bansAgainst: number; gamesPresent: number; presence: number }
export interface SideRecord { games: number; wins: number; winRate: number }
export interface TeamDraftStats {
  teamId: number; games: number; wins: number; winRate: number; blue: SideRecord; red: SideRecord
  picks: ChampCount[]; bans: ChampCount[]; bansAgainst: ChampCount[]; firstPicks: ChampCount[]
  pickedAgainst: ChampCount[]; presence: Presence[]; picksByRole: Partial<Record<Role, ChampCount[]>>
}

export interface SyncStatus {
  running: boolean; scope: string | null; currentPlayer: string | null; done: number; total: number
  newGames: number; gamesFetched: number; gamesToFetch: number; startedAt: string | null; finishedAt: string | null; errors: string[]
}
export interface Settings {
  riotKeyConfigured: boolean; riotKeyHint: string | null; riotKeySavedAt: string | null
  platform: string; region: string; autoSyncEnabled: boolean; autoSyncCron: string
}
