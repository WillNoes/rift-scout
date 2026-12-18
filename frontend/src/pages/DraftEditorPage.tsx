import { useEffect, useMemo, useState, type FormEvent } from 'react'
import { useNavigate, useParams, useSearchParams } from 'react-router-dom'
import { api } from '../api'
import { patchFromVersion, useChampions } from '../champions'
import { LockedStrip } from '../components/LockedStrip'
import { ChampionPicker } from '../components/ChampionPicker'
import { useLoad } from '../hooks'
import { FORMAT_OPTIONS, fearlessLocks } from '../series'
import {
  ROLE_LABEL, ROLES, type Draft, type DraftInput, type DraftType, type NewSeries, type Player, type Pick as DraftPick,
  type Role, type Series, type SeriesFormat, type Side,
} from '../types'

/** 'enemy' = a team you don't track (random scrim opponent). */
type SideTeam = number | 'enemy'

interface Slot {
  champion: string
  role: Role | ''
  playerId: number | ''
  // Not editable any more, but kept so editing an older draft doesn't wipe numbers it already has
  extra: Pick<DraftPick, 'kills' | 'deaths' | 'assists' | 'cs'>
}
interface SideState { teamId: SideTeam; label: string; bans: string[]; picks: Slot[] }

const NO_EXTRA = { kills: null, deaths: null, assists: null, cs: null }
const emptySlot = (i: number): Slot => ({ champion: '', role: ROLES[i], playerId: '', extra: NO_EXTRA })
const emptySide = (teamId: SideTeam): SideState => ({
  teamId, label: '', bans: ['', '', '', '', ''], picks: [0, 1, 2, 3, 4].map(emptySlot),
})
const today = () => {
  const d = new Date() // local date, not UTC, so a scrim at 00:30 gets the right day
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

function fromDraft(d: Draft, side: Side): SideState {
  const teamId = side === 'BLUE' ? d.blueTeamId : d.redTeamId
  const st = emptySide(teamId ?? 'enemy')
  st.label = (side === 'BLUE' ? d.blueLabel : d.redLabel) ?? ''
  for (const b of d.bans.filter(b => b.side === side)) st.bans[b.order - 1] = b.champion
  for (const p of d.picks.filter(p => p.side === side)) {
    st.picks[p.order - 1] = {
      champion: p.champion, role: p.role ?? '', playerId: p.playerId ?? '',
      extra: { kills: p.kills, deaths: p.deaths, assists: p.assists, cs: p.cs },
    }
  }
  return st
}

export default function DraftEditorPage() {
  const params = useParams()
  const editingId = params.id ? Number(params.id) : null
  const [search] = useSearchParams()
  const seriesParam = Number(search.get('series')) || null // adding the next game of this series
  const navigate = useNavigate()
  const champs = useChampions()
  const { data: teams } = useLoad(api.teams, [])

  const [playedAt, setPlayedAt] = useState(today())
  const [patch, setPatch] = useState('')
  const [type, setType] = useState<DraftType>('SCRIM')
  const [duration, setDuration] = useState<number | null>(null) // kept from older drafts, no longer edited
  const [winner, setWinner] = useState<Side | null>(null)
  const [notes, setNotes] = useState('')
  const [blue, setBlue] = useState<SideState>(emptySide('enemy'))
  const [red, setRed] = useState<SideState>(emptySide('enemy'))
  const [defaultsSet, setDefaultsSet] = useState(editingId !== null || seriesParam !== null)
  const [formatChoice, setFormatChoice] = useState<string>('single') // new series: 'BEST_OF:3' etc.
  const [fearless, setFearless] = useState(true)
  const [series, setSeries] = useState<Series | null>(null)
  const [gameNumber, setGameNumber] = useState(1)
  const [error, setError] = useState<string | null>(null)
  const [saving, setSaving] = useState(false)
  const [loaded, setLoaded] = useState(editingId === null && seriesParam === null)

  // Load an existing draft
  useEffect(() => {
    if (editingId === null) return
    api.draft(editingId).then(d => {
      setPlayedAt(d.playedAt); setPatch(d.patch ?? ''); setType(d.type)
      setDuration(d.durationMin); setWinner(d.winner); setNotes(d.notes ?? '')
      setBlue(fromDraft(d, 'BLUE')); setRed(fromDraft(d, 'RED'))
      setGameNumber(d.gameNumber ?? 1)
      if (d.series) return api.series(d.series.id).then(setSeries)
    }).then(() => setLoaded(true)).catch(e => setError((e as Error).message))
  }, [editingId])

  // Next game of a series: same teams and patch as the last game; you swap sides if needed
  useEffect(() => {
    if (editingId !== null || seriesParam === null) return
    api.series(seriesParam).then(s => {
      setSeries(s)
      setGameNumber(s.nextGameNumber)
      const last = [...s.drafts].sort((a, b) => (b.gameNumber ?? 1) - (a.gameNumber ?? 1))[0]
      if (last) {
        setType(last.type); setPatch(last.patch ?? ''); setPlayedAt(last.playedAt)
        setBlue({ ...emptySide(last.blueTeamId ?? 'enemy'), label: last.blueLabel ?? '' })
        setRed({ ...emptySide(last.redTeamId ?? 'enemy'), label: last.redLabel ?? '' })
      }
      setLoaded(true)
    }).catch(e => setError((e as Error).message))
  }, [editingId, seriesParam])

  const locks = useMemo(() => fearlessLocks(series, gameNumber), [series, gameNumber])

  // New draft: your team on blue; red is the opponent from ?team=, otherwise just "enemy"
  useEffect(() => {
    if (defaultsSet || !teams) return
    const ours = teams.find(t => t.ours)
    const fromQuery = Number(search.get('team')) || null
    setBlue(s => ({ ...s, teamId: ours?.id ?? 'enemy' }))
    setRed(s => ({ ...s, teamId: fromQuery && fromQuery !== ours?.id ? fromQuery : 'enemy' }))
    setDefaultsSet(true)
  }, [teams, defaultsSet, search])

  useEffect(() => {
    if (editingId === null && !patch && champs.version) setPatch(patchFromVersion(champs.version))
  }, [champs.version, editingId, patch])

  const { data: blueTeam } = useLoad(() => (blue.teamId !== 'enemy' ? api.team(blue.teamId) : Promise.resolve(null)), [blue.teamId])
  const { data: redTeam } = useLoad(() => (red.teamId !== 'enemy' ? api.team(red.teamId) : Promise.resolve(null)), [red.teamId])

  // Fill in players by role when a roster loads (new drafts only, empty slots only)
  useEffect(() => { if (editingId === null && blueTeam) setBlue(s => autoAssign(s, blueTeam.players)) }, [blueTeam, editingId])
  useEffect(() => { if (editingId === null && redTeam) setRed(s => autoAssign(s, redTeam.players)) }, [redTeam, editingId])

  const taken = useMemo(() => {
    const set = new Set<string>()
    for (const s of [blue, red]) {
      s.bans.forEach(b => b && set.add(b.toLowerCase()))
      s.picks.forEach(p => p.champion && set.add(p.champion.toLowerCase()))
    }
    return set
  }, [blue, red])

  const sideName = (s: SideState) =>
    s.teamId === 'enemy' ? (s.label.trim() || 'Enemy') : (teams?.find(t => t.id === s.teamId)?.name ?? '')

  const swapSides = () => {
    const b = blue
    setBlue(red)
    setRed(b)
    setWinner(w => (w === 'BLUE' ? 'RED' : w === 'RED' ? 'BLUE' : null))
  }

  const submit = async (e: FormEvent) => {
    e.preventDefault()
    setError(null)
    if (blue.teamId === 'enemy' && red.teamId === 'enemy') { setError('At least one side has to be one of your teams.'); return }
    if (blue.teamId === red.teamId) { setError('Blue and red side must be different teams.'); return }
    const sideInput = (s: SideState) => ({
      teamId: s.teamId === 'enemy' ? null : s.teamId,
      label: s.teamId === 'enemy' ? (s.label.trim() || null) : null,
    })
    const b = sideInput(blue), r = sideInput(red)
    let newSeries: NewSeries | null = null
    if (editingId === null && !series && formatChoice !== 'single') {
      const [format, games] = formatChoice.split(':')
      newSeries = { format: format as SeriesFormat, games: Number(games), fearless }
    }
    const input: DraftInput = {
      seriesId: editingId === null && series ? series.id : null,
      gameNumber: editingId === null && series ? gameNumber : null,
      newSeries,
      playedAt, patch: patch || null, type,
      blueTeamId: b.teamId, blueLabel: b.label, redTeamId: r.teamId, redLabel: r.label,
      winner, durationMin: duration, notes: notes || null,
      picks: (['BLUE', 'RED'] as Side[]).flatMap(side => (side === 'BLUE' ? blue : red).picks
        .map((p, i) => ({ p, i }))
        .filter(({ p }) => p.champion)
        .map(({ p, i }) => ({
          side, order: i + 1, role: p.role || null, champion: p.champion, playerId: p.playerId || null, ...p.extra,
        }))),
      bans: (['BLUE', 'RED'] as Side[]).flatMap(side => (side === 'BLUE' ? blue : red).bans
        .map((champion, i) => ({ side, order: i + 1, champion }))
        .filter(b => b.champion)),
    }
    setSaving(true)
    try {
      if (editingId) await api.updateDraft(editingId, input)
      else await api.createDraft(input)
      navigate('/drafts')
    } catch (err) {
      setError((err as Error).message)
    } finally {
      setSaving(false)
    }
  }

  const remove = async () => {
    if (!editingId || !confirm('Delete this draft? Its picks are removed from all stats.')) return
    try { await api.deleteDraft(editingId); navigate('/drafts') } catch (err) { setError((err as Error).message) }
  }

  if (!loaded) return error ? <p className="error-box">{error}</p> : <p className="loading">Loading…</p>

  return (
    <form className="page draft-editor" onSubmit={submit}>
      <header className="page-head">
        <div>
          <h1>{series ? `Game ${gameNumber}` : editingId ? 'Edit draft' : 'Add draft'}</h1>
          <p className="muted">
            {series ? <>Part of a {series.label} series. </> : null}
            Picks are numbered in the order each side locked them in. Only the champions are required.
          </p>
        </div>
      </header>

      <div className="meta-row">
        <label className="field"><span>Date</span>
          <input type="date" value={playedAt} onChange={e => setPlayedAt(e.target.value)} required />
        </label>
        <label className="field"><span>Game type</span>
          <select value={type} onChange={e => setType(e.target.value as DraftType)}>
            <option value="SCRIM">Scrim</option>
            <option value="OFFICIAL">Official match</option>
          </select>
        </label>
        <label className="field"><span>Patch</span>
          <input value={patch} onChange={e => setPatch(e.target.value)} placeholder="15.24" maxLength={20} size={8} />
        </label>
        {editingId === null && !series && (
          <>
            <label className="field"><span>Format</span>
              <select value={formatChoice} onChange={e => setFormatChoice(e.target.value)}>
                {FORMAT_OPTIONS.map(o => <option key={o.value} value={o.value}>{o.label}</option>)}
              </select>
            </label>
            {formatChoice !== 'single' && (
              <label className="check inline-check">
                <input type="checkbox" checked={fearless} onChange={e => setFearless(e.target.checked)} />
                Fearless
              </label>
            )}
          </>
        )}
        <button type="button" className="btn ghost swap-btn" onClick={swapSides}>Swap sides</button>
      </div>

      {locks.size > 0 && <LockedStrip locks={locks} />}

      <div className="board">
        {(['BLUE', 'RED'] as Side[]).map(side => {
          const st = side === 'BLUE' ? blue : red
          const set = side === 'BLUE' ? setBlue : setRed
          const roster = (side === 'BLUE' ? blueTeam : redTeam)?.players ?? []
          const label = side === 'BLUE' ? 'Blue' : 'Red'
          const isEnemy = st.teamId === 'enemy'
          return (
            <section key={side} className={`board-side ${side.toLowerCase()}`} aria-label={`${label} side`}>
              <div className="side-head">
                <label className="field side-team">
                  <span>{label} side</span>
                  <select value={String(st.teamId)}
                          onChange={e => {
                            const v = e.target.value
                            set(s => ({ ...s, teamId: v === 'enemy' ? 'enemy' : Number(v), picks: s.picks.map(p => ({ ...p, playerId: '' })) }))
                          }}>
                    <option value="enemy">Enemy (not tracked)</option>
                    {teams?.map(t => <option key={t.id} value={t.id}>{t.name}</option>)}
                  </select>
                </label>
                {isEnemy && (
                  <label className="field enemy-name">
                    <span>Name (optional)</span>
                    <input value={st.label} maxLength={60} placeholder="e.g. Random EUW team"
                           onChange={e => set(s => ({ ...s, label: e.target.value }))} />
                  </label>
                )}
              </div>

              <div className="bans" role="group" aria-label={`${label} bans`}>
                {st.bans.map((b, i) => (
                  <ChampionPicker key={i} compact label={`${label} ban ${i + 1}`} placeholder={`Ban ${i + 1}`} value={b} taken={taken}
                                  onChange={c => set(s => ({ ...s, bans: s.bans.map((x, j) => (j === i ? c : x)) }))} />
                ))}
              </div>

              <ol className={'picks' + (isEnemy ? ' no-players' : '')}>
                {st.picks.map((p, i) => {
                  const update = (patchSlot: Partial<Slot>) =>
                    set(s => ({ ...s, picks: s.picks.map((x, j) => (j === i ? { ...x, ...patchSlot } : x)) }))
                  const usedPlayers = new Set(st.picks.filter((_, j) => j !== i).map(x => x.playerId).filter(Boolean))
                  return (
                    <li key={i} className="pick-row">
                      <span className="pick-no" aria-hidden="true">{side[0]}{i + 1}</span>
                      <ChampionPicker label={`${label} pick ${i + 1}`} value={p.champion} taken={taken} locked={locks}
                                      onChange={c => update({ champion: c })} />
                      <select aria-label={`${label} pick ${i + 1} role`} value={p.role}
                              onChange={e => {
                                const role = e.target.value as Role | ''
                                const match = roster.find(pl => pl.role === role && !usedPlayers.has(pl.id))
                                update({ role, playerId: p.playerId || (match?.id ?? '') })
                              }}>
                        <option value="">Role</option>
                        {ROLES.map(r => <option key={r} value={r}>{ROLE_LABEL[r]}</option>)}
                      </select>
                      {!isEnemy && (
                        <select aria-label={`${label} pick ${i + 1} player`} value={p.playerId}
                                onChange={e => update({ playerId: e.target.value ? Number(e.target.value) : '' })}>
                          <option value="">{roster.length ? 'Player' : 'No roster'}</option>
                          {roster.map(pl => (
                            <option key={pl.id} value={pl.id} disabled={usedPlayers.has(pl.id)}>{pl.gameName}</option>
                          ))}
                        </select>
                      )}
                    </li>
                  )
                })}
              </ol>
            </section>
          )
        })}
      </div>

      <fieldset className="winner">
        <legend>Result</legend>
        <button type="button" className="win-btn blue" aria-pressed={winner === 'BLUE'} onClick={() => setWinner('BLUE')}>
          {sideName(blue) || 'Blue'} won
        </button>
        <button type="button" className="win-btn red" aria-pressed={winner === 'RED'} onClick={() => setWinner('RED')}>
          {sideName(red) || 'Red'} won
        </button>
        {winner && <button type="button" className="btn ghost small" onClick={() => setWinner(null)}>Clear result</button>}
      </fieldset>

      <label className="field">
        <span>Notes</span>
        <textarea rows={3} value={notes} onChange={e => setNotes(e.target.value)} maxLength={2000}
                  placeholder="e.g. they first-picked K'Sante on blue again, jungler invaded level 1" />
      </label>

      {error && <p className="error-box" role="alert">{error}</p>}
      <div className="actions">
        <button className="btn" type="submit" disabled={saving}>{saving ? 'Saving…' : 'Save draft'}</button>
        {editingId && <button type="button" className="btn danger" onClick={remove}>Delete draft</button>}
      </div>
    </form>
  )
}

function autoAssign(s: SideState, roster: Player[]): SideState {
  const used = new Set(s.picks.map(p => p.playerId).filter(Boolean))
  let changed = false
  const picks = s.picks.map(p => {
    if (p.playerId || !p.role) return p
    const match = roster.find(pl => pl.role === p.role && !used.has(pl.id))
    if (!match) return p
    used.add(match.id)
    changed = true
    return { ...p, playerId: match.id }
  })
  return changed ? { ...s, picks } : s
}
