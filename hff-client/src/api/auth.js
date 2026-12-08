import api from './client';

export const login = (email, password) => api.post('/auth/login', { email, password }).then((r) => r.data);
export const logout = () => api.post('/auth/logout').then((r) => r.data);
export const registerCustomer = (body) => api.post('/auth/register', body).then((r) => r.data);
export const registerMerchant = (body) => api.post('/auth/register/merchant', body).then((r) => r.data);
export const verifyOtp = (email, otp) => api.post('/auth/otp/verify', { email, otp }).then((r) => r.data);
export const resendOtp = (email) => api.post('/auth/otp/resend', { email }).then((r) => r.data);
export const forgotPassword = (email) => api.post('/auth/password/forgot', { email }).then((r) => r.data);
export const resetPassword = (body) => api.post('/auth/password/reset', body).then((r) => r.data);
