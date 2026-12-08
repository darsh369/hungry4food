import api, { multipart } from './client';

// Public
export const getMenu = (restaurantId) => api.get(`/merchant/restaurants/${restaurantId}/menu`).then((r) => r.data);

// Merchant only
export const getMyRestaurant = () => api.get('/merchant/restaurants/me').then((r) => r.data);
export const createRestaurant = (data, image) =>
  api.post('/merchant/restaurants', multipart(data, image)).then((r) => r.data);
export const updateRestaurant = (data, image) =>
  api.put('/merchant/restaurants/me', multipart(data, image)).then((r) => r.data);

export const getMyProducts = () => api.get('/merchant/products/me').then((r) => r.data);
export const createProduct = (data, image) => api.post('/merchant/products', multipart(data, image)).then((r) => r.data);
export const updateProduct = (id, data, image) =>
  api.put(`/merchant/products/${id}`, multipart(data, image)).then((r) => r.data);
export const deleteProduct = (id) => api.delete(`/merchant/products/${id}`);
