import api from './client';

export const getCities = () => api.get('/search/cities').then((r) => r.data);
export const getTrending = (city) => api.get('/search/trending', { params: { city } }).then((r) => r.data);
export const searchRestaurants = (params) => api.get('/search/restaurants', { params }).then((r) => r.data);
export const searchFood = (params) => api.get('/search/food', { params }).then((r) => r.data);
