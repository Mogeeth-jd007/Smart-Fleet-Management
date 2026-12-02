import { apiClient } from './apiClient';

export function listDrivers({ search, active, eligibleOnly, page = 0, size = 20 } = {}) {
  const params = new URLSearchParams({
    page: String(page),
    size: String(size),
  });
  if (search && search.trim()) {
    params.set('search', search.trim());
  }
  if (active !== undefined && active !== null && active !== '') {
    params.set('active', String(active));
  }
  if (eligibleOnly !== undefined && eligibleOnly !== null && eligibleOnly !== '') {
    params.set('eligibleOnly', String(eligibleOnly));
  }
  return apiClient.get(`/api/drivers?${params.toString()}`);
}

export function getDriver(id) {
  return apiClient.get(`/api/drivers/${id}`);
}

export function createDriver(payload) {
  return apiClient.post('/api/drivers', payload);
}

export function updateDriver(id, payload) {
  return apiClient.put(`/api/drivers/${id}`, payload);
}

export function deactivateDriver(id) {
  return apiClient.patch(`/api/drivers/${id}/deactivate`);
}
