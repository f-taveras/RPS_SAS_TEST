import { useNavigate } from 'react-router-dom'

/**
 * HomePage — mode selection landing page.
 *
 * Simple two-card layout: navigate directly to each game mode.
 * No local state needed here.
 */
export default function HomePage() {
  const navigate = useNavigate()

  return (
    <div className="page-center">
      <div style={{ textAlign: 'center' }}>
        <p className="tech-label">Spring Boot · H2 · React</p>
        <h1>Rock Paper Scissors</h1>
        <p className="subtitle">Choose your battle mode</p>
      </div>

      <div className="mode-grid">
        <button
          id="btn-single-player"
          className="mode-card"
          onClick={() => navigate('/single')}
        >
          <span className="icon">🤖</span>
          <h3>Single Player</h3>
          <p>Face off against the computer</p>
        </button>

        <button
          id="btn-multiplayer"
          className="mode-card"
          onClick={() => navigate('/multiplayer')}
        >
          <span className="icon">👥</span>
          <h3>Multiplayer</h3>
          <p>Play with a friend via session ID</p>
        </button>
      </div>
    </div>
  )
}
