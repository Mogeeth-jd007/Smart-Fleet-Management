import { apiClient } from './apiClient';

export function listDeliveries({
  search,
  status,
  dateFrom,
  dateTo,
  vehicleId,
  driverId,
  page = 0,
  size = 20,
} = {}) {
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
  if (dateFrom) {
    params.set('dateFrom', dateFrom);
  }
  if (dateTo) {
    params.set('dateTo', dateTo);
  }
  if (vehicleId) {
    params.set('vehicleId', String(vehicleId));
  }
  if (driverId) {
    params.set('driverId', String(driverId));
  }
  return apiClient.get(`/api/deliveries?${params.toString()}`);
}

export function getDelivery(id) {
  return apiClient.get(`/api/deliveries/${id}`);
}

export function createDelivery(payload) {
  return apiClient.post('/api/deliveries', payload);
}

export function assignDelivery(id, { vehicleId, driverId }) {
  return apiClient.post(`/api/deliveries/${id}/assign`, {
    vehicleId: Number(vehicleId),
    driverId: Number(driverId),
  });
}

export function updateDeliveryStatus(id, status) {
  return apiClient.patch(`/api/deliveries/${id}/status`, { status });
}
