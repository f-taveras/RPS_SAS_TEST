import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { createSession, joinSession } from '../api/gameApi.js'

/**
 * MultiplayerLobby — entry point for multiplayer.
 *
 * Two actions:
 *  1. Create — player enters their name, gets a session ID to share.
 *  2. Join   — player enters a shared session ID and their name.
 *
 * On success, both paths navigate to /multiplayer/:sessionId with
 * the player's name stored in location.state so the game screen
 * knows who this player is.
 */
export default function MultiplayerLobby() {
  const navigate = useNavigate()
  const [tab,        setTab]       = useState('create')  // 'create' | 'join'
  const [createName, setCreateName] = useState('')
  const [joinName,   setJoinName]   = useState('')
  const [joinId,     setJoinId]     = useState('')
  const [loading,    setLoading]    = useState(false)
  const [error,      setError]      = useState('')

  async function handleCreate(e) {
    e.preventDefault()
    if (!createName.trim()) return
    setLoading(true); setError('')
    try {
      const session = await createSession(createName.trim())
      navigate(`/multiplayer/${session.sessionId}`, {
        state: { playerName: createName.trim(), isCreator: true }
      })
    } catch {
      setError('Could not create session. Is the backend running?')
    } finally {
      setLoading(false)
    }
  }

  async function handleJoin(e) {
    e.preventDefault()
    if (!joinName.trim() || !joinId.trim()) return
    setLoading(true); setError('')
    try {
      const session = await joinSession(joinId.trim(), joinName.trim())
      navigate(`/multiplayer/${session.sessionId}`, {
        state: { playerName: joinName.trim(), isCreator: false }
      })
    } catch (err) {
      setError('Could not join session. Check the Session ID and try again.')
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="page-center">
      <button className="btn btn-ghost" onClick={() => navigate('/')}>← Back</button>

      <div className="card card-body">
        <div>
          <h2>Multiplayer</h2>
          <p className="subtitle">Create a session or join a friend's</p>
        </div>

        {/* Tab switcher — 'create' and 'join' share equal width */}
        <div className="tab-row">
          <button
            id="tab-create"
            className={`btn ${tab === 'create' ? 'btn-primary' : 'btn-secondary'} tab-btn`}
            onClick={() => { setTab('create'); setError('') }}
          >
            Create
          </button>
          <button
            id="tab-join"
            className={`btn ${tab === 'join' ? 'btn-primary' : 'btn-secondary'} tab-btn`}
            onClick={() => { setTab('join'); setError('') }}
          >
            Join
          </button>
        </div>

        {/* Create form */}
        {tab === 'create' && (
          <form onSubmit={handleCreate} className="card-body">
            <div className="form-group">
              <label htmlFor="create-name">Your Name</label>
              <input
                id="create-name"
                className="form-input"
                type="text"
                placeholder="e.g. Alice"
                value={createName}
                onChange={e => setCreateName(e.target.value)}
                maxLength={24}
                required
                autoFocus
              />
            </div>
            {error && <p className="error-msg">{error}</p>}
            <button
              id="btn-create-session"
              type="submit"
              className="btn btn-primary btn-full"
              disabled={loading || !createName.trim()}
            >
              {loading ? 'Creating…' : 'Create Session →'}
            </button>
          </form>
        )}

        {/* Join form */}
        {tab === 'join' && (
          <form onSubmit={handleJoin} className="card-body">
            <div className="form-group">
              <label htmlFor="join-name">Your Name</label>
              <input
                id="join-name"
                className="form-input"
                type="text"
                placeholder="e.g. Bob"
                value={joinName}
                onChange={e => setJoinName(e.target.value)}
                maxLength={24}
                required
                autoFocus
              />
            </div>
            <div className="form-group">
              <label htmlFor="session-id-input">Session ID</label>
              <input
                id="session-id-input"
                className="form-input"
                type="text"
                placeholder="Paste session ID here"
                value={joinId}
                onChange={e => setJoinId(e.target.value)}
                required
              />
            </div>
            {error && <p className="error-msg">{error}</p>}
            <button
              id="btn-join-session"
              type="submit"
              className="btn btn-primary btn-full"
              disabled={loading || !joinName.trim() || !joinId.trim()}
            >
              {loading ? 'Joining…' : 'Join Session →'}
            </button>
          </form>
        )}
      </div>
    </div>
  )
}
