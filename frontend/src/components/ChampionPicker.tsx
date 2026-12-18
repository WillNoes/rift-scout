import { useEffect, useId, useMemo, useRef, useState } from 'react'
import { useChampions } from '../champions'
import { ChampIcon } from './ChampIcon'

interface Props {
  value: string
  onChange: (championId: string) => void
  taken?: Set<string>          // champions already used elsewhere in the draft
  locked?: Map<string, number> // fearless: champion -> earlier game it was picked in
  placeholder?: string
  label: string                // for screen readers, e.g. "Blue pick 1"
  compact?: boolean
}

/** Type-to-search champion box with icons. Arrow keys + Enter to choose, Escape to close. */
export function ChampionPicker({ value, onChange, taken, locked, placeholder = 'Champion', label, compact }: Props) {
  const champs = useChampions()
  const [query, setQuery] = useState('')
  const [open, setOpen] = useState(false)
  const [active, setActive] = useState(0)
  const listId = useId()
  const wrap = useRef<HTMLDivElement>(null)

  const matches = useMemo(() => {
    const q = query.trim().toLowerCase().replace(/[^a-z0-9]/g, '')
    const list = champs.list.filter(c => !q || c.name.toLowerCase().replace(/[^a-z0-9]/g, '').includes(q))
    // names that start with the query first
    return list.sort((a, b) => {
      const as = a.name.toLowerCase().startsWith(query.toLowerCase()) ? 0 : 1
      const bs = b.name.toLowerCase().startsWith(query.toLowerCase()) ? 0 : 1
      return as - bs || a.name.localeCompare(b.name)
    }).slice(0, 12)
  }, [champs.list, query])

  useEffect(() => {
    const close = (e: MouseEvent) => { if (!wrap.current?.contains(e.target as Node)) setOpen(false) }
    document.addEventListener('mousedown', close)
    return () => document.removeEventListener('mousedown', close)
  }, [])

  const choose = (id: string) => {
    onChange(id)
    setQuery('')
    setOpen(false)
  }

  const lockedIn = (id: string) => (id.toLowerCase() !== value.toLowerCase() ? locked?.get(id.toLowerCase()) : undefined)
  const isTaken = (id: string) =>
    (!!taken?.has(id.toLowerCase()) && id.toLowerCase() !== value.toLowerCase()) || lockedIn(id) !== undefined

  return (
    <div className={'picker' + (compact ? ' compact' : '')} ref={wrap}>
      {value && !open ? (
        <button type="button" className="picker-value" onClick={() => setOpen(true)} aria-label={`${label}: ${champs.name(value)}. Change`}>
          <ChampIcon id={value} size={compact ? 28 : 32} />
          {!compact && <span>{champs.name(value)}</span>}
        </button>
      ) : (
        <input
          autoFocus={open && !!value}
          aria-label={label}
          role="combobox"
          aria-expanded={open}
          aria-controls={listId}
          aria-autocomplete="list"
          placeholder={placeholder}
          value={query}
          onFocus={() => setOpen(true)}
          onChange={e => { setQuery(e.target.value); setActive(0); setOpen(true) }}
          onKeyDown={e => {
            if (e.key === 'ArrowDown') { e.preventDefault(); setActive(a => Math.min(a + 1, matches.length - 1)) }
            else if (e.key === 'ArrowUp') { e.preventDefault(); setActive(a => Math.max(a - 1, 0)) }
            else if (e.key === 'Enter') {
              e.preventDefault()
              const m = matches[active]
              if (m && !isTaken(m.id)) choose(m.id)
            } else if (e.key === 'Escape') { setOpen(false); setQuery('') }
          }}
          onBlur={() => { if (!query) setTimeout(() => setOpen(false), 150) }}
        />
      )}
      {open && (
        <ul className="picker-list" id={listId} role="listbox">
          {value && (
            <li role="option" aria-selected={false} className="picker-clear" onMouseDown={e => { e.preventDefault(); choose('') }}>
              Clear
            </li>
          )}
          {matches.map((c, i) => (
            <li
              key={c.id}
              role="option"
              aria-selected={i === active}
              aria-disabled={isTaken(c.id)}
              className={(i === active ? 'active ' : '') + (isTaken(c.id) ? 'taken' : '')}
              onMouseEnter={() => setActive(i)}
              onMouseDown={e => { e.preventDefault(); if (!isTaken(c.id)) choose(c.id) }}
            >
              <ChampIcon id={c.id} size={24} dim={isTaken(c.id)} />
              <span>{c.name}</span>
              {lockedIn(c.id) !== undefined && <span className="lock-tag">Game {lockedIn(c.id)}</span>}
            </li>
          ))}
          {!matches.length && <li className="picker-empty">{champs.list.length ? 'No champion matches' : 'Champion list could not load'}</li>}
        </ul>
      )}
    </div>
  )
}
