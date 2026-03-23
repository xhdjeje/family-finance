import request from './request'

export const authApi = {
  login(data) {
    return request.post('/auth/login', data)
  },

  register(data) {
    return request.post('/auth/register', data)
  },

  refresh(refreshToken) {
    return request.post('/auth/refresh', refreshToken)
  }
}

export const familyApi = {
  getList() {
    return request.get('/family')
  },

  getById(id) {
    return request.get(`/family/${id}`)
  },

  create(data) {
    return request.post('/family', data)
  },

  delete(id) {
    return request.delete(`/family/${id}`)
  },

  join(inviteCode) {
    return request.post('/family/join', null, { params: { inviteCode } })
  },

  leave(id) {
    return request.post(`/family/${id}/leave`)
  },

  removeMember(familyId, memberId) {
    return request.delete(`/family/${familyId}/members/${memberId}`)
  },

  updateMemberRole(familyId, memberId, role) {
    return request.put(`/family/${familyId}/members/${memberId}/role`, null, { params: { role } })
  },

  // 获取家庭统计数据
  getStatistics(familyId, startDate, endDate) {
    return request.get(`/family/${familyId}/statistics`, { params: { startDate, endDate } })
  }
}

export const accountApi = {
  getList(familyId) {
    return request.get('/accounts', { params: { familyId } })
  },

  getById(id, familyId) {
    return request.get(`/accounts/${id}`, { params: { familyId } })
  },

  create(data, familyId) {
    return request.post('/accounts', data, { params: { familyId } })
  },

  update(id, data, familyId) {
    return request.put(`/accounts/${id}`, data, { params: { familyId } })
  },

  delete(id, familyId) {
    return request.delete(`/accounts/${id}`, { params: { familyId } })
  },

  transfer(familyId, fromAccountId, toAccountId, amount) {
    return request.post('/accounts/transfer', null, { params: { familyId, fromAccountId, toAccountId, amount } })
  }
}

export const transactionApi = {
  getList(params) {
    return request.get('/transactions', { params })
  },

  getById(id, familyId) {
    return request.get(`/transactions/${id}`, { params: { familyId } })
  },

  create(data, familyId) {
    return request.post('/transactions', data, { params: { familyId } })
  },

  update(id, data, familyId) {
    return request.put(`/transactions/${id}`, data, { params: { familyId } })
  },

  delete(id, familyId) {
    return request.delete(`/transactions/${id}`, { params: { familyId } })
  }
}

export const budgetApi = {
  getList(familyId) {
    return request.get('/budgets', { params: { familyId } })
  },

  getById(id, familyId) {
    return request.get(`/budgets/${id}`, { params: { familyId } })
  },

  create(data, familyId) {
    return request.post('/budgets', data, { params: { familyId } })
  },

  update(id, data, familyId) {
    return request.put(`/budgets/${id}`, data, { params: { familyId } })
  },

  delete(id, familyId) {
    return request.delete(`/budgets/${id}`, { params: { familyId } })
  },

  getExecution(id, familyId) {
    return request.get(`/budgets/${id}/execution`, { params: { familyId } })
  },

  getDashboard(familyId) {
    return request.get('/budgets/dashboard', { params: { familyId } })
  }
}

export const statisticsApi = {
  getSummary(familyId, startDate, endDate) {
    return request.get('/statistics/summary', { params: { familyId, startDate, endDate } })
  },

  getTrend(familyId, startDate, endDate) {
    return request.get('/statistics/trend', { params: { familyId, startDate, endDate } })
  },

  getCategory(familyId, startDate, endDate) {
    return request.get('/statistics/category', { params: { familyId, startDate, endDate } })
  },

  getMember(familyId, startDate, endDate) {
    return request.get('/statistics/member', { params: { familyId, startDate, endDate } })
  },

  // 时间序列聚合分析
  getAggregate(familyId, startDate, endDate, granularity = 'monthly') {
    return request.get('/statistics/aggregate', { params: { familyId, startDate, endDate, granularity } })
  },

  // 同比分析
  getYearOverYear(familyId, startDate, endDate) {
    return request.get('/statistics/year-over-year', { params: { familyId, startDate, endDate } })
  },

  // 环比分析
  getMonthOverMonth(familyId, startDate, endDate) {
    return request.get('/statistics/month-over-month', { params: { familyId, startDate, endDate } })
  },

  // 异常检测
  getAnomalies(familyId, startDate, endDate) {
    return request.get('/statistics/anomalies', { params: { familyId, startDate, endDate } })
  },

  // 消费趋势预测
  predictTrend(familyId, startDate, endDate, predictDays = 7) {
    return request.get('/statistics/predict', { params: { familyId, startDate, endDate, predictDays } })
  },

  // 综合预测报告
  getComprehensivePrediction(familyId, startDate, endDate) {
    return request.get('/statistics/comprehensive-prediction', { params: { familyId, startDate, endDate } })
  },

  // 移动平均对比
  getMovingAverages(familyId, windowDays = 30) {
    return request.get('/statistics/moving-averages', { params: { familyId, windowDays } })
  },

  // 季节性分析
  getSeasonality(familyId, startDate, endDate) {
    return request.get('/statistics/seasonality', { params: { familyId, startDate, endDate } })
  },

  // IQR异常检测
  getAnomaliesIQR(familyId, startDate, endDate) {
    return request.get('/statistics/anomalies-iqr', { params: { familyId, startDate, endDate } })
  },

  // 综合异常检测
  getAnomaliesComprehensive(familyId, startDate, endDate) {
    return request.get('/statistics/anomalies-comprehensive', { params: { familyId, startDate, endDate } })
  },

  // Holt-Winters预测
  getHoltWinters(familyId, startDate, endDate, seasonLength = 7, predictDays = 7) {
    return request.get('/statistics/holt-winters', { params: { familyId, startDate, endDate, seasonLength, predictDays } })
  },

  // 分类预测
  getPredictByCategory(familyId, startDate, endDate, predictDays = 30) {
    return request.get('/statistics/predict-by-category', { params: { familyId, startDate, endDate, predictDays } })
  },

  // 高级预测报告
  getAdvancedPrediction(familyId, startDate, endDate, predictDays = 7) {
    return request.get('/statistics/advanced-prediction', { params: { familyId, startDate, endDate, predictDays } })
  }
}

export const categoryApi = {
  getList(familyId, type) {
    return request.get('/categories', { params: { familyId, type } })
  },

  create(data, familyId) {
    return request.post('/categories', data, { params: { familyId } })
  },

  update(id, data) {
    return request.put(`/categories/${id}`, data)
  },

  delete(id) {
    return request.delete(`/categories/${id}`)
  }
}
