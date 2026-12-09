<template>
  <div class="statistics-page">
    <el-card class="top-bar-card">
      <div class="top-bar-content">
        <div class="header-left">
          <span class="header-icon">📊</span>
          <span class="top-bar-title">药品质量统计分析</span>
        </div>
        <div class="top-bar-actions">
          <span class="line-label">选择产线：</span>
          <el-select 
            v-model="selectedLine" 
            placeholder="请选择产线" 
            style="width: 280px"
            size="large"
            :loading="lineLoading"
            @change="handleLineChange"
            clearable
          >
            <el-option 
              v-for="item in lineOptions" 
              :key="item.id" 
              :label="`[ID:${item.id}] ${item.pillName}`" 
              :value="item.pillName"
            />
          </el-select>
          <el-tag v-if="currentLineId" type="success" effect="light" size="small" class="line-tag">
            产线ID: {{ currentLineId }}
          </el-tag>
        </div>
      </div>
    </el-card>

    <el-row :gutter="20" class="stats-card-row">
      <el-col :xs="12" :sm="6" v-for="item in statsCardList" :key="item.key">
        <el-card class="stats-card" shadow="hover">
          <div class="stats-card-icon" :style="{ background: item.bg }">
            <span>{{ item.icon }}</span>
          </div>
          <div class="stats-card-content">
            <p class="stats-label">{{ item.label }}</p>
            <p class="stats-value" :style="{ color: item.color }">
              {{ item.formatter ? item.formatter(totalStats[item.key]) : totalStats[item.key] }}
            </p>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card class="chart-card" shadow="hover">
      <template #header>
        <div class="card-header">
          <div class="header-left">
            <span class="card-title">📈 近7日缺陷率趋势</span>
            <el-tag v-if="selectedLine" type="info" effect="light" size="small" class="chart-tag">
              当前产线：{{ selectedLine }}
            </el-tag>
            <el-tag type="success" effect="light" size="small" class="rate-tag">
              平均合格率：{{ totalStats.avgQualifiedRate.toFixed(1) }}%
            </el-tag>
          </div>
          <el-button 
            v-if="currentLineId" 
            type="primary" 
            text 
            size="small" 
            @click="refreshChart"
            :loading="chartLoading"
          >
            刷新数据
          </el-button>
        </div>
      </template>

      <div v-if="chartLoading" class="chart-loading">
        <el-icon class="is-loading"><Loading /></el-icon>
        <p>正在加载统计数据...</p>
      </div>

      <div v-else-if="!currentLineId" class="chart-empty">
        <el-empty description="请先选择产线以查看统计数据" :image-size="120" />
      </div>

      <div v-else-if="statisticsData.length === 0" class="chart-empty">
        <el-empty description="该产线暂无统计数据" :image-size="120" />
      </div>

      <div 
        v-show="currentLineId && statisticsData.length > 0 && !chartLoading"
        ref="chartRef" 
        class="chart-container"
      ></div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, computed, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import { Loading } from '@element-plus/icons-vue'
import * as echarts from 'echarts'
import { getLineList, get7DaysStatistics } from '../api/statistics'

// ---------------- 防抖工具函数 ----------------
const debounce = (fn, delay) => {
  let timer = null
  return function (...args) {
    if (timer) clearTimeout(timer)
    timer = setTimeout(() => fn.apply(this, args), delay)
  }
}

// ---------------- 产线相关数据 ----------------
const lineOptions = ref([])
const lineLoading = ref(false)
const selectedLine = ref('')
const lineIdMap = ref({})
const currentLineId = ref(null)

const handleLineChange = (lineName) => {
  if (!lineName) {
    currentLineId.value = null
    statisticsData.value = []
    return
  }
  const foundId = lineIdMap.value[lineName]
  if (foundId) {
    currentLineId.value = foundId
    ElMessage.success(`已选择产线：${lineName} (ID: ${currentLineId.value})`)
    loadStatisticsData(currentLineId.value)
  } else {
    currentLineId.value = null
    ElMessage.error('未找到产线ID，请检查产线数据')
  }
}

