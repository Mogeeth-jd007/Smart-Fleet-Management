import { apiClient } from './apiClient';

export function createMaintenanceRecord(payload) {
  return apiClient.post('/api/maintenance-records', payload);
}

export function listMaintenanceRecords({ vehicleId, page = 0, size = 20 } = {}) {
  const params = new URLSearchParams({
    page: String(page),
    size: String(size),
  });
  if (vehicleId) {
    params.set('vehicleId', String(vehicleId));
  }
  return apiClient.get(`/api/maintenance-records?${params.toString()}`);
}

export function getMaintenanceOverview({ vehicleId, dueStatus } = {}) {
  const params = new URLSearchParams();
  if (vehicleId) {
    params.set('vehicleId', String(vehicleId));
  }
  if (dueStatus) {
    params.set('dueStatus', dueStatus);
  }
  const qs = params.toString();
  return apiClient.get(`/api/maintenance/overview${qs ? `?${qs}` : ''}`);
}
