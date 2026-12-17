import { SOURCE_LABEL, type GameSource } from '../types'

const ALL: GameSource[] = ['SOLO', 'FLEX', 'SCRIM']

/** Toggle which kinds of games count. At least one stays selected. */
export function SourceFilter({ value, onChange }: { value: GameSource[]; onChange: (v: GameSource[]) => void }) {
  const toggle = (s: GameSource) => {
    const next = value.includes(s) ? value.filter(x => x !== s) : [...value, s]
    if (next.length) onChange(ALL.filter(x => next.includes(x)))
  }
  return (
    <div className="segmented" role="group" aria-label="Games to include">
      {ALL.map(s => (
        <button key={s} type="button" aria-pressed={value.includes(s)} onClick={() => toggle(s)}>
          {SOURCE_LABEL[s]}
        </button>
      ))}
    </div>
  )
}