const fetchLines = async () => {
  lineLoading.value = true
  try {
    console.log('🏭 开始获取产线列表...')
    const res = await getLineList()
    console.log('🏭 产线接口完整返回：', res)
    
    let lineData = []
    if (Array.isArray(res)) lineData = res
    else if (Array.isArray(res.data)) lineData = res.data
    else if (res.data && Array.isArray(res.data.data)) lineData = res.data.data
    
    if (lineData.length === 0) {
      ElMessage.warning('产线列表为空，请检查后端接口')
      return
    }

    // 过滤停用的产线
    const filteredLineData = lineData.filter(item => {
      const status = item.status
      return !(status === 0 || status === '0')
    })

    if (filteredLineData.length === 0) {
      ElMessage.warning('没有可用的产线（所有产线status=0）')
      return
    }

    // 格式化产线选项
    lineOptions.value = filteredLineData.map(item => {
      const id = item.id || item.lineId || item.line_id
      const name = item.pillName || item.lineName || item.line_name
      return { id, pillName: name, label: `[ID:${id}] ${name}`, value: name }
    })
    
    // 构建产线ID映射
    lineIdMap.value = {}
    filteredLineData.forEach(item => {
      const id = item.id || item.lineId || item.line_id
      const name = item.pillName || item.lineName || item.line_name
      if (id && name) {
        lineIdMap.value[name] = id
        lineIdMap.value[name.trim()] = id
      }
    })
    
    console.log('🏭 最终产线映射：', lineIdMap.value)
    
    // 自动选中第一条产线
    if (lineOptions.value.length > 0) {
      selectedLine.value = lineOptions.value[0].pillName
      handleLineChange(selectedLine.value)
    }
  } catch (error) {
    console.error('❌ 获取产线列表失败：', error)
    ElMessage.error('获取产线列表失败：' + (error.message || '未知错误'))
  } finally {
    lineLoading.value = false
  }
}

// ---------------- 图表&数据相关逻辑 ----------------
const chartRef = ref(null)
let myChart = null
const chartLoading = ref(false)
const statisticsData = ref([])

// 核心指标卡片配置
const statsCardList = [
  { key: 'totalDetect', label: '累计检测总数', icon: '🧪', bg: 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)', color: '#667eea' },
  { key: 'totalGood', label: '累计合格数量', icon: '✅', bg: 'linear-gradient(135deg, #00B42A 0%, #27C348 100%)', color: '#00B42A' },
  { key: 'totalFlaw', label: '累计瑕疵数量', icon: '⚠️', bg: 'linear-gradient(135deg, #FF7D00 0%, #FF9A2E 100%)', color: '#FF7D00' },
  { key: 'avgQualifiedRate', label: '平均合格率', icon: '📈', bg: 'linear-gradient(135deg, #165DFF 0%, #4080FF 100%)', color: '#165DFF', formatter: (val) => `${val.toFixed(1)}%` }
]

// 汇总统计计算
const totalStats = computed(() => {
  const data = statisticsData.value
  if (data.length === 0) return { totalDetect: 0, totalGood: 0, totalFlaw: 0, avgQualifiedRate: 0 }

  // 兼容下划线和驼峰两种字段名
  const getValue = (item, key) => {
    return item[key] || item[key.toLowerCase().replace(/([a-z])([A-Z])/g, '$1_$2')] || 0
  }

  const totalDetect = data.reduce((sum, item) => sum + getValue(item, 'totalDetect'), 0)
  const totalGood = data.reduce((sum, item) => sum + getValue(item, 'totalGood'), 0)
  const totalContamination = data.reduce((sum, item) => sum + getValue(item, 'totalContamination'), 0)
  const totalCrack = data.reduce((sum, item) => sum + getValue(item, 'totalCrack'), 0)
  const totalBulge = data.reduce((sum, item) => sum + getValue(item, 'totalBulge'), 0)
  const totalDeficiency = data.reduce((sum, item) => sum + getValue(item, 'totalDeficiency'), 0)
  const totalStab = data.reduce((sum, item) => sum + getValue(item, 'totalStab'), 0)
  
  const totalFlaw = totalContamination + totalCrack + totalBulge + totalDeficiency + totalStab
  
  // 计算平均合格率
  const avgRate = data.reduce((sum, item) => {
    const total = getValue(item, 'totalDetect') || 1
    const good = getValue(item, 'totalGood')
    return sum + ((good / total) * 100)
  }, 0) / data.length

  return { totalDetect, totalGood, totalFlaw, avgQualifiedRate: avgRate || 0 }
})

