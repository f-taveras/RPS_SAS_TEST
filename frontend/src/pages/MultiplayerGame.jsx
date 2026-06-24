import { useState, useEffect, useCallback } from 'react'
import { useParams, useLocation, useNavigate } from 'react-router-dom'
import MoveButton   from '../components/MoveButton.jsx'
import ScoreBoard   from '../components/ScoreBoard.jsx'
import ResultBanner from '../components/ResultBanner.jsx'
import { getSessionState, submitMove, markReady } from '../api/gameApi.js'

const MOVES = ['ROCK', 'PAPER', 'SCISSORS']

// Poll intervals
const POLL_INTERVAL_MS      = 2000  // normal polling (waiting for opponent move / P2 join)
const POLL_INTERVAL_FAST_MS = 1000  // faster while waiting for both ready-up flags

/**
 * MultiplayerGame — active multiplayer game screen.
 *
 * State flow:
 *   1. WAITING      → player one shares the session ID; poll until P2 joins.
 *   2. ACTIVE, no result → both players pick a move independently.
 *   3. One move in  → show "waiting for opponent" spinner; keep polling.
 *   4. Both moves in (lastResult non-null) → show result + "I'm Ready" button.
 *   5. One player ready → show "Waiting for [opponent]…"; keep polling fast.
 *   6. Both ready   → server auto-resets; poller sees lastResult=null → back to step 2.
 *
 * Polling: simpler than WebSockets and sufficient for demo/interview scale.
 */
