import axios from 'axios';

const TOKEN_KEY = 'agentgpt_token';
const baseURL = import.meta.env.VITE_API_BASE_URL || '';

export const tokenStorage = {
  get: () => localStorage.getItem(TOKEN_KEY),
  set: (token) => {
    if (token) {
      localStorage.setItem(TOKEN_KEY, token);
    } else {
      localStorage.removeItem(TOKEN_KEY);
    }
  },
  clear: () => localStorage.removeItem(TOKEN_KEY),
};

const axiosClient = axios.create({
  baseURL,
  headers: { 'Content-Type': 'application/json' },
  timeout: 60000,
});

axiosClient.interceptors.request.use((config) => {
  const token = tokenStorage.get();
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

axiosClient.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error.response?.status;
    if (status === 401 && !error.config?.url?.includes('/api/auth/login')) {
      tokenStorage.clear();
      window.dispatchEvent(new Event('agentgpt:unauthorized'));
    }
    return Promise.reject(error);
  }
);

export default axiosClient;
