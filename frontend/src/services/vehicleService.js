import { apiClient } from './apiClient';

export function listVehicles({ search, status, vehicleType, active, page = 0, size = 20 } = {}) {
  const params = new URLSearchParams({
    page: String(page),
    size: String(size),
  });
  if (search && search.trim()) {
    params.set('search', search.trim());
  }
  if (status) {
    params.set('status', status);
  }
  if (vehicleType && vehicleType.trim()) {
    params.set('vehicleType', vehicleType.trim());
  }
  if (active !== undefined && active !== null && active !== '') {
    params.set('active', String(active));
  }
  return apiClient.get(`/api/vehicles?${params.toString()}`);
}

export function getVehicle(id) {
  return apiClient.get(`/api/vehicles/${id}`);
}

export function createVehicle(payload) {
  return apiClient.post('/api/vehicles', payload);
}

export function updateVehicle(id, payload) {
  return apiClient.put(`/api/vehicles/${id}`, payload);
}

export function deactivateVehicle(id) {
  return apiClient.patch(`/api/vehicles/${id}/deactivate`);
}
