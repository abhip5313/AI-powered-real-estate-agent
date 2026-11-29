// Removes useless trailing zeros: 65.00 -> "65", 39.070 -> "39.07"
function trimDecimals(value) {
  return Number(value.toFixed(2)).toString()
}

// 6500000 -> "₹65 L", 12500000 -> "₹1.25 Cr", 85000 -> "₹85,000"
export function formatPrice(value) {
  const amount = Number(value)
  if (!Number.isFinite(amount)) return '—'

  if (amount >= 10000000) return `₹${trimDecimals(amount / 10000000)} Cr`
  if (amount >= 100000) return `₹${trimDecimals(amount / 100000)} L`
  return `₹${amount.toLocaleString('en-IN')}`
}

// 1056.4 -> "1,056 sq ft"
export function formatArea(value) {
  const area = Number(value)
  if (!Number.isFinite(area)) return '—'
  return `${Math.round(area).toLocaleString('en-IN')} sq ft`
}

// 2 -> "2 BHK"
export function formatBhk(value) {
  return `${value} BHK`
}

// price 3907000, area 1056 -> "₹3,700 / sq ft"
export function formatPricePerSqft(price, area) {
  const total = Number(price)
  const size = Number(area)
  if (!Number.isFinite(total) || !Number.isFinite(size) || size <= 0) return '—'
  return `₹${Math.round(total / size).toLocaleString('en-IN')} / sq ft`
}