import { useChampions } from '../champions'
import { ChampIcon } from './ChampIcon'

/** Champions fearless has taken out, grouped by the game they were picked in. */
export function LockedStrip({ locks, title = 'Locked by fearless' }: { locks: Map<string, number>; title?: string }) {
  const champs = useChampions()
  const byGame = new Map<number, string[]>()
  locks.forEach((game, champ) => byGame.set(game, [...(byGame.get(game) ?? []), champ]))
  return (
    <section className="locked-strip" aria-label={title}>
      <h2>{title}</h2>
      {[...byGame.entries()].map(([game, list]) => (
        <div key={game} className="locked-game">
          <span className="locked-label">Game {game}</span>
          <span className="locked-icons">
            {list.map(c => <ChampIcon key={c} id={champs.find(c)?.id ?? c} size={30} />)}
          </span>
        </div>
      ))}
    </section>
  )
}
