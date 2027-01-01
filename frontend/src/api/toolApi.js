import axiosClient from './axiosClient';

export const toolApi = {
  list: async () => {
    const { data } = await axiosClient.get('/api/tools');
    return data.data;
  },
  execute: async (toolName, input = {}) => {
    const { data } = await axiosClient.post('/api/tools/execute', {
      toolName,
      input,
    });
    return data;
  },
  dashboardSummary: async () => {
    const { data } = await axiosClient.get('/api/dashboard/summary');
    return data.data;
  },
  listExecutions: async (page = 0, size = 50) => {
    const { data } = await axiosClient.get('/api/executions', { params: { page, size } });
    return data.data;
  },
  listPendingApprovals: async () => {
    const { data } = await axiosClient.get('/api/approvals/pending');
    return data.data;
  },
  approve: async (id, note = '') => {
    const { data } = await axiosClient.post(`/api/approvals/${id}/approve`, { note: note || null });
    return data.data;
  },
  reject: async (id, note = '') => {
    const { data } = await axiosClient.post(`/api/approvals/${id}/reject`, { note: note || null });
    return data.data;
  },
};
