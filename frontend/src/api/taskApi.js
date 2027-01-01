import axiosClient from './axiosClient';

export const taskApi = {
  list: async ({ status, priority, search, page = 0, size = 50 } = {}) => {
    const params = { page, size };
    if (status) params.status = status;
    if (priority) params.priority = priority;
    if (search?.trim()) params.search = search.trim();
    const { data } = await axiosClient.get('/api/tasks', { params });
    return data.data;
  },
  getById: async (id) => {
    const { data } = await axiosClient.get(`/api/tasks/${id}`);
    return data.data;
  },
  create: async (payload) => {
    const { data } = await axiosClient.post('/api/tasks', payload);
    return data.data;
  },
  update: async (id, payload) => {
    const { data } = await axiosClient.put(`/api/tasks/${id}`, payload);
    return data.data;
  },
  remove: async (id) => {
    await axiosClient.delete(`/api/tasks/${id}`);
  },
};
