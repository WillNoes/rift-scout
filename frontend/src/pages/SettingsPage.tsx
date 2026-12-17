import { useState, type FormEvent } from 'react'
import { api } from '../api'
import { timeAgo } from '../format'
import { useLoad } from '../hooks'

export default function SettingsPage() {
  const { data: s, error, setData } = useLoad(api.settings, [])
  const [key, setKey] = useState('')
  const [msg, setMsg] = useState<string | null>(null)
  const [err, setErr] = useState<string | null>(null)
  const [test, setTest] = useState<{ ok: boolean; message: string } | null>(null)
  const [testing, setTesting] = useState(false)

  const runTest = async () => {
    setTesting(true); setTest(null)
    try { setTest(await api.testRiotKey()) } catch (e) { setTest({ ok: false, message: (e as Error).message }) }
    finally { setTesting(false) }
  }

  const save = async (e: FormEvent) => {
    e.preventDefault()
    setMsg(null); setErr(null)
    try {
      setData(await api.saveRiotKey(key))
      setKey('')
      setMsg('Key saved. Checking it with Riot…')
      await runTest()
      setMsg(null)
    } catch (er) { setErr((er as Error).message) }
  }

  return (
    <div className="page narrow">
      <header className="page-head"><div><h1>Settings</h1></div></header>
      {error && <p className="error-box">{error}</p>}
      {s && (
        <>
          <h2 className="section-title">Riot API key</h2>
          <p>
            {s.riotKeyConfigured
              ? <>Active key: <code>{s.riotKeyHint}</code>{s.riotKeySavedAt && <>, saved {timeAgo(s.riotKeySavedAt)}</>}.</>
              : 'No key yet, so syncing is off.'}
          </p>
          <p className="muted small">
            Get one at developer.riotgames.com. Development keys expire after 24 hours; register a Personal API Key
            for this app so you don’t have to paste a new one every day.
          </p>
          <form className="inline-form" onSubmit={save}>
            <label className="field grow">
              <span>New key</span>
              <input type="password" autoComplete="off" value={key} onChange={e => setKey(e.target.value)} placeholder="RGAPI-…" required />
            </label>
            <button className="btn" type="submit">Save key</button>
          </form>
          {s.riotKeyConfigured && (
            <button type="button" className="btn ghost" onClick={runTest} disabled={testing}>
              {testing ? 'Testing…' : 'Test key'}
            </button>
          )}
          {msg && <p className="ok-box" role="status">{msg}</p>}
          {test && <p className={test.ok ? 'ok-box' : 'error-box'} role="status">{test.message}</p>}
          {err && <p className="error-box" role="alert">{err}</p>}

          <h2 className="section-title">Sync</h2>
          <p>
            Region {s.platform.toUpperCase()} ({s.region}).{' '}
            {s.autoSyncEnabled ? <>Every player syncs automatically on the schedule <code>{s.autoSyncCron}</code>.</> : 'Automatic sync is off.'}
          </p>
          <p className="muted small">Change these in <code>backend/src/main/resources/application.properties</code>.</p>
        </>
      )}
      {s && (
        <p className="muted small legal">
          TeamManager isn’t endorsed by Riot Games and doesn’t reflect the views or opinions of Riot Games or anyone
          officially involved in producing or managing Riot Games properties. Riot Games and all associated properties
          are trademarks or registered trademarks of Riot Games, Inc.
        </p>
      )}
    </div>
  )
}
