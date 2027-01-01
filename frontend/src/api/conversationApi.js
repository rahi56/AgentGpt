import axiosClient from './axiosClient';

export const conversationApi = {
  list: async (page = 0, size = 50) => {
    const { data } = await axiosClient.get('/api/conversations', { params: { page, size } });
    return data.data;
  },
  getById: async (id) => {
    const { data } = await axiosClient.get(`/api/conversations/${id}`);
    return data.data;
  },
  remove: async (id) => {
    await axiosClient.delete(`/api/conversations/${id}`);
  },
};
