export function getErrorMessage(error) {
  // The server answered with an error status (400, 404, 500...)
  if (error.response) {
    const data = error.response.data

    if (data?.validationErrors?.length) {
      return data.validationErrors.join(', ')
    }
    if (data?.message) {
      return data.message
    }
    if (error.response.status >= 500) {
      return 'The server is unavailable or had a problem. Please try again.'
    }
    return `Request failed (status ${error.response.status}).`
  }

  // The request was sent but nothing came back
  if (error.request) {
    return 'Cannot reach the server. Please check your connection and try again.'
  }

  return error.message || 'Something went wrong.'
}