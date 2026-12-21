import React, { useEffect, useState } from 'react'
import { createRoot } from 'react-dom/client'
import './style.css'

function App() {
  const [score, setScore] = useState(null)
  const [offline, setOffline] = useState(false)

  useEffect(() => {
    let active = true
    let timer
    async function refresh() {
      try {
        const response = await fetch('/api/matches/demo')
        if (!response.ok) throw new Error('Match unavailable')
        const data = await response.json()
        if (active) {
          setScore(data)
          setOffline(false)
        }
      } catch {
        if (active) setOffline(true)
      }
      if (active) timer = setTimeout(refresh, 750)
    }
    refresh()
    return () => { active = false; clearTimeout(timer) }
  }, [])

  return <main>
    <header>Krikbuzz <em>Live</em></header>
    <section>
      <small>{offline ? 'Reconnecting…' : score ? '● LIVE DEMO' : 'Connecting…'}</small>
      <h1>{score ? score.battingTeam + ' vs ' + score.bowlingTeam : 'Krikbuzz Demo'}</h1>
      {score && <>
        <p>Innings {score.innings} · {score.battingTeam} batting</p>
        <strong>{score.runs}/{score.wickets}</strong>
        <span>{score.overs} overs</span>
        <p>Run rate {score.runRate.toFixed(2)}
          {score.target != null && ' · Target ' + score.target}
        </p>
        <footer>Last ball <b>{score.lastBall}</b></footer>
      </>}
    </section>
  </main>
}

createRoot(document.getElementById('root')).render(<App />)
