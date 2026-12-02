/**
 * Formats an ISO-8601 UTC timestamp string into the user's local timezone for display.
 */
export function formatUtcToLocal(isoString) {
  if (!isoString) {
    return '—';
  }
  const date = new Date(isoString);
  if (Number.isNaN(date.getTime())) {
    return '—';
  }
  return date.toLocaleString();
}
