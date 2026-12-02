import { apiClient } from './apiClient';

export function fetchDashboardSummary({ dateFrom, dateTo } = {}) {
  const params = new URLSearchParams();
  if (dateFrom) {
    params.set('dateFrom', dateFrom);
  }
  if (dateTo) {
    params.set('dateTo', dateTo);
  }
  const qs = params.toString();
  return apiClient.get(`/api/dashboard/summary${qs ? `?${qs}` : ''}`);
}
