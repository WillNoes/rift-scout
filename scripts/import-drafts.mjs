#!/usr/bin/env node
/**
 * Adds the games of a scrim series to TeamManager from a small JSON file, so you don't have to click
 * every pick and ban into the form.
 *
 *   node scripts/import-drafts.mjs scripts/drafts/<file>.json            # save
 *   node scripts/import-drafts.mjs scripts/drafts/<file>.json --dry-run  # only show what would be sent
 *
 * The backend must be running (default http://localhost:8090, change with --api <url>).
 * Safe to run twice: games already saved in the series are skipped.
 *
 * File format (see scripts/drafts/ for a real example):
 * {
 *   "team": "Ragnarok",                      // your team in the app (falls back to the one marked "Your team")
 *   "enemy": "E4UL",                         // name shown for the untracked opponent
 *   "series": { "format": "FIXED", "games": 3, "fearless": true },  // FIXED = all games played, BEST_OF = Bo
 *   "firstGame": "latest",                   // "latest" = your team's most recent saved draft is game 1,
 *                                            // "new" = the first game in "games" starts the series
 *   "games": [
 *     { "game": 2, "us": "RED", "winner": "us",          // winner: "us" or "enemy"
 *       "date": "2026-12-18", "patch": "26.24",          // optional: default = same as game 1
 *       "blue": { "picks": [["Yunara", "BOT"], ...],     // in pick order B1..B5, role optional
 *                 "bans":  ["Kennen", ...] },            // in ban order
 *       "red":  { "picks": [...], "bans": [...] } }
 *   ]
 * }
 */
import { readFile } from 'node:fs/promises'

const args = process.argv.slice(2)
const file = args.find(a => !a.startsWith('--'))
const dryRun = args.includes('--dry-run')
const apiIdx = args.indexOf('--api')
const API = (apiIdx >= 0 ? args[apiIdx + 1] : 'http://localhost:8090').replace(/\/$/, '')

if (!file) {
  console.error('Usage: node scripts/import-drafts.mjs <file.json> [--dry-run] [--api http://localhost:8090]')
  process.exit(1)
}

const ROLES = ['TOP', 'JUNGLE', 'MID', 'BOT', 'SUPPORT']
const SIDES = ['BLUE', 'RED']
const norm = s => s.toLowerCase().replace(/[^a-z0-9]/g, '')
const other = side => (side === 'BLUE' ? 'RED' : 'BLUE')

/** Riot ids that differ from the champion's name (used only when Riot's champion list can't be loaded). */
const ALIASES = {
  renataglasc: 'Renata', renata: 'Renata', leblanc: 'Leblanc', wukong: 'MonkeyKing', nunuwillump: 'Nunu', nunu: 'Nunu',
  chogath: 'Chogath', kaisa: 'Kaisa', khazix: 'Khazix', ksante: 'KSante', belveth: 'Belveth', velkoz: 'Velkoz',
  kogmaw: 'KogMaw', reksai: 'RekSai', drmundo: 'DrMundo', jarvaniv: 'JarvanIV', masteryi: 'MasterYi',
  missfortune: 'MissFortune', twistedfate: 'TwistedFate', tahmkench: 'TahmKench', xinzhao: 'XinZhao',
  aurelionsol: 'AurelionSol', leesin: 'LeeSin', fiddlesticks: 'Fiddlesticks',
}

async function api(method, path, body) {
  let res
  try {
    res = await fetch(API + '/api' + path, {
      method,
      headers: body ? { 'Content-Type': 'application/json' } : undefined,
      body: body ? JSON.stringify(body) : undefined,
    })
  } catch {
    throw new Error(`Can't reach the backend at ${API}. Is "mvn spring-boot:run" running?`)
  }
  const text = await res.text()
  const data = text ? JSON.parse(text) : null
  if (!res.ok) throw new Error(data?.message ?? `${method} ${path} failed (${res.status})`)
  return data
}

/** Champion names -> Riot's ids ("Twisted Fate" -> "TwistedFate", "Renata Glasc" -> "Renata"). */
async function championResolver() {
  try {
    const versions = await (await fetch('https://ddragon.leagueoflegends.com/api/versions.json')).json()
    const data = await (await fetch(`https://ddragon.leagueoflegends.com/cdn/${versions[0]}/data/en_US/champion.json`)).json()
    const byKey = new Map()
    for (const c of Object.values(data.data)) { byKey.set(norm(c.id), c.id); byKey.set(norm(c.name), c.id) }
    return name => {
      const id = byKey.get(norm(name))
      if (!id) throw new Error(`Unknown champion "${name}". Check the spelling in the file.`)
      return id
    }
  } catch (e) {
    if (e.message?.startsWith('Unknown champion')) throw e
    console.warn("! Could not load the champion list from Riot; converting names myself.")
    return name => ALIASES[norm(name)] ?? name.replace(/[^A-Za-z0-9]/g, '')
  }
}

function draftToRequest(d) {
  return {
    playedAt: d.playedAt, patch: d.patch, type: d.type,
    blueTeamId: d.blueTeamId, blueLabel: d.blueLabel, redTeamId: d.redTeamId, redLabel: d.redLabel,
    winner: d.winner, durationMin: d.durationMin, notes: d.notes,
    picks: d.picks.map(({ playerName, ...p }) => p),
    bans: d.bans,
    seriesId: null, newSeries: null, gameNumber: null,
  }
}

