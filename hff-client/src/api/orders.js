import api from './client';

export const placeOrder = (body) => api.post('/orders', body).then((r) => r.data);
export const payOrder = (id, simulateFailure = false) =>
  api.post(`/orders/${id}/pay`, { simulateFailure }).then((r) => r.data);
export const cancelOrder = (id) => api.post(`/orders/${id}/cancel`).then((r) => r.data);
export const getOrder = (id) => api.get(`/orders/${id}`).then((r) => r.data);
export const getMyOrders = (page = 0, size = 10) =>
  api.get('/orders/me', { params: { page, size } }).then((r) => r.data);

export const getRestaurantOrders = (scope = 'active', page = 0, size = 20) =>
  api.get('/orders/restaurant', { params: { scope, page, size } }).then((r) => r.data);
export const updateOrderStatus = (id, status) => api.patch(`/orders/${id}/status`, { status }).then((r) => r.data);

export const getAdminStats = (days = 14) => api.get('/orders/admin/stats', { params: { days } }).then((r) => r.data);
