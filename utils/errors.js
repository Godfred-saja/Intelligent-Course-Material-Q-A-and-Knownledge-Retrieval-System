export function getErrorMessage(error, fallback = 'Something went wrong. Please try again.') {
  const data = error?.response?.data
  if (data && typeof data === 'object') {
    if (data.fieldErrors && Object.keys(data.fieldErrors).length > 0) {
      const first = Object.values(data.fieldErrors)[0]
      if (first) return first
    }
    if (data.message) return data.message
  }
  if (typeof data === 'string' && data.trim()) return data
  if (error?.code === 'ECONNABORTED') return 'The request timed out. Please try again.'
  if (error?.message === 'Network Error') return 'Cannot reach the server. Check that the backend is running.'
  return error?.message || fallback
}
