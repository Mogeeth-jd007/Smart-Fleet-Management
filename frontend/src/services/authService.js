import { apiClient } from './apiClient';

export function loginRequest(credentials) {
  return apiClient.post('/api/auth/login', credentials, {
    skipUnauthorizedHandler: true,
  });
}

export function fetchCurrentUser() {
  return apiClient.get('/api/auth/me', {
    skipUnauthorizedHandler: true,
  });
}

export function logoutRequest() {
  return apiClient.post('/api/auth/logout', undefined, {
    skipUnauthorizedHandler: true,
  });
}

export function listUsers({ page = 0, size = 20 } = {}) {
  const params = new URLSearchParams({
    page: String(page),
    size: String(size),
  });
  return apiClient.get(`/api/users?${params.toString()}`);
}

export function createUser(payload) {
  return apiClient.post('/api/users', payload);
}

export function deactivateUser(userId) {
  return apiClient.patch(`/api/users/${userId}/deactivate`);
}