export default function MultiplayerGame() {
  const { sessionId } = useParams()
  const location      = useLocation()
  const navigate      = useNavigate()

  // Player name is passed via router state from the lobby screen
  const playerName = location.state?.playerName ?? 'Unknown'

  const [session,    setSession]    = useState(null)
  const [loading,    setLoading]    = useState(true)
  const [submitting, setSubmitting] = useState(false)
  const [error,      setError]      = useState('')
  const [copied,     setCopied]     = useState(false)
  // Optimistic ready flag — set immediately when player clicks Ready,
  // so the button disables without waiting for the next poll.
  const [readySent,  setReadySent]  = useState(false)

  // ── Fetch session state ─────────────────────────────────────────────────────
  const fetchState = useCallback(async () => {
    try {
      const s = await getSessionState(sessionId)
      setSession(s)
      setError('')
      // If the round reset (lastResult cleared), reset our optimistic ready flag too
      if (s.lastResult == null) {
        setReadySent(false)
      }
    } catch {
      setError('Lost connection to session.')
    }
  }, [sessionId])

  // Initial load
  useEffect(() => {
    fetchState().finally(() => setLoading(false))
  }, [fetchState])

  // ── Derived state ───────────────────────────────────────────────────────────
  const isPlayerOne     = session?.playerOne === playerName
  const myMoveSubmitted = isPlayerOne
    ? session?.playerOneMove != null
    : session?.playerTwoMove != null

  const roundDone = session?.lastResult != null

  // Flip result for player two: the backend stores it from P1's perspective
  const myResult = roundDone
    ? (isPlayerOne
        ? session.lastResult
        : session.lastResult === 'WIN'  ? 'LOSS'
        : session.lastResult === 'LOSS' ? 'WIN'
        : 'TIE')
    : null

  // Ready-up state derived from session (confirmed by server) or optimistic flag
  const myReadyConfirmed = isPlayerOne
    ? session?.playerOneReady
    : session?.playerTwoReady
  const opponentReady = isPlayerOne
    ? session?.playerTwoReady
    : session?.playerOneReady
  const opponentName = isPlayerOne ? session?.playerTwo : session?.playerOne

  // "I'm Ready" button should be disabled once we've sent the request
  const iAmReady = readySent || myReadyConfirmed

  // ── Polling ─────────────────────────────────────────────────────────────────
  // Always poll while WAITING or ACTIVE — covers all states:
  //   • waiting for P2 to join
  //   • waiting for opponent's move
  //   • waiting for both players to ready up
  useEffect(() => {
    if (!session) return
    const shouldPoll =
      session.status === 'WAITING' ||
      session.status === 'ACTIVE'
    if (!shouldPoll) return

    // Poll faster after a round ends so the ready-up transition feels instant
    const interval = setInterval(fetchState, roundDone ? POLL_INTERVAL_FAST_MS : POLL_INTERVAL_MS)
    return () => clearInterval(interval)
  }, [session, roundDone, fetchState])

  // ── Handlers ────────────────────────────────────────────────────────────────
  async function handleMove(move) {
    if (submitting || myMoveSubmitted) return
    setSubmitting(true); setError('')
    try {
      const updated = await submitMove(sessionId, playerName, move)
      setSession(updated)
    } catch {
      setError('Failed to submit move. Try again.')
    } finally {
      setSubmitting(false)
    }
  }

  async function handleReady() {
    if (iAmReady || submitting) return
    setReadySent(true)   // optimistic — disables button immediately
    setSubmitting(true)
    try {
      const updated = await markReady(sessionId, playerName)
      setSession(updated)
    } catch {
      setReadySent(false) // revert optimistic on error
      setError('Could not confirm ready. Try again.')
    } finally {
      setSubmitting(false)
    }
  }

  function copySessionId() {
    navigator.clipboard.writeText(sessionId)
    setCopied(true)
    setTimeout(() => setCopied(false), 2000)
  }

  // ── Render: loading ─────────────────────────────────────────────────────────
  if (loading) {
    return (
      <div className="page-center">
        <div className="waiting"><span className="dot" />Loading session…</div>
      </div>
    )
  }

  if (!session) {
    return (
      <div className="page-center">
        <p className="error-msg">Session not found.</p>
        <button className="btn btn-secondary" onClick={() => navigate('/multiplayer')}>
          Back to Lobby
        </button>
      </div>
    )
  }

  // ── Render: game ────────────────────────────────────────────────────────────
  return (
    <div className="page" style={{ gap: '1rem', paddingTop: '2rem' }}>
      <div className="page-top-bar">
        <button className="btn btn-ghost" onClick={() => navigate('/')}>← Menu</button>

        {/* Copyable session ID — shown in top bar for easy sharing */}
        <button
          id="btn-copy-session"
          className="session-pill"
          onClick={copySessionId}
          title="Click to copy session ID"
        >
          {copied ? '✓ Copied' : `# ${sessionId}`}
        </button>
      </div>

      <div className="card card-body">
        {/* Scores — always visible */}
        <ScoreBoard
          playerOneName={session.playerOne}
          playerTwoName={session.playerTwo || 'Waiting…'}
          playerOneScore={session.playerOneScore}
          playerTwoScore={session.playerTwoScore}
        />

        {/* WAITING: player one is waiting for player two to join */}
        {session.status === 'WAITING' && (
          <div className="session-share">
            <div className="waiting">
              <span className="dot" />
              Waiting for a second player…
            </div>
            <p>Share this Session ID with your opponent:</p>
            <button className="session-pill" onClick={copySessionId}>
              {copied ? '✓ Copied' : sessionId}
            </button>
          </div>
        )}

        {/* ACTIVE: game board */}
        {session.status === 'ACTIVE' && (
          <>
            {/* Round result banner */}
            {roundDone && (
              <ResultBanner
                result={myResult}
                playerOneMove={isPlayerOne ? session.playerOneMove : session.playerTwoMove}
                playerTwoMove={isPlayerOne ? session.playerTwoMove : session.playerOneMove}
                playerOneName={playerName}
                playerTwoName={opponentName}
              />
            )}

            {/* Waiting for opponent's move after you've submitted */}
            {myMoveSubmitted && !roundDone && (
              <div className="waiting-center">
                <span className="dot" />
                Waiting for {opponentName || 'opponent'}…
              </div>
            )}

            {/* Move selection — disabled once you've submitted or round is over */}
            <div className="move-section">
              <p className="move-hint">
                {roundDone
                  ? iAmReady ? `Waiting for ${opponentName || 'opponent'}…` : 'Ready for next round?'
                  : myMoveSubmitted ? 'Move submitted ✓' : 'Your turn — pick a move'}
              </p>
              <div className="move-buttons">
                {MOVES.map(move => (
                  <MoveButton
                    key={move}
                    move={move}
                    disabled={submitting || myMoveSubmitted || roundDone}
                    onClick={() => handleMove(move)}
                  />
                ))}
              </div>
            </div>

            {/* Ready-up section — only shown when a round has ended */}
            {roundDone && (
              <div className="ready-section">
                <button
                  id="btn-ready"
                  className={`btn btn-full ${iAmReady ? 'btn-secondary' : 'btn-primary'}`}
                  onClick={handleReady}
                  disabled={iAmReady || submitting}
                >
                  {iAmReady
                    ? <><span className="dot" /> Waiting for {opponentName || 'opponent'}…</>
                    : '✓ I\'m Ready'}
                </button>

                {/* Show opponent's ready status as a subtle hint */}
                {opponentReady && !iAmReady && (
                  <p className="ready-hint">
                    {opponentName} is ready — click when you are!
                  </p>
                )}
              </div>
            )}
          </>
        )}

        {error && <p className="error-msg">{error}</p>}
      </div>
    </div>
  )
}
