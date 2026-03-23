<template>
  <div class="statistics-page">
    <div class="card">
      <div class="card-header">
        <span class="title">统计分析</span>
        <el-date-picker
          v-model="dateRange"
          type="daterange"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          value-format="YYYY-MM-DD"
          @change="loadData"
        />
      </div>

      <!-- 智能洞察卡片 -->
      <el-row :gutter="20" v-if="insights.length > 0">
        <el-col :span="24">
          <div class="insights-card">
            <div class="insights-title">智能洞察</div>
            <el-row :gutter="12">
              <el-col :xs="24" :sm="12" :md="6" v-for="insight in insights" :key="insight.type">
                <div class="insight-item" :class="insight.type">
                  <div class="insight-icon">
                    <el-icon v-if="insight.type === 'warning'"><WarningFilled /></el-icon>
                    <el-icon v-else-if="insight.type === 'success'"><CircleCheckFilled /></el-icon>
                    <el-icon v-else><InfoFilled /></el-icon>
                  </div>
                  <div class="insight-content">
                    <div class="insight-label">{{ insight.label }}</div>
                    <div class="insight-value">{{ insight.value }}</div>
                  </div>
                </div>
              </el-col>
            </el-row>
          </div>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :xs="24" :lg="12">
          <div class="chart-card">
            <div class="chart-header">
              <div class="chart-title">收支趋势</div>
              <el-select v-model="granularity" size="small" @change="loadAggregateData" style="width: 100px">
                <el-option label="按日" value="daily" />
                <el-option label="按周" value="weekly" />
                <el-option label="按月" value="monthly" />
                <el-option label="按季" value="quarterly" />
                <el-option label="按年" value="yearly" />
              </el-select>
            </div>
            <div ref="trendChart" class="chart"></div>
          </div>
        </el-col>
        <el-col :xs="24" :lg="12">
          <div class="chart-card">
            <div class="chart-title">支出分类</div>
            <div ref="categoryChart" class="chart"></div>
          </div>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :xs="24" :lg="12">
          <div class="chart-card">
            <div class="chart-title">成员支出</div>
            <div ref="memberChart" class="chart"></div>
          </div>
        </el-col>
        <el-col :xs="24" :lg="12">
          <div class="chart-card">
            <div class="chart-title">消费趋势预测</div>
            <div ref="predictChart" class="chart"></div>
          </div>
        </el-col>
      </el-row>

      <!-- 综合预测报告卡片 -->
      <el-row :gutter="20" v-if="comprehensivePrediction">
        <el-col :span="24">
          <div class="prediction-card">
            <div class="prediction-title">
              <el-icon><TrendCharts /></el-icon>
              综合预测报告
            </div>
            <el-row :gutter="16">
              <el-col :xs="12" :sm="6">
                <div class="prediction-item">
                  <div class="prediction-label">本月已支出</div>
                  <div class="prediction-value expense">{{ formatMoney(comprehensivePrediction.currentMonthExpense) }}</div>
                </div>
              </el-col>
              <el-col :xs="12" :sm="6">
                <div class="prediction-item">
                  <div class="prediction-label">预测本月总支出</div>
                  <div class="prediction-value predicted">{{ formatMoney(comprehensivePrediction.predictedMonthTotal) }}</div>
                </div>
              </el-col>
              <el-col :xs="12" :sm="6">
                <div class="prediction-item">
                  <div class="prediction-label">日均支出</div>
                  <div class="prediction-value">{{ formatMoney(comprehensivePrediction.dailyAverage) }}</div>
                </div>
              </el-col>
              <el-col :xs="12" :sm="6">
                <div class="prediction-item">
                  <div class="prediction-label">推荐月度预算</div>
                  <div class="prediction-value budget">{{ formatMoney(comprehensivePrediction.suggestedMonthlyBudget) }}</div>
                </div>
              </el-col>
            </el-row>
            <div class="prediction-trend">
              <div class="trend-indicator" :class="comprehensivePrediction.trendDirection">
                <el-icon v-if="comprehensivePrediction.trendDirection === 'increasing'"><Top /></el-icon>
                <el-icon v-else-if="comprehensivePrediction.trendDirection === 'decreasing'"><Bottom /></el-icon>
                <el-icon v-else><Minus /></el-icon>
                <span>{{ getTrendLabel(comprehensivePrediction.trendDirection) }}</span>
              </div>
              <div class="trend-suggestion" v-if="comprehensivePrediction.trendMessage">
                <el-icon><InfoFilled /></el-icon>
                {{ comprehensivePrediction.trendMessage }}
              </div>
            </div>
          </div>
        </el-col>
      </el-row>

      <!-- 季节性分析卡片 -->
      <el-row :gutter="20" v-if="seasonalityData && seasonalityData.hasSeasonality">
        <el-col :xs="24" :lg="12">
          <div class="chart-card algorithm-card">
            <div class="chart-title">
              <el-icon><Calendar /></el-icon>
              周度消费模式
            </div>
            <div ref="weekdayChart" class="chart"></div>
            <div class="algorithm-insight" v-if="seasonalityData.peakWeekday">
              <el-tag type="warning" size="small">消费高峰: {{ seasonalityData.peakWeekday }}</el-tag>
              <span class="insight-text">{{ seasonalityData.insight }}</span>
            </div>
          </div>
        </el-col>
        <el-col :xs="24" :lg="12">
          <div class="chart-card algorithm-card">
            <div class="chart-title">
              <el-icon><DataAnalysis /></el-icon>
              移动平均对比
            </div>
            <div class="ma-comparison" v-if="movingAverages">
              <div class="ma-item">
                <div class="ma-label">SMA (简单平均)</div>
                <div class="ma-value">{{ formatMoney(movingAverages.sma?.sma) }}</div>
              </div>
              <div class="ma-item">
                <div class="ma-label">EMA (指数平均)</div>
                <div class="ma-value">{{ formatMoney(movingAverages.ema?.ema) }}</div>
              </div>
              <div class="ma-item">
                <div class="ma-label">WMA (加权平均)</div>
                <div class="ma-value">{{ formatMoney(movingAverages.wma?.wma) }}</div>
              </div>
              <div class="ma-recommendation">
                <el-icon><InfoFilled /></el-icon>
                {{ movingAverages.recommendation }}
              </div>
            </div>
          </div>
        </el-col>
      </el-row>

      <!-- 异常检测列表 -->
      <el-row :gutter="20" v-if="anomalies.length > 0">
        <el-col :span="24">
          <div class="chart-card">
            <div class="chart-title">异常消费检测</div>
            <el-table :data="anomalies" stripe>
              <el-table-column prop="transaction_date" label="日期" width="150" />
              <el-table-column prop="amount" label="金额">
                <template #default="{ row }">
                  <span :class="row.anomalyType === 'high' ? 'text-danger' : 'text-success'">
                    {{ formatMoney(row.amount) }}
                  </span>
                </template>
              </el-table-column>
              <el-table-column prop="zScore" label="Z-Score" width="100">
                <template #default="{ row }">
                  <el-tag :type="row.zScore > 0 ? 'danger' : 'success'" size="small">
                    {{ row.zScore.toFixed(2) }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="anomalyType" label="类型" width="100">
                <template #default="{ row }">
                  <el-tag :type="row.anomalyType === 'high' ? 'warning' : 'info'" size="small">
                    {{ row.anomalyType === 'high' ? '异常高' : '异常低' }}
                  </el-tag>
                </template>
              </el-table-column>
            </el-table>
          </div>
        </el-col>
      </el-row>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, watch, onActivated } from 'vue'
