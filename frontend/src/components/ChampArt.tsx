import { useState } from 'react'
import { useChampions } from '../champions'

/** Decorative champion art (splash or loading screen). Hides itself if the image can't load. */
export function ChampArt({ id, kind, className }: { id: string; kind: 'splash' | 'loading'; className?: string }) {
  const champs = useChampions()
  const [failed, setFailed] = useState(false)
  if (!id || failed) return null
  const src = kind === 'splash' ? champs.splash(id) : champs.loading(id)
  return <img className={className} src={src} alt="" aria-hidden="true" loading="lazy" onError={() => setFailed(true)} />
}
