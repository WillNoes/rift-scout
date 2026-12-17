import { useEffect, useState } from 'react'
import { BrowserRouter, Navigate, NavLink, Route, Routes, useLocation } from 'react-router-dom'
import { api } from './api'
import { ChampionProvider } from './champions'
import { SyncProvider, SyncStatusLine, useSync } from './components/Sync'
import { useLoad } from './hooks'
import DraftEditorPage from './pages/DraftEditorPage'
import DraftsPage from './pages/DraftsPage'
import PlayerPage from './pages/PlayerPage'
import SettingsPage from './pages/SettingsPage'
import TeamPage from './pages/TeamPage'
import TeamsPage from './pages/TeamsPage'

export default function App() {
  return (
    <BrowserRouter>
      <ChampionProvider>
        <SyncProvider>
          <div className="shell">
            <Sidebar />
            <main className="main" id="main">
              <Routes>
                <Route path="/" element={<Home />} />
                <Route path="/teams" element={<TeamsPage />} />
                <Route path="/teams/:id" element={<TeamPage />} />
                <Route path="/players/:id" element={<PlayerPage />} />
                <Route path="/drafts" element={<DraftsPage />} />
                <Route path="/drafts/new" element={<DraftEditorPage />} />
                <Route path="/drafts/:id" element={<DraftEditorPage />} />
                <Route path="/settings" element={<SettingsPage />} />
                <Route path="*" element={<p className="empty">Page not found.</p>} />
              </Routes>
            </main>
          </div>
        </SyncProvider>
      </ChampionProvider>
    </BrowserRouter>
  )
}

function Sidebar() {
  const location = useLocation()
  const [changed, setChanged] = useState(0)
  useEffect(() => {
    const bump = () => setChanged(n => n + 1)
    window.addEventListener('teams-changed', bump)
    return () => window.removeEventListener('teams-changed', bump)
  }, [])
  const { data: teams } = useLoad(api.teams, [location.pathname, changed])
  const ours = teams?.find(t => t.ours)
  const { status, start } = useSync()
  return (
    <nav className="sidebar" aria-label="Main">
      <a className="skip" href="#main">Skip to content</a>
      <div className="brand">
        <span className="brand-mark" aria-hidden="true"><i className="b" /><i className="r" /></span>
        TeamManager
      </div>
      <ul className="nav">
        {ours && <li><NavLink to={`/teams/${ours.id}`}>{ours.name}</NavLink></li>}
        <li><NavLink to="/teams" end>Teams</NavLink></li>
        <li><NavLink to="/drafts" end>Drafts</NavLink></li>
        <li><NavLink to="/drafts/new">Add draft</NavLink></li>
        <li><NavLink to="/settings">Settings</NavLink></li>
      </ul>
      <div className="sidebar-foot">
        <button type="button" className="btn small" disabled={status?.running} onClick={() => start(api.syncAll)}>
          {status?.running ? 'Syncing…' : 'Sync all players'}
        </button>
        <SyncStatusLine />
      </div>
    </nav>
  )
}

function Home() {
  const { data: teams, error } = useLoad(api.teams, [])
  if (error) return <p className="error-box">Can't reach the backend: {error}. Is it running on port 8090?</p>
  if (!teams) return <p className="loading">Loading…</p>
  const ours = teams.find(t => t.ours)
  return <Navigate to={ours ? `/teams/${ours.id}` : '/teams'} replace />
}