// 加载统计数据
const loadStatisticsData = async (lineId) => {
  if (!lineId) return
  chartLoading.value = true
  try {
    console.log('📊 开始获取统计数据，产线ID：', lineId)
    const res = await get7DaysStatistics(lineId)
    console.log('📊 统计接口完整返回：', res)
    
    // 兼容多层级返回数据
    let data = []
    if (Array.isArray(res)) data = res
    else if (Array.isArray(res.data)) data = res.data
    else if (res.data && Array.isArray(res.data.data)) data = res.data.data
    
    console.log('📊 最终解析到的统计数据：', data)
    statisticsData.value = data
    
    if (data.length === 0) {
      ElMessage.warning('该产线暂无7天统计数据')
      if (myChart) myChart.clear()
      return
    }
    
    // 确保DOM完全渲染后再进行图表初始化
    await nextTick()
    setTimeout(() => {
      console.log('📊 DOM已就绪，开始渲染图表')
      renderChart(data)
    }, 100)
    
  } catch (error) {
    console.error('❌ 获取统计数据失败：', error)
    ElMessage.error('获取统计数据失败：' + (error.message || '未知错误'))
  } finally {
    chartLoading.value = false
  }
}

// 刷新图表
const refreshChart = () => {
  if (currentLineId.value) loadStatisticsData(currentLineId.value)
}

