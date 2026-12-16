import { BrowserRouter, Link, Route, Routes } from 'react-router'
import { ru } from './i18n/ru'
import { VideoResultPage } from './pages/VideoResultPage'
import { VideosPage } from './pages/VideosPage'

/**
 * Application shell: header and routes.
 */
export default function App() {
  return (
    <BrowserRouter>
      <header className="topbar">
        <Link to="/" className="brand">
          {ru.appTitle}
        </Link>
        <nav>
          <Link to="/">{ru.navVideos}</Link>
        </nav>
      </header>
      <main>
        <Routes>
          <Route path="/" element={<VideosPage />} />
          <Route path="/videos/:id" element={<VideoResultPage />} />
        </Routes>
      </main>
    </BrowserRouter>
  )
}
