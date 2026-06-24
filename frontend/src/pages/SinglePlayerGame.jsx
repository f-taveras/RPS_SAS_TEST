import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import MoveButton    from '../components/MoveButton.jsx'
import ScoreBoard    from '../components/ScoreBoard.jsx'
import ResultBanner  from '../components/ResultBanner.jsx'
import { createSession, submitSinglePlayerMove } from '../api/gameApi.js'

const MOVES = ['ROCK', 'PAPER', 'SCISSORS']

/**
 * SinglePlayerGame — full single-player game flow.
 *
 * State machine:
 *   'setup'   → player enters their name
 *   'playing' → game board shown; player picks moves round by round
 *
 * The computer move is always generated server-side. The client
 * never sends a computer move — only the player's choice.
 */
export default function SinglePlayerGame() {
  const navigate = useNavigate()
  const [phase,   setPhase]   = useState('setup')   // 'setup' | 'playing'
  const [name,    setName]    = useState('')
  const [session, setSession] = useState(null)
  const [loading, setLoading] = useState(false)
  const [error,   setError]   = useState('')
  const [waiting, setWaiting] = useState(false)      // move request in-flight

  // ── Setup phase ─────────────────────────────────────────────────────────────
  async function handleStart(e) {
    e.preventDefault()
    if (!name.trim()) return
    setLoading(true); setError('')
    try {
      const sess = await createSession(name.trim())
      setSession(sess)
      setPhase('playing')
    } catch {
      setError('Could not start game. Is the backend running?')
    } finally {
      setLoading(false)
    }
  }

  // ── Game phase ──────────────────────────────────────────────────────────────
  async function handleMove(move) {
    if (waiting || !session) return
    setWaiting(true); setError('')
    try {
      const updated = await submitSinglePlayerMove(session.sessionId, move)
      setSession(updated)
    } catch {
      setError('Move failed. Please try again.')
    } finally {
      setWaiting(false)
    }
  }

  async function handleNextRound() {
    if (!session) return
    // Single-player: no API call needed — submitSinglePlayerMove resets moves
    // server-side automatically. Just clear the local result so the UI shows
    // the move buttons again.
    setSession(prev => ({ ...prev, lastResult: null, playerOneMove: null, playerTwoMove: null }))
  }

  // lastResult is set when a round is complete; null between rounds
  const roundDone = session?.lastResult != null

  // ── Render: setup ───────────────────────────────────────────────────────────
  if (phase === 'setup') {
    return (
      <div className="page-center">
        <button className="btn btn-ghost" onClick={() => navigate('/')}>← Back</button>
        <div className="card">
          <h2>Single Player</h2>
          <p className="subtitle" style={{ marginBottom: '1.25rem' }}>Enter your name to begin</p>
          <form onSubmit={handleStart} className="card-body">
            <div className="form-group">
              <label htmlFor="player-name">Your Name</label>
              <input
                id="player-name"
                className="form-input"
                type="text"
                placeholder="e.g. Alice"
                value={name}
                onChange={e => setName(e.target.value)}
                maxLength={24}
                required
                autoFocus
              />
            </div>
            {error && <p className="error-msg">{error}</p>}
            <button
              id="btn-start-game"
              type="submit"
              className="btn btn-primary btn-full"
              disabled={loading || !name.trim()}
            >
              {loading ? 'Starting…' : 'Start Game'}
            </button>
          </form>
        </div>
      </div>
    )
  }

  // ── Render: game board ──────────────────────────────────────────────────────
  return (
    <div className="page" style={{ gap: '1rem', paddingTop: '2rem' }}>
      <div className="page-top-bar">
        <button className="btn btn-ghost" onClick={() => navigate('/')}>← Menu</button>
      </div>

      <div className="card card-body">
        <ScoreBoard
          playerOneName={session.playerOne}
          playerTwoName="Computer"
          playerOneScore={session.playerOneScore}
          playerTwoScore={session.playerTwoScore}
        />

        {/* Result banner shown after each round */}
        {roundDone && (
          <ResultBanner
            result={session.lastResult}
            playerOneMove={session.playerOneMove}
            playerTwoMove={session.playerTwoMove}
            playerOneName={session.playerOne}
            playerTwoName="Computer"
          />
        )}

        <div className="move-section">
          <p className="move-hint">
            {roundDone ? 'Play again?' : 'Pick your move'}
          </p>
          <div className="move-buttons">
            {MOVES.map(move => (
              <MoveButton
                key={move}
                move={move}
                disabled={waiting || roundDone}
                onClick={() => handleMove(move)}
              />
            ))}
          </div>
        </div>

        {roundDone && (
          <button
            id="btn-next-round"
            className="btn btn-primary btn-full"
            onClick={handleNextRound}
            disabled={waiting}
          >
            Next Round →
          </button>
        )}

        {error && <p className="error-msg">{error}</p>}
      </div>
    </div>
  )
}
