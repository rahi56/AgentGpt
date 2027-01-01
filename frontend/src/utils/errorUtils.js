export function extractErrorMessage(error, fallback = 'Something went wrong. Please try again.') {
  if (!error) return fallback;
  if (!error.response) {
    if (error.code === 'ECONNABORTED') {
      return 'Request timed out. Please try again.';
    }
    return 'Unable to reach the backend server. Please verify it is running.';
  }
  const { status, data } = error.response;
  if (data?.data && typeof data.data === 'object' && !Array.isArray(data.data)) {
    const fieldMessages = Object.values(data.data).filter(Boolean);
    if (fieldMessages.length > 0) {
      return fieldMessages.join(' ');
    }
  }
  if (data?.message) return data.message;
  if (status === 401) return 'Your session has expired. Please sign in again.';
  if (status === 403) return 'You do not have permission to perform this action.';
  if (status === 404) return 'The requested resource was not found.';
  if (status >= 500) return 'Server error occurred. Please try again later.';
  return fallback;
}