import { useUserStore } from '@/stores/user'
import { useDataRefreshStore } from '@/stores/dataRefresh'
import { statisticsApi } from '@/api'
import * as echarts from 'echarts'
import dayjs from 'dayjs'
import { WarningFilled, CircleCheckFilled, InfoFilled, TrendCharts, Top, Bottom, Minus, Calendar, DataAnalysis } from '@element-plus/icons-vue'

const userStore = useUserStore()
const dataRefreshStore = useDataRefreshStore()

const dateRange = ref([dayjs().startOf('month').format('YYYY-MM-DD'), dayjs().endOf('month').format('YYYY-MM-DD')])
const granularity = ref('monthly')
const trendChart = ref(null)
const categoryChart = ref(null)
const memberChart = ref(null)
const predictChart = ref(null)
const insights = ref([])
const anomalies = ref([])
const comprehensivePrediction = ref(null)
const seasonalityData = ref(null)
const movingAverages = ref(null)
const weekdayChart = ref(null)

let trendChartInstance = null
let categoryChartInstance = null
let memberChartInstance = null
let predictChartInstance = null
let weekdayChartInstance = null

const formatMoney = (value) => {
  if (value == null) return '¥0.00'
  return '¥' + Number(value).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

const loadData = async () => {
  const familyId = userStore.currentFamily?.id
  if (!familyId || !dateRange.value) return

  const [startDate, endDate] = dateRange.value

  try {
    const [trendRes, categoryRes, memberRes, yoyRes, momRes, anomaliesRes, predictRes, compPredictRes] = await Promise.all([
      statisticsApi.getTrend(familyId, startDate, endDate),
      statisticsApi.getCategory(familyId, startDate, endDate),
      statisticsApi.getMember(familyId, startDate, endDate),
      statisticsApi.getYearOverYear(familyId, startDate, endDate),
      statisticsApi.getMonthOverMonth(familyId, startDate, endDate),
      statisticsApi.getAnomalies(familyId, startDate, endDate),
      statisticsApi.predictTrend(familyId, startDate, endDate, 7),
      statisticsApi.getComprehensivePrediction(familyId, startDate, endDate)
    ])

    if (trendRes.code === 200) {
      renderTrendChart(trendRes.data)
    }
    if (categoryRes.code === 200) {
      renderCategoryChart(categoryRes.data)
    }
    if (memberRes.code === 200) {
      renderMemberChart(memberRes.data)
    }
    if (yoyRes.code === 200) {
      buildInsights(yoyRes.data, momRes.data)
    }
    if (anomaliesRes.code === 200) {
      anomalies.value = anomaliesRes.data
    }
    if (predictRes.code === 200) {
      renderPredictChart(predictRes.data, trendRes.data)
    }
    if (compPredictRes.code === 200) {
      comprehensivePrediction.value = compPredictRes.data
    }

    // 加载季节性分析和移动平均
    const [seasonalityRes, maRes] = await Promise.all([
      statisticsApi.getSeasonality(familyId, startDate, endDate),
      statisticsApi.getMovingAverages(familyId, 30)
    ])

    if (seasonalityRes.code === 200 && seasonalityRes.data.hasSeasonality) {
      seasonalityData.value = seasonalityRes.data
      setTimeout(() => renderWeekdayChart(seasonalityRes.data.weekdayPattern), 100)
    }
    if (maRes.code === 200) {
      movingAverages.value = maRes.data
    }
  } catch (error) {
    console.error(error)
  }
}

const loadAggregateData = async () => {
  const familyId = userStore.currentFamily?.id
  if (!familyId || !dateRange.value) return

  const [startDate, endDate] = dateRange.value

  try {
    const res = await statisticsApi.getAggregate(familyId, startDate, endDate, granularity.value)
    if (res.code === 200) {
      renderAggregateChart(res.data)
    }
  } catch (error) {
    console.error(error)
  }
}

const getTrendLabel = (direction) => {
  const labels = {
    'increasing': '支出上升趋势',
    'decreasing': '支出下降趋势',
    'stable': '支出保持稳定'
  }
  return labels[direction] || '趋势分析中'
}

const buildInsights = (yoy, mom) => {
  insights.value = []

  // 同比分析
  const yoyRate = Number(yoy.changeRate || 0)
  insights.value.push({
    type: yoyRate > 0 ? 'warning' : 'success',
    label: '同比变化',
    value: `${yoyRate > 0 ? '+' : ''}${yoyRate.toFixed(1)}%`
  })

  // 环比分析
  const momRate = Number(mom.changeRate || 0)
  insights.value.push({
    type: momRate > 0 ? 'warning' : 'success',
    label: '环比变化',
    value: `${momRate > 0 ? '+' : ''}${momRate.toFixed(1)}%`
  })

  // 当前支出
  insights.value.push({
    type: 'info',
    label: '本期支出',
    value: formatMoney(yoy.currentPeriod)
  })

  // 预测提示
  insights.value.push({
    type: 'info',
    label: '去年同期',
    value: formatMoney(yoy.previousPeriod)
  })
}

const renderTrendChart = (data) => {
  if (!trendChartInstance) {
    trendChartInstance = echarts.init(trendChart.value)
  }

  const dates = [...new Set(data.map(d => d.date))].sort()
  const incomeData = dates.map(date => {
    const item = data.find(d => d.date === date && d.type === 'income')
    return item ? Number(item.total) : 0
  })
  const expenseData = dates.map(date => {
    const item = data.find(d => d.date === date && d.type === 'expense')
    return item ? Number(item.total) : 0
  })

  trendChartInstance.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: ['收入', '支出'] },
    xAxis: { type: 'category', data: dates },
    yAxis: { type: 'value' },
    series: [
      { name: '收入', type: 'line', data: incomeData, itemStyle: { color: '#52c41a' }, smooth: true },
      { name: '支出', type: 'line', data: expenseData, itemStyle: { color: '#f5222d' }, smooth: true }
    ]
  })
}

