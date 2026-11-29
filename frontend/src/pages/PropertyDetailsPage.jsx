import { useEffect, useState } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom'
import { fetchPropertyById } from '../api/propertyApi'
import { getErrorMessage } from '../utils/errors'
import PropertyDetails from '../components/PropertyDetails'
import Loader from '../components/Loader'
import ErrorMessage from '../components/ErrorMessage'

export default function PropertyDetailsPage() {
  const { id } = useParams()
  const navigate = useNavigate()
  const location = useLocation()

  const [attempt, setAttempt] = useState(0)
  const [outcome, setOutcome] = useState({
    key: null,
    property: null,
    error: null,
    notFound: false,
  })

  const requestKey = `${id}#${attempt}`
  const loading = outcome.key !== requestKey

  // Start every property at the top of the page
  useEffect(() => {
    window.scrollTo(0, 0)
  }, [id])

  useEffect(() => {
    let cancelled = false

    fetchPropertyById(id)
      .then((property) => {
        if (!cancelled) {
          setOutcome({ key: requestKey, property, error: null, notFound: false })
        }
      })
      .catch((err) => {
        if (cancelled) return
        // 404 = no such id, 400 = id is not a number: both mean "not found" to a visitor
        const status = err.response?.status
        setOutcome({
          key: requestKey,
          property: null,
          error: getErrorMessage(err),
          notFound: status === 404 || status === 400,
        })
      })

    return () => {
      cancelled = true
    }
  }, [id, requestKey])

  // "location.key" is "default" when the visitor opened this URL directly
  const canGoBack = location.key !== 'default'

  const backButton = canGoBack ? (
    <button
      type="button"
      onClick={() => navigate(-1)}
      className="text-sm font-medium text-indigo-600 hover:underline"
    >
      ← Back to results
    </button>
  ) : (
    <Link to="/search" className="text-sm font-medium text-indigo-600 hover:underline">
      ← Browse all properties
    </Link>
  )

  const { property, error, notFound } = outcome

  return (
    <div>
      <div className="mb-5">{backButton}</div>

      {loading && <Loader message="Loading property..." />}

      {!loading && notFound && (
        <div className="rounded-2xl bg-white p-10 text-center shadow-sm ring-1 ring-slate-200">
          <p className="text-5xl">🏚️</p>
          <h1 className="mt-4 text-2xl font-bold">Property not found</h1>
          <p className="mt-2 text-slate-500">
            This listing may have been removed, or the link is incorrect.
          </p>
          <Link
            to="/search"
            className="mt-6 inline-block rounded-lg bg-indigo-600 px-6 py-3 font-semibold text-white hover:bg-indigo-700"
          >
            Browse properties
          </Link>
        </div>
      )}

      {!loading && error && !notFound && (
        <ErrorMessage message={error} onRetry={() => setAttempt((count) => count + 1)} />
      )}

      {!loading && property && <PropertyDetails property={property} />}
    </div>
  )
}