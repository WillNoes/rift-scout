import { useCallback, useEffect, useRef, useState } from 'react'

/** Load data on mount / when deps change; returns { data, error, loading, reload }. */
export function useLoad<T>(load: () => Promise<T>, deps: unknown[]) {
  const [data, setData] = useState<T | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [loading, setLoading] = useState(true)
  const seq = useRef(0)

  const run = useCallback(() => {
    const mine = ++seq.current
    setLoading(true)
    load()
      .then(d => { if (mine === seq.current) { setData(d); setError(null) } })
      .catch(e => { if (mine === seq.current) setError(e instanceof Error ? e.message : String(e)) })
      .finally(() => { if (mine === seq.current) setLoading(false) })
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, deps)

  useEffect(() => { run() }, [run])
  return { data, error, loading, reload: run, setData }
}