const renderAggregateChart = (data) => {
  if (!trendChartInstance) {
    trendChartInstance = echarts.init(trendChart.value)
  }

  const periods = data.map(d => d.period)
  const amounts = data.map(d => Number(d.amount))

  trendChartInstance.setOption({
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: periods },
    yAxis: { type: 'value' },
    series: [
      { name: '支出', type: 'bar', data: amounts, itemStyle: { color: '#1890ff' } }
    ]
  })
}

const renderCategoryChart = (data) => {
  if (!categoryChartInstance) {
    categoryChartInstance = echarts.init(categoryChart.value)
  }

  const pieData = data.map(d => ({ 
    name: d.category_name || `分类${d.category_id}`, 
    value: Number(d.total) 
  }))

  categoryChartInstance.setOption({
    tooltip: { trigger: 'item' },
    legend: { orient: 'vertical', left: 'left' },
    series: [{
      type: 'pie',
      radius: '50%',
      data: pieData,
      emphasis: { itemStyle: { shadowBlur: 10, shadowOffsetX: 0, shadowColor: 'rgba(0, 0, 0, 0.5)' } }
    }]
  })
}

const renderMemberChart = (data) => {
  if (!memberChartInstance) {
    memberChartInstance = echarts.init(memberChart.value)
  }

  const pieData = data.map(d => ({ 
    name: d.member_name || `成员${d.member_id}`, 
    value: Number(d.total) 
  }))

  memberChartInstance.setOption({
    tooltip: { trigger: 'item' },
    legend: { orient: 'vertical', left: 'left' },
    series: [{
      type: 'pie',
      radius: ['40%', '70%'],
      data: pieData,
      emphasis: { itemStyle: { shadowBlur: 10, shadowOffsetX: 0, shadowColor: 'rgba(0, 0, 0, 0.5)' } }
    }]
  })
}

