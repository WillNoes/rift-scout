import { createContext, useCallback, useContext, useEffect, useRef, useState, type ReactNode } from 'react'
import { api } from '../api'
import type { SyncStatus } from '../types'

interface SyncCtx {
  status: SyncStatus | null
  start: (fn: () => Promise<SyncStatus>) => Promise<void>
  error: string | null
  /** Increments each time a sync finishes, so pages can reload their data. */
  finishedCount: number
}

const Ctx = createContext<SyncCtx | null>(null)

export function SyncProvider({ children }: { children: ReactNode }) {
  const [status, setStatus] = useState<SyncStatus | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [finishedCount, setFinished] = useState(0)
  const wasRunning = useRef(false)

  const poll = useCallback(async () => {
    try {
      const s = await api.syncStatus()
      setStatus(s)
      if (wasRunning.current && !s.running) setFinished(n => n + 1)
      wasRunning.current = s.running
    } catch { /* backend down; try again next tick */ }
  }, [])

  useEffect(() => {
    poll()
    const t = setInterval(poll, status?.running ? 2000 : 15000)
    return () => clearInterval(t)
  }, [poll, status?.running])

  const start = useCallback(async (fn: () => Promise<SyncStatus>) => {
    setError(null)
    try {
      const s = await fn()
      wasRunning.current = s.running
      setStatus(s)
    } catch (e) {
      setError(e instanceof Error ? e.message : String(e))
    }
  }, [])

  return <Ctx.Provider value={{ status, start, error, finishedCount }}>{children}</Ctx.Provider>
}

export function useSync() {
  const c = useContext(Ctx)
  if (!c) throw new Error('useSync outside SyncProvider')
  return c
}

/** Small live status shown in the sidebar. */
export function SyncStatusLine() {
  const { status, error } = useSync()
  if (error) return <p className="sync-line error" role="alert">{error}</p>
  if (!status) return null
  if (status.running) {
    return (
      <p className="sync-line running" aria-live="polite">
        Syncing {status.currentPlayer ?? '…'} (player {Math.min(status.done + 1, status.total)} of {status.total})
        {status.gamesToFetch > 0 && <span className="block">Game {status.gamesFetched} of {status.gamesToFetch}</span>}
        <span className="sync-progress">
          <span style={{ width: `${(100 * (status.done + (status.gamesToFetch ? status.gamesFetched / status.gamesToFetch : 0))) / Math.max(1, status.total)}%` }} />
        </span>
      </p>
    )
  }
  if (status.finishedAt) {
    return (
      <div className="sync-line" aria-live="polite">
        Last sync added {status.newGames} {status.newGames === 1 ? 'game' : 'games'}
        {status.errors.length > 0 && (
          <ul className="sync-errors">{status.errors.map((e, i) => <li key={i}>{e}</li>)}</ul>
        )}
      </div>
    )
  }
  return null
}
