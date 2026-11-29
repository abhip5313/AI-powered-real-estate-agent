import { useEffect, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { searchProperties } from '../api/propertyApi'
import { getErrorMessage } from '../utils/errors'
import {
  filtersToParams,
  filtersToRequest,
  paramsToFilters,
} from '../utils/searchParams'
import SearchBar from '../components/SearchBar'
import FilterSidebar from '../components/FilterSidebar'
import PropertyList from '../components/PropertyList'
import Pagination from '../components/Pagination'
import Loader from '../components/Loader'
import ErrorMessage from '../components/ErrorMessage'

export default function SearchPage() {
  const [searchParams, setSearchParams] = useSearchParams()
  const [attempt, setAttempt] = useState(0)
  const [showFilters, setShowFilters] = useState(false)
  const [outcome, setOutcome] = useState({ key: null, data: null, error: null })

  const queryString = searchParams.toString()
  const filters = paramsToFilters(searchParams)

  // Each search has a unique key; we are "loading" until the stored result has that key
  const requestKey = `${queryString}#${attempt}`
  const loading = outcome.key !== requestKey

  useEffect(() => {
    let cancelled = false
    const currentFilters = paramsToFilters(new URLSearchParams(queryString))

    searchProperties(filtersToRequest(currentFilters))
      .then((data) => {
        if (!cancelled) setOutcome({ key: requestKey, data, error: null })
      })
      .catch((err) => {
        if (!cancelled) setOutcome({ key: requestKey, data: null, error: getErrorMessage(err) })
      })

    return () => {
      cancelled = true
    }
  }, [queryString, requestKey])

  const applyFilters = (next) => {
    setSearchParams(filtersToParams(next))
  }

  const handleLocationSearch = ({ location }) => {
    applyFilters({ ...filters, location, page: 0 })
  }

  const handleSidebarApply = (sidebarValues) => {
    applyFilters({ ...filters, ...sidebarValues, page: 0 })
    setShowFilters(false)
  }

  const handleClear = () => {
    setSearchParams(new URLSearchParams())
    setShowFilters(false)
  }

  const handlePageChange = (page) => {
    applyFilters({ ...filters, page })
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }

  // The sidebar resets its draft whenever the applied filters change (but not on page change)
  const sidebarKey = filtersToParams({ ...filters, page: 0 }).toString()

  const { data, error } = outcome
  const hasResults = !loading && !error && data

  return (
    <div>
      <h1 className="text-2xl font-bold">Search Properties</h1>

      <div className="mt-4 rounded-2xl bg-white p-4 shadow-sm ring-1 ring-slate-200">
        <SearchBar
          key={filters.location}
          initialValues={{ location: filters.location }}
          showFilters={false}
          onSearch={handleLocationSearch}
        />
      </div>

      <button
        type="button"
        onClick={() => setShowFilters(!showFilters)}
        className="mt-4 rounded-lg border border-slate-300 bg-white px-4 py-2 text-sm font-medium text-slate-700 lg:hidden"
      >
        {showFilters ? 'Hide filters' : 'Show filters'}
      </button>

      <div className="mt-6 grid gap-6 lg:grid-cols-[280px_1fr]">
        <aside className={showFilters ? 'block' : 'hidden lg:block'}>
          <FilterSidebar
            key={sidebarKey}
            initialFilters={filters}
            onApply={handleSidebarApply}
            onClear={handleClear}
          />
        </aside>

        <section>
          {loading && <Loader message="Searching properties..." />}

          {!loading && error && (
            <ErrorMessage message={error} onRetry={() => setAttempt((count) => count + 1)} />
          )}

          {hasResults && (
            <>
              <div className="mb-4 flex flex-wrap items-center justify-between gap-2">
                <p className="text-slate-700">
                  <span className="font-semibold">{data.totalElements}</span>{' '}
                  {data.totalElements === 1 ? 'property' : 'properties'} found
                </p>
                <p className="text-sm text-slate-500">Sorted by price: low to high</p>
              </div>

              <PropertyList
                properties={data.content}
                emptyMessage="No properties match these filters. Try widening your budget or removing a filter."
              />

              <Pagination
                page={data.page}
                totalPages={data.totalPages}
                onPageChange={handlePageChange}
              />
            </>
          )}
        </section>
      </div>
    </div>
  )
}