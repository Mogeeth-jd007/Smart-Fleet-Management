import { apiClient } from './apiClient';

export function listFuelRecords({ vehicleId, dateFrom, dateTo, page = 0, size = 20 } = {}) {
  const params = new URLSearchParams({
    page: String(page),
    size: String(size),
  });
  if (vehicleId) {
    params.set('vehicleId', String(vehicleId));
  }
  if (dateFrom) {
    params.set('dateFrom', dateFrom);
  }
  if (dateTo) {
    params.set('dateTo', dateTo);
  }
  return apiClient.get(`/api/fuel-records?${params.toString()}`);
}

export function createFuelRecord(payload) {
  return apiClient.post('/api/fuel-records', payload);
}

export function getVehicleFuelSummary(vehicleId, { dateFrom, dateTo } = {}) {
  const params = new URLSearchParams();
  if (dateFrom) {
    params.set('dateFrom', dateFrom);
  }
  if (dateTo) {
    params.set('dateTo', dateTo);
  }
  const qs = params.toString();
  return apiClient.get(`/api/vehicles/${vehicleId}/fuel-summary${qs ? `?${qs}` : ''}`);
}
