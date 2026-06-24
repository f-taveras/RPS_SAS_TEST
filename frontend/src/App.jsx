import { BrowserRouter, Routes, Route } from 'react-router-dom'
import HomePage          from './pages/HomePage.jsx'
import SinglePlayerGame  from './pages/SinglePlayerGame.jsx'
import MultiplayerLobby  from './pages/MultiplayerLobby.jsx'
import MultiplayerGame   from './pages/MultiplayerGame.jsx'

/**
 * App.jsx — top-level router.
 *
 * Routes:
 *   /                 → mode selection home page
 *   /single           → single-player game (vs computer)
 *   /multiplayer      → lobby (create or join a session)
 *   /multiplayer/:id  → active multiplayer game
 */
export default function App() {
  return (
    <BrowserRouter future={{ v7_startTransition: true, v7_relativeSplatPath: true }}>
      <Routes>
        <Route path="/"                   element={<HomePage />} />
        <Route path="/single"             element={<SinglePlayerGame />} />
        <Route path="/multiplayer"        element={<MultiplayerLobby />} />
        <Route path="/multiplayer/:sessionId" element={<MultiplayerGame />} />
      </Routes>
    </BrowserRouter>
  )
}
