import axiosClient from './axiosClient';

export const agentApi = {
  chat: async ({ message, conversationId = null }) => {
    const { data } = await axiosClient.post('/api/agent/chat', {
      message,
      conversationId,
    });
    return data;
  },
};
