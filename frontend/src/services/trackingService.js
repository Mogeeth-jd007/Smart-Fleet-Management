import { apiClient } from './apiClient';

export function fetchLatestLocations() {
  return apiClient.get('/api/tracking/latest');
}

export function fetchVehicleLocationHistory(vehicleId, { page = 0, size = 10 } = {}) {
  const params = new URLSearchParams({
    page: String(page),
    size: String(size),
  });
  return apiClient.get(`/api/tracking/vehicles/${vehicleId}/history?${params.toString()}`);
}

export function ingestSimulatedLocation(payload) {
  return apiClient.post('/api/tracking/locations', {
    ...payload,
    source: 'SIMULATED',
  });
}
