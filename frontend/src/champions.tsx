import { createContext, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'

// Champion names and icons come from Riot's public Data Dragon CDN (no API key needed).
const DDRAGON = 'https://ddragon.leagueoflegends.com'

export interface Champion { id: string; name: string }

interface ChampionData {
  version: string | null
  list: Champion[]
  find: (idOrName: string | null | undefined) => Champion | null
  icon: (id: string) => string | null
  /** Wide splash art (1215x717), good for banners. */
  splash: (id: string) => string
  /** Tall loading-screen art (308x560), good for pick slots. */
  loading: (id: string) => string
  name: (id: string | null | undefined) => string
}

const norm = (s: string) => s.toLowerCase().replace(/[^a-z0-9]/g, '')

const Ctx = createContext<ChampionData | null>(null)

export function ChampionProvider({ children }: { children: ReactNode }) {
  const [version, setVersion] = useState<string | null>(null)
  const [list, setList] = useState<Champion[]>([])

  useEffect(() => {
    let cancelled = false
    ;(async () => {
      try {
        const versions: string[] = await fetch(`${DDRAGON}/api/versions.json`).then(r => r.json())
        const v = versions[0]
        const data = await fetch(`${DDRAGON}/cdn/${v}/data/en_US/champion.json`).then(r => r.json())
        const champs = Object.values(data.data as Record<string, { id: string; name: string }>)
          .map(c => ({ id: c.id, name: c.name }))
          .sort((a, b) => a.name.localeCompare(b.name))
        if (!cancelled) { setVersion(v); setList(champs) }
      } catch {
        // Offline: the app still works, champions just show as text
      }
    })()
    return () => { cancelled = true }
  }, [])

  const value = useMemo<ChampionData>(() => {
    const byKey = new Map<string, Champion>()
    for (const c of list) { byKey.set(norm(c.id), c); byKey.set(norm(c.name), c) }
    const find = (s: string | null | undefined) => (s ? byKey.get(norm(s)) ?? null : null)
    return {
      version,
      list,
      find,
      icon: (id: string) => {
        const c = find(id)
        return version && c ? `${DDRAGON}/cdn/${version}/img/champion/${c.id}.png` : null
      },
      splash: (id: string) => `${DDRAGON}/cdn/img/champion/splash/${find(id)?.id ?? id}_0.jpg`,
      loading: (id: string) => `${DDRAGON}/cdn/img/champion/loading/${find(id)?.id ?? id}_0.jpg`,
      name: (id) => (id ? find(id)?.name ?? id : ''),
    }
  }, [version, list])

  return <Ctx.Provider value={value}>{children}</Ctx.Provider>
}

export function useChampions(): ChampionData {
  const c = useContext(Ctx)
  if (!c) throw new Error('useChampions outside ChampionProvider')
  return c
}

/** "15.24.1" -> "15.24", used as the default patch on new drafts. */
export function patchFromVersion(v: string | null): string {
  if (!v) return ''
  const [a, b] = v.split('.')
  return a && b ? `${a}.${b}` : v
}