// 【修复版】X轴完全铺满 + 图例右上角
const renderChart = (data) => {
  if (!chartRef.value) {
    console.error('❌ 图表容器DOM不存在！')
    return
  }

  // 销毁旧实例
  if (myChart) {
    try { myChart.dispose() } catch (e) { console.warn('⚠️ 旧实例销毁失败', e) }
    myChart = null
  }

  // 初始化新实例
  myChart = echarts.init(chartRef.value)

  // 字段兼容函数
  const getValue = (item, key) => {
    return item[key] || item[key.toLowerCase().replace(/([a-z])([A-Z])/g, '$1_$2')] || 0
  }
  const getDate = (item) => {
    return item.statDate || item.stat_date || new Date().toLocaleDateString()
  }

  // 数据排序
  const sortedData = [...data].sort((a, b) => new Date(getDate(a)) - new Date(getDate(b)))

  // X轴日期格式化
  const xData = sortedData.map(item => {
    const d = new Date(getDate(item))
    return `${d.getMonth() + 1}月${d.getDate()}日`
  })

  // 计算所有缺陷类型的比例
  const contaminationRate = []
  const crackRate = []
  const bulgeRate = []
  const deficiencyRate = []
  const stabRate = []
  
  sortedData.forEach(item => {
    const total = getValue(item, 'totalDetect') || 1
    const contamination = getValue(item, 'totalContamination')
    const crack = getValue(item, 'totalCrack')
    const bulge = getValue(item, 'totalBulge')
    const deficiency = getValue(item, 'totalDeficiency')
    const stab = getValue(item, 'totalStab')
    
    contaminationRate.push(Number(((contamination / total) * 100).toFixed(2)))
    crackRate.push(Number(((crack / total) * 100).toFixed(2)))
    bulgeRate.push(Number(((bulge / total) * 100).toFixed(2)))
    deficiencyRate.push(Number(((deficiency / total) * 100).toFixed(2)))
    stabRate.push(Number(((stab / total) * 100).toFixed(2)))
  })

  // 动态计算Y轴最大值
  const allRates = [...contaminationRate, ...crackRate, ...bulgeRate, ...deficiencyRate, ...stabRate]
  const maxRate = Math.max(...allRates)
  const yAxisMax = Math.ceil(maxRate * 1.2)

  // Echarts 配置项
  const option = {
    backgroundColor: 'transparent',
    tooltip: {
      trigger: 'axis',
      backgroundColor: 'rgba(255, 255, 255, 0.95)',
      borderColor: '#e4e7ed',
      borderWidth: 1,
      textStyle: { color: '#303133', fontSize: 13 },
      padding: [12, 16],
      formatter: (params) => {
        let html = `<div style="font-weight: 600; margin-bottom: 8px;">${params[0].axisValue}</div>`
        params.forEach(item => {
          html += `<div style="display: flex; align-items: center; gap: 8px; margin: 4px 0;">
            <span style="display: inline-block; width: 8px; height: 8px; border-radius: 50%; background: ${item.color};"></span>
            <span style="color: #606266;">${item.seriesName}：</span>
            <span style="font-weight: 600; color: ${item.color};">${item.data}%</span>
          </div>`
        })
        return html
      }
    },
    // 【修改点1】将图例放置在右上角并横向排布
    legend: {
      data: ['污染率', '破损率', '凸起率', '缺失率', '突刺率'],
      orient: 'horizontal',
      top: '0%', 
      right: '2%', // 距离右侧2%
      itemWidth: 14,
      itemHeight: 14,
      itemGap: 20, 
      textStyle: { fontSize: 13, color: '#606266' },
      icon: 'roundRect'
    },
    // 【修改点2】利用 containLabel 自动计算宽高，防止拉伸不均或超出截断
    grid: { 
      left: '2%', 
      right: '4%', // 留出一点右侧空间以防最后一个X轴文字被裁切
      bottom: '5%', // 底部留出空间显示文字
      top: '15%', // 顶部留出空间显示图例
      containLabel: true // 开启自适应标签！这是铺满并防止挤压的关键
    },
    xAxis: {
      type: 'category',
      boundaryGap: true, // 设置为true，让两侧稍微留出边距，看起来更舒展
      data: xData,
      axisLabel: { 
        interval: 0,
        rotate: 45, 
        color: '#909399', 
        fontSize: 12,
        margin: 15,
        align: 'center' // 文字居中对齐刻度
      },
      axisLine: { 
        lineStyle: { color: '#e4e7ed' }
      },
      axisTick: { 
        show: true,
        alignWithLabel: true,
        length: 6
      }
    },
    yAxis: {
      type: 'value',
      min: 0,
      max: yAxisMax,
      axisLabel: { 
        formatter: '{value} %', 
        color: '#909399', 
        fontSize: 12 
      },
      axisLine: { show: false },
      axisTick: { show: false },
      splitLine: { 
        lineStyle: { 
          color: '#f0f2f5', 
          type: 'dashed' 
        } 
      }
    },
    series: [
      {
        name: '污染率',
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 8,
        data: contaminationRate,
        itemStyle: { color: '#FF7D00' },
        lineStyle: { width: 2.5, color: '#FF7D00' }
      },
      {
        name: '破损率',
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 8,
        data: crackRate,
        itemStyle: { color: '#F53F3F' },
        lineStyle: { width: 2.5, color: '#F53F3F' }
      },
      {
        name: '凸起率',
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 8,
        data: bulgeRate,
        itemStyle: { color: '#9333EA' },
        lineStyle: { width: 2.5, color: '#9333EA' }
      },
      {
        name: '缺失率',
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 8,
        data: deficiencyRate,
        itemStyle: { color: '#3B82F6' },
        lineStyle: { width: 2.5, color: '#3B82F6' }
      },
      {
        name: '突刺率',
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 8,
        data: stabRate,
        itemStyle: { color: '#EC4899' },
        lineStyle: { width: 2.5, color: '#EC4899' }
      }
    ]
  }

  // 使用 true 防止残余配置干扰
  myChart.setOption(option, true)
  
  // 主动触发一次 Resize 以适配最新宽度
  myChart.resize()
  console.log('✅ 图表渲染完成')
}