const renderWeekdayChart = (weekdayPattern) => {
  if (!weekdayChart.value) return
  
  if (!weekdayChartInstance) {
    weekdayChartInstance = echarts.init(weekdayChart.value)
  }

  const weekdays = Object.keys(weekdayPattern)
  const values = Object.values(weekdayPattern).map(v => Number(v))
  
  // 找出最高值用于高亮显示
  const maxValue = Math.max(...values)

  weekdayChartInstance.setOption({
    tooltip: { trigger: 'axis' },
    xAxis: { 
      type: 'category', 
      data: weekdays,
      axisLabel: { fontSize: 12 }
    },
    yAxis: { type: 'value' },
    series: [{
      type: 'bar',
      data: values.map((v, i) => ({
        value: v,
        itemStyle: {
          color: v === maxValue ? '#f5222d' : '#1890ff'
        }
      })),
      label: {
        show: true,
        position: 'top',
        formatter: (params) => '¥' + params.value.toFixed(0)
      }
    }]
  })
}

const renderPredictChart = (predictData, historicalData) => {
  if (!predictChartInstance) {
    predictChartInstance = echarts.init(predictChart.value)
  }

  // 历史数据
  const historicalDates = historicalData?.map(d => d.date) || []
  const historicalAmounts = historicalData?.filter(d => d.type === 'expense').map(d => Number(d.total)) || []

  // 预测数据
  const predictedDaily = Number(predictData.predictedDailyAmount || 0)
  const confidence = Number(predictData.confidence || 0)

  const option = {
    tooltip: { trigger: 'axis' },
    legend: { data: ['历史支出', '预测日均'] },
    xAxis: { type: 'category', data: historicalDates },
    yAxis: { type: 'value' },
    series: [
      {
        name: '历史支出',
        type: 'line',
        data: historicalAmounts,
        itemStyle: { color: '#1890ff' },
        smooth: true
      },
      {
        name: '预测日均',
        type: 'line',
        data: new Array(historicalDates.length).fill(predictedDaily),
        itemStyle: { color: '#faad14' },
        lineStyle: { type: 'dashed' }
      }
    ],
    graphic: [{
      type: 'text',
      right: 10,
      top: 10,
      style: {
        text: `预测日均: ${formatMoney(predictedDaily)}\n置信度: ${(confidence * 100).toFixed(1)}%`,
        fontSize: 12,
        fill: '#666'
      }
    }]
  }

  predictChartInstance.setOption(option)
}

