const EMOJI = { ROCK: '🪨', PAPER: '📄', SCISSORS: '✂️' }

/**
 * MoveButton — clickable button for ROCK / PAPER / SCISSORS.
 *
 * Props:
 *   move     — 'ROCK' | 'PAPER' | 'SCISSORS'
 *   onClick  — called when clicked
 *   disabled — grays out and prevents interaction
 *   selected — highlights with accent border (optional)
 */
export default function MoveButton({ move, onClick, disabled = false, selected = false }) {
  return (
    <button
      id={`btn-move-${move.toLowerCase()}`}
      className={`move-btn ${selected ? 'selected' : ''}`}
      onClick={onClick}
      disabled={disabled}
      title={move}
      aria-label={`Choose ${move}`}
    >
      <span className="move-emoji">{EMOJI[move]}</span>
      <span>{move}</span>
    </button>
  )
}