// 窗口缩放自适应
const resizeChart = debounce(() => {
  if (myChart) myChart.resize()
}, 300)

// 生命周期
onMounted(() => {
  console.log('📈 页面挂载完成')
  fetchLines()
  window.addEventListener('resize', resizeChart)
})

onUnmounted(() => {
  if (myChart) {
    myChart.dispose()
    myChart = null
  }
  window.removeEventListener('resize', resizeChart)
})
</script>

<style scoped>
/* 全局页面样式 */
.statistics-page {
  min-height: 100vh;
  padding: 20px;
  background-color: #f5f7fa;
  box-sizing: border-box;
}

/* 顶部栏优化 */
.top-bar-card {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border: none;
  border-radius: 12px;
  margin-bottom: 20px;
}
.top-bar-card :deep(.el-card__header) {
  border-bottom: none;
  padding: 18px 24px;
}
.top-bar-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 16px;
}
.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
}
.header-icon {
  font-size: 24px;
}
.top-bar-title {
  color: white;
  font-size: 18pt;
  font-weight: 600;
}
.top-bar-actions {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
}
.line-label {
  color: rgba(255, 255, 255, 0.9);
  font-size: 14pt;
}
.line-tag {
  margin-left: 8px;
  --el-tag-text-color: #fff;
  --el-tag-border-color: rgba(255, 255, 255, 0.3);
  --el-tag-bg-color: rgba(255, 255, 255, 0.2);
}

/* 核心指标卡片行 */
.stats-card-row {
  margin-bottom: 20px;
}
.stats-card {
  border-radius: 12px;
  border: none;
  transition: all 0.3s ease;
}
.stats-card:hover {
  transform: translateY(-4px);
}
.stats-card :deep(.el-card__body) {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 20px;
}
.stats-card-icon {
  width: 56px;
  height: 56px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  flex-shrink: 0;
}
.stats-card-content {
  flex: 1;
  min-width: 0;
}
.stats-label {
  margin: 0 0 6px 0;
  font-size: 14pt;
  color: #909399;
  font-weight: 500;
}
.stats-value {
  margin: 0;
  font-size: 26px;
  font-weight: 700;
  line-height: 1.2;
  word-break: break-all;
}

/* 图表卡片优化 */
.chart-card {
  border-radius: 12px;
  border: none;
}
.chart-card :deep(.el-card__header) {
  padding: 18px 24px;
  border-bottom: 1px solid #f0f2f5;
}
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
}
.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}
.card-title {
  font-size: 18pt;
  font-weight: 600;
  color: #303133;
}
.chart-tag {
  margin-left: 8px;
}
.rate-tag {
  --el-tag-text-color: #00B42A;
  --el-tag-border-color: #00B42A;
  --el-tag-bg-color: rgba(0, 180, 42, 0.1);
}

/* 图表容器 */
.chart-container {
  width: 100% !important;
  height: 500px !important;
  margin-top: 10px;
}

/* 加载&空状态 */
.chart-loading {
  height: 500px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
  color: #909399;
}
.chart-loading .el-icon {
  font-size: 32px;
  animation: rotating 2s linear infinite;
}
.chart-empty {
  height: 500px;
  display: flex;
  align-items: center;
  justify-content: center;
}

/* 旋转动画 */
@keyframes rotating {
  0% { transform: rotate(0deg); }
  100% { transform: rotate(360deg); }
}

/* 响应式适配 */
@media (max-width: 768px) {
  .statistics-page {
    padding: 12px;
  }
  .top-bar-content {
    flex-direction: column;
    align-items: flex-start;
    width: 100%;
  }
  .top-bar-actions {
    width: 100%;
    justify-content: space-between;
  }
  .stats-value {
    font-size: 22px;
  }
  .chart-container {
    height: 400px !important;
  }
}
</style>