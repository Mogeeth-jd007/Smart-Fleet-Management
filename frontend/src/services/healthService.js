import { apiClient } from './apiClient';

export function fetchSystemHealth() {
  return apiClient.get('/api/health');
}
