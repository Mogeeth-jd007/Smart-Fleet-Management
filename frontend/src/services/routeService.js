import { apiClient } from './apiClient';

export function optimizeRoute(payload) {
  return apiClient.post('/api/routes/optimize', payload);
}

export function saveRoutePlan(payload) {
  return apiClient.post('/api/routes', payload);
}

export function getRoutePlan(id) {
  return apiClient.get(`/api/routes/${id}`);
}

export function getRoutePlanByDelivery(deliveryId) {
  return apiClient.get(`/api/deliveries/${deliveryId}/route`);
}
