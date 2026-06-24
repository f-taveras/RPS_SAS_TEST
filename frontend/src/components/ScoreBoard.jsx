/**
 * ScoreBoard — displays player names and cumulative scores.
 *
 * Props:
 *   playerOneName  — display name for player 1
 *   playerTwoName  — display name for player 2
 *   playerOneScore — current score for player 1
 *   playerTwoScore — current score for player 2
 */
export default function ScoreBoard({
  playerOneName, playerTwoName,
  playerOneScore, playerTwoScore
}) {
  return (
    <div className="scoreboard">
      <div className="score-player">
        <div className="name" title={playerOneName}>{playerOneName}</div>
        <div className="score">{playerOneScore}</div>
      </div>
      <div className="score-divider">vs</div>
      <div className="score-player">
        <div className="name" title={playerTwoName}>{playerTwoName}</div>
        <div className="score">{playerTwoScore}</div>
      </div>
    </div>
  )
}