const describeDraft = d =>
  `${d.playedAt}: ${d.blueTeamName} (${d.picks.filter(p => p.side === 'BLUE').map(p => p.champion).join(', ')}) vs ` +
  `${d.redTeamName} (${d.picks.filter(p => p.side === 'RED').map(p => p.champion).join(', ')})`

async function main() {
  const spec = JSON.parse(await readFile(file, 'utf8'))
  const champ = await championResolver()

  // Your team and its roster
  const teams = await api('GET', '/teams')
  let us = spec.team && teams.find(t => norm(t.name) === norm(spec.team))
  if (!us) {
    us = teams.find(t => t.ours)
    if (!us) throw new Error('No team marked "Your team" in the app.')
    if (spec.team) console.warn(`! No team called "${spec.team}"; using your team "${us.name}".`)
  }
  const roster = (await api('GET', `/teams/${us.id}`)).players
  console.log(`Team: ${us.name} (${roster.length} players)`)

  // The series: game 1 is your latest saved draft, or the first game in the file
  let seriesId = null
  let first = null
  if ((spec.firstGame ?? 'latest') === 'latest') {
    const drafts = await api('GET', `/drafts?teamId=${us.id}`)
    first = drafts[0]
    if (!first) throw new Error(`No saved drafts for ${us.name}. Save game 1 first, or set "firstGame": "new".`)
    console.log(`Game 1 = your latest draft, ${describeDraft(first)}`)
    if (first.series) {
      seriesId = first.series.id
      console.log(`  already part of a ${first.series.label} series`)
    } else if (!dryRun) {
      const updated = await api('PUT', `/drafts/${first.id}`, { ...draftToRequest(first), newSeries: spec.series })
      seriesId = updated.series.id
      console.log(`  turned into game 1 of a ${updated.series.label} series`)
    } else {
      console.log(`  (would become game 1 of a new series)`)
    }
  }

  const existing = seriesId ? new Set((await api('GET', `/series/${seriesId}`)).drafts.map(d => d.gameNumber)) : new Set()

  for (const g of spec.games) {
    if (existing.has(g.game)) {
      console.log(`- Game ${g.game} is already saved, skipped`)
      continue
    }
    const ourSide = g.us.toUpperCase()
    if (!SIDES.includes(ourSide)) throw new Error(`Game ${g.game}: "us" must be BLUE or RED`)
    const winner = g.winner === 'us' ? ourSide : g.winner === 'enemy' ? other(ourSide) : null

    const picks = [], bans = []
    for (const side of SIDES) {
      const s = g[side.toLowerCase()] ?? { picks: [], bans: [] }
      const used = new Set()
      s.picks.forEach((entry, i) => {
        const [name, roleRaw] = Array.isArray(entry) ? entry : [entry, null]
        const role = roleRaw ? roleRaw.toUpperCase() : null
        if (role && !ROLES.includes(role)) throw new Error(`Game ${g.game}: unknown role "${roleRaw}"`)
        let playerId = null
        if (side === ourSide && role) {
          const p = roster.find(pl => pl.role === role && !used.has(pl.id))
          if (p) { playerId = p.id; used.add(p.id) }
        }
        picks.push({ side, order: i + 1, role, champion: champ(name), playerId, kills: null, deaths: null, assists: null, cs: null })
      })
      s.bans.forEach((name, i) => bans.push({ side, order: i + 1, champion: champ(name) }))
    }

    const body = {
      playedAt: g.date ?? first?.playedAt ?? new Date().toISOString().slice(0, 10),
      patch: g.patch ?? first?.patch ?? null,
      type: g.type ?? 'SCRIM',
      blueTeamId: ourSide === 'BLUE' ? us.id : null, blueLabel: ourSide === 'BLUE' ? null : (spec.enemy ?? null),
      redTeamId: ourSide === 'RED' ? us.id : null, redLabel: ourSide === 'RED' ? null : (spec.enemy ?? null),
      winner, durationMin: null, notes: g.notes ?? null, picks, bans,
      seriesId, gameNumber: seriesId ? g.game : null,
      newSeries: !seriesId && g === spec.games[0] ? spec.series : null,
    }

    const result = winner ? (winner === ourSide ? `${us.name} won` : `${spec.enemy ?? 'enemy'} won`) : 'no result'
    if (dryRun) {
      console.log(`- Game ${g.game} (${us.name} on ${ourSide.toLowerCase()}, ${result}) would be sent as:`)
      console.log(JSON.stringify(body, null, 2))
      continue
    }
    const saved = await api('POST', '/drafts', body)
    if (!seriesId && saved.series) seriesId = saved.series.id
    const linked = picks.filter(p => p.playerId).length
    console.log(`✓ Game ${saved.gameNumber ?? g.game} saved (${us.name} on ${ourSide.toLowerCase()}, ${result}, ${linked}/5 picks linked to players)`)
  }
  console.log(dryRun ? 'Dry run: nothing was saved.' : 'Done. Open the Drafts page to check.')
}

main().catch(e => {
  console.error('✗ ' + e.message)
  process.exit(1)
})