const handleResize = () => {
  trendChartInstance?.resize()
  categoryChartInstance?.resize()
  memberChartInstance?.resize()
  predictChartInstance?.resize()
  weekdayChartInstance?.resize()
}

watch(() => userStore.currentFamily, (family) => {
  if (family?.id) {
    loadData()
  }
}, { immediate: true })

onMounted(() => {
  if (userStore.currentFamily?.id) {
    loadData()
  }
  window.addEventListener('resize', handleResize)
})

// 每次进入页面都刷新数据
onActivated(() => {
  loadData()
})

// 监听全局数据刷新事件
watch(() => dataRefreshStore.refreshVersion, () => {
  loadData()
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  trendChartInstance?.dispose()
  categoryChartInstance?.dispose()
  memberChartInstance?.dispose()
  predictChartInstance?.dispose()
  weekdayChartInstance?.dispose()
})
</script>

<style lang="scss" scoped>
.statistics-page {
  .card {
    background: #fff;
    border-radius: 12px;
    padding: 20px;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);

    .card-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 20px;

      .title {
        font-size: 18px;
        font-weight: 600;
        color: #333;
      }
    }
  }

  .insights-card {
    background: linear-gradient(135deg, #f5f7fa 0%, #e4e7ed 100%);
    border-radius: 12px;
    padding: 16px;
    margin-bottom: 20px;

    .insights-title {
      font-size: 16px;
      font-weight: 600;
      color: #333;
      margin-bottom: 12px;
    }

    .insight-item {
      display: flex;
      align-items: center;
      padding: 12px;
      background: #fff;
      border-radius: 8px;
      margin-bottom: 8px;

      &.warning {
        border-left: 3px solid #faad14;
      }

      &.success {
        border-left: 3px solid #52c41a;
      }

      &.info {
        border-left: 3px solid #1890ff;
      }

      .insight-icon {
        margin-right: 12px;
        font-size: 24px;

        .warning { color: #faad14; }
        .success { color: #52c41a; }
        .info { color: #1890ff; }
      }

      .insight-content {
        .insight-label {
          font-size: 12px;
          color: #999;
        }

        .insight-value {
          font-size: 18px;
          font-weight: 600;
          color: #333;
        }
      }
    }
  }

  .chart-card {
    background: #fafafa;
    border-radius: 8px;
    padding: 16px;
    margin-bottom: 20px;

    .chart-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 12px;
    }

    .chart-title {
      font-size: 16px;
      font-weight: 600;
      color: #333;
      margin-bottom: 12px;
    }

    .chart {
      height: 300px;
    }
  }

  .text-danger {
    color: #f5222d;
    font-weight: 600;
  }

  .text-success {
    color: #52c41a;
    font-weight: 600;
  }

  .prediction-card {
    background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
    border-radius: 12px;
    padding: 20px;
    margin-bottom: 20px;
    color: #fff;

    .prediction-title {
      display: flex;
      align-items: center;
      gap: 8px;
      font-size: 18px;
      font-weight: 600;
      margin-bottom: 20px;
    }

    .prediction-item {
      background: rgba(255, 255, 255, 0.15);
      border-radius: 8px;
      padding: 16px;
      text-align: center;
      margin-bottom: 12px;

      .prediction-label {
        font-size: 12px;
        opacity: 0.9;
        margin-bottom: 8px;
      }

      .prediction-value {
        font-size: 20px;
        font-weight: 700;

        &.expense {
          color: #ff7875;
        }

        &.predicted {
          color: #ffd666;
        }

        &.budget {
          color: #95de64;
        }
      }
    }

    .prediction-trend {
      display: flex;
      align-items: center;
      justify-content: space-between;
      flex-wrap: wrap;
      gap: 12px;
      margin-top: 8px;
      padding-top: 16px;
      border-top: 1px solid rgba(255, 255, 255, 0.2);

      .trend-indicator {
        display: flex;
        align-items: center;
        gap: 6px;
        padding: 8px 16px;
        border-radius: 20px;
        font-size: 14px;
        font-weight: 500;

        &.increasing {
          background: rgba(255, 77, 79, 0.3);
        }

        &.decreasing {
          background: rgba(82, 196, 26, 0.3);
        }

        &.stable {
          background: rgba(24, 144, 255, 0.3);
        }
      }

      .trend-suggestion {
        display: flex;
        align-items: center;
        gap: 6px;
        font-size: 13px;
        opacity: 0.9;
      }
    }
  }

  .algorithm-card {
    .chart-title {
      display: flex;
      align-items: center;
      gap: 8px;
    }

    .algorithm-insight {
      display: flex;
      align-items: center;
      gap: 12px;
      margin-top: 12px;
      padding: 12px;
      background: #f5f5f5;
      border-radius: 8px;

      .insight-text {
        font-size: 13px;
        color: #666;
      }
    }
  }

  .ma-comparison {
    padding: 16px;

    .ma-item {
      display: flex;
      justify-content: space-between;
      align-items: center;
      padding: 12px 0;
      border-bottom: 1px solid #f0f0f0;

      &:last-of-type {
        border-bottom: none;
      }

      .ma-label {
        font-size: 14px;
        color: #666;
      }

      .ma-value {
        font-size: 18px;
        font-weight: 600;
        color: #333;
      }
    }

    .ma-recommendation {
      display: flex;
      align-items: center;
      gap: 8px;
      margin-top: 16px;
      padding: 12px;
      background: linear-gradient(135deg, #e6f7ff 0%, #bae7ff 100%);
      border-radius: 8px;
      font-size: 13px;
      color: #1890ff;
    }
  }
}
</style>
