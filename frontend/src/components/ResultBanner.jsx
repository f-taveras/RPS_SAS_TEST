const EMOJI = { ROCK: '🪨', PAPER: '📄', SCISSORS: '✂️' }

const LABELS = {
  WIN:  { emoji: '🏆', text: 'You Win!' },
  LOSS: { emoji: '💀', text: 'You Lose' },
  TIE:  { emoji: '🤝', text: "It's a Tie" },
}

/**
 * ResultBanner — animated banner shown at the end of a round.
 *
 * Props:
 *   result        — 'WIN' | 'LOSS' | 'TIE' (from calling player's perspective)
 *   playerOneMove — move string of the local player
 *   playerTwoMove — move string of the opponent
 *   playerOneName — name of local player
 *   playerTwoName — name of opponent
 */
export default function ResultBanner({
  result, playerOneMove, playerTwoMove, playerOneName, playerTwoName
}) {
  if (!result) return null

  const { emoji, text } = LABELS[result] ?? { emoji: '❓', text: result }

  return (
    <div className={`result-banner ${result}`} role="alert">
      <div className="result-label">{emoji} {text}</div>
      {playerOneMove && playerTwoMove && (
        <div className="result-moves">
          {playerOneName}: {EMOJI[playerOneMove]} {playerOneMove}
          &nbsp;·&nbsp;
          {playerTwoName}: {EMOJI[playerTwoMove]} {playerTwoMove}
        </div>
      )}
    </div>
  )
}
