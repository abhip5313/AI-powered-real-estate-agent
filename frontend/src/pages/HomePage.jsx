import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { fetchProperties } from '../api/propertyApi'
import { getErrorMessage } from '../utils/errors'
import SearchBar from '../components/SearchBar'
import PropertyList from '../components/PropertyList'
import Loader from '../components/Loader'
import ErrorMessage from '../components/ErrorMessage'

// Localities that exist in the imported dataset
const POPULAR_LOCALITIES = [
  'Baner',
  'Aundh',
  'Kharadi',
  'Hadapsar',
  'Kothrud',
  'Viman Nagar',
  'Wagholi',
]

export default function HomePage() {
  const navigate = useNavigate()
  const [featured, setFeatured] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [attempt, setAttempt] = useState(0)

  useEffect(() => {
    let cancelled = false

    fetchProperties(0, 6)
      .then((data) => {
        if (!cancelled) setFeatured(data.content)
      })
      .catch((err) => {
        if (!cancelled) setError(getErrorMessage(err))
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })

    return () => {
      cancelled = true
    }
  }, [attempt])

  const retry = () => {
    setLoading(true)
    setError(null)
    setAttempt((count) => count + 1)
  }

  // Moves to the search page and puts the filters in the URL
  const goToSearch = (filters) => {
    const params = new URLSearchParams()
    Object.entries(filters).forEach(([key, value]) => {
      if (value !== '' && value !== null && value !== undefined) {
        params.set(key, value)
      }
    })
    const query = params.toString()
    navigate(query ? `/search?${query}` : '/search')
  }

  return (
    <div className="space-y-12">
      {/* Hero */}
      <section className="rounded-3xl bg-gradient-to-br from-indigo-600 to-violet-600 px-6 py-14 text-white shadow-lg">
        <div className="mx-auto max-w-4xl text-center">
          <h1 className="text-3xl font-bold sm:text-5xl">Find your home in Pune</h1>
          <p className="mx-auto mt-4 max-w-xl text-indigo-100">
            Search with filters, or just ask our AI assistant in plain English.
          </p>

          <div className="mt-8 rounded-2xl bg-white p-4 text-left shadow-xl">
            <SearchBar onSearch={goToSearch} />
          </div>

          <div className="mt-6 flex flex-wrap items-center justify-center gap-2 text-sm">
            <span className="text-indigo-100">Popular:</span>
            {POPULAR_LOCALITIES.map((name) => (
              <Link
                key={name}
                to={`/search?location=${encodeURIComponent(name)}`}
                className="rounded-full bg-white/15 px-3 py-1 hover:bg-white/25"
              >
                {name}
              </Link>
            ))}
          </div>

          <Link
            to="/chat"
            className="mt-8 inline-block rounded-lg border border-white/60 px-6 py-3 font-semibold hover:bg-white/10"
          >
            💬 Ask the AI assistant
          </Link>
        </div>
      </section>

      {/* Featured properties */}
      <section>
        <div className="mb-5 flex items-end justify-between">
          <h2 className="text-2xl font-bold">Featured properties</h2>
          <Link to="/search" className="text-sm font-medium text-indigo-600 hover:underline">
            View all →
          </Link>
        </div>

        {loading && <Loader message="Loading properties..." />}
        {error && <ErrorMessage message={error} onRetry={retry} />}
        {!loading && !error && <PropertyList properties={featured} />}
      </section>
    </div>
  )
}