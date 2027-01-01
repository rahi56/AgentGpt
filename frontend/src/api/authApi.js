import axiosClient from './axiosClient';

export const authApi = {
  register: async (payload) => {
    const { data } = await axiosClient.post('/api/auth/register', payload);
    return data.data;
  },
  login: async (payload) => {
    const { data } = await axiosClient.post('/api/auth/login', payload);
    return data.data;
  },
  logout: async () => {
    await axiosClient.post('/api/auth/logout');
  },
  me: async () => {
    const { data } = await axiosClient.get('/api/auth/me');
    return data.data;
  },
};
