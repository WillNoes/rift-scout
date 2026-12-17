import { useChampions } from '../champions'

export function ChampIcon({ id, size = 32, dim = false }: { id: string; size?: number; dim?: boolean }) {
  const champs = useChampions()
  const src = champs.icon(id)
  const name = champs.name(id)
  const style = { width: size, height: size }
  return src ? (
    <img className={'champ-icon' + (dim ? ' dim' : '')} src={src} alt={name} title={name} style={style} loading="lazy" />
  ) : (
    <span className={'champ-icon fallback' + (dim ? ' dim' : '')} title={name} style={style}>{name.slice(0, 2)}</span>
  )
}

export function ChampName({ id }: { id: string }) {
  const champs = useChampions()
  return (
    <span className="champ-name">
      <ChampIcon id={id} size={28} />
      <span>{champs.name(id)}</span>
    </span>
  )
}
