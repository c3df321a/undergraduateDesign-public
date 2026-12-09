<template>
  <div class="image-detection">
    <!-- 顶部操作栏：产线选择 -->
    <el-card class="top-bar-card" style="margin-bottom: 20px">
      <div class="top-bar-content">
        <span class="top-bar-title">🏭 产线检测工作台</span>
        <div class="top-bar-actions">
          <span class="line-label">选择产线：</span>
          <el-select 
            v-model="selectedLine" 
            placeholder="请选择产线" 
            style="width: 280px"
            size="large"
            :loading="lineLoading"
            @change="handleLineChange"
          >
            <el-option 
              v-for="item in lineOptions" 
              :key="item.id" 
              :label="`[ID:${item.id}] ${item.pillName}`" 
              :value="item.pillName"
            />
          </el-select>
          <el-tag v-if="currentLineId" type="success" size="small" style="margin-left: 10px">
            产线ID: {{ currentLineId }}
          </el-tag>
        </div>
      </div>
    </el-card>

    <el-row :gutter="20">
      <!-- 左侧：上传区域 -->
      <el-col :span="12">
        <el-card>
          <template #header>
            <div class="card-header">
              <span>📷 图片上传</span>
              <el-tag v-if="selectedLine" type="info" size="small">
                当前：{{ selectedLine }}
              </el-tag>
            </div>
          </template>
          
          <el-upload
            class="upload-demo"
            drag
            action="#"
            :auto-upload="false"
            :on-change="handleFileChange"
            :show-file-list="false"
          >
            <el-icon class="el-icon--upload"><upload-filled /></el-icon>
            <div class="el-upload__text">
              将图片拖到此处，或<em>点击上传</em>
            </div>
            <template #tip>
              <div class="el-upload__tip">
                支持 jpg/png 格式，建议使用清晰的药丸图片
              </div>
            </template>
          </el-upload>

          <!-- 预览图片 -->
          <div v-if="imageUrl" class="preview-section">
            <h4>原图预览</h4>
            <el-image 
              :src="imageUrl" 
              style="width: 100%; height: auto; max-height: 350px" 
              fit="contain" 
              :preview-src-list="[imageUrl]"
            >
              <template #error>
                <div class="image-slot">原图加载失败</div>
              </template>
            </el-image>
          </div>

          <!-- 操作按钮 -->
          <div class="button-group">
            <el-button 
              type="primary" 
              size="large" 
              :loading="loading" 
              @click="startDetection"
              :disabled="!selectedFile || !selectedLine || !currentLineId"
            >
              {{ loading ? '检测中...' : '🔍 开始检测' }}
            </el-button>
            <el-button size="large" @click="resetCurrent" :disabled="!selectedFile">
              重置当前
            </el-button>
            <el-button size="large" type="danger" @click="resetAll" :disabled="allDetections.length === 0">
              清空所有结果
            </el-button>
          </div>
        </el-card>
      </el-col>

      <!-- 右侧：结果展示 -->
      <el-col :span="12">
        <el-card>
          <template #header>
            <div class="card-header">
              <span>📊 检测结果（累计）</span>
              <el-button 
                v-if="allDetections.length > 0" 
                type="success" 
                size="small"
                @click="callLLMAnalysis"
                :loading="llmLoading"
              >
                {{ llmLoading ? '分析中...' : '🤖 大模型分析' }}
              </el-button>
            </div>
          </template>

          <!-- 最新检测结果图 -->
          <div v-if="latestBatch?.annotatedImageUrl" class="annotated-image-section">
            <h4>最新检测结果图（{{ latestBatch.lineName }} - {{ formatTime(latestBatch.detectTime) }}）</h4>
            <el-image 
              :src="latestBatch.annotatedImageUrl" 
              style="width: 100%; height: auto; max-height: 350px" 
              fit="contain" 
              :preview-src-list="[latestBatch.annotatedImageUrl]"
            >
              <template #error>
                <div class="image-slot">
                  <p>检测结果图加载失败</p>
                  <p class="image-url-tip">尝试访问：{{ latestBatch.annotatedImageUrl }}</p>
                </div>
              </template>
            </el-image>
          </div>

          <!-- 全局统计信息 -->
          <div v-if="allDetections.length > 0" class="stats-section">
            <el-row :gutter="10">
              <el-col :span="8">
                <el-statistic title="总目标数（累计）" :value="totalStats.totalCount" />
              </el-col>
              <el-col :span="8">
                <el-statistic title="瑕疵数（累计）" :value="totalStats.flawCount" />
              </el-col>
              <el-col :span="8">
                <el-statistic 
                  title="总合格率" 
                  :value="totalQualifiedRate" 
                  suffix="%" 
                  :precision="1"
                />
              </el-col>
            </el-row>
          </div>

          <!-- 所有检测结果表格 -->
          <div v-if="allDetections.length > 0" class="result-table">
            <h4>所有检测结果列表</h4>
            <el-table :data="allDetections" style="width: 100%" border stripe height="400">
              <el-table-column type="index" label="序号" width="60" />
              <el-table-column prop="lineName" label="产线" width="120" />
              <el-table-column prop="class_name" label="类别" width="140">
                <template #default="{ row }">
                  <el-tag :type="getClassTagType(row.class_name)">
                    {{ row.class_name }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="confidence" label="置信度" width="120">
                <template #default="{ row }">
                  {{ (row.confidence * 100).toFixed(2) }}%
                </template>
              </el-table-column>
              <el-table-column prop="bbox" label="边界框坐标">
                <template #default="{ row }">
                  <span class="bbox-text">
                    [{{ row.bbox.join(', ') }}]
                  </span>
                </template>
              </el-table-column>
            </el-table>
          </div>

          <!-- 大模型分析报告 -->
          <div v-if="llmReport" class="llm-report">
            <el-divider content-position="left">🤖 大模型全局分析报告</el-divider
            ><el-card class="report-card" shadow="hover">
              <div class="report-content" v-html="formatReport(llmReport)"></div>
            </el-card>
          </div>

          <el-empty 
            v-if="allDetections.length === 0" 
            description="请先选择产线，再上传图片并点击检测" 
            image-size="100" 
          />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { UploadFilled } from '@element-plus/icons-vue'
import { detectImage, analyzeWithLLM, insertDetectRecord, uploadToOss } from '../api/detection'
import { invApi } from '../api/invApi'

// ---------------- 后端常量定义 ----------------
const DetectStatusConstant = {
  IMAGE: 0,
  VIDEO: 1
}

const DetectClassConstant = {
  CONTAMINATION: 0,
  CRACK: 1,
  GOOD: 2,
  BULGE: 3,       // 新增：凸起
  DEFICIENCY: 4,  // 缺失
  STAB: 5         // 突刺
}
// ----------------------------------------------------

// ---------------- 产线相关数据 ----------------
const lineOptions = ref([])
const lineLoading = ref(false)
const selectedLine = ref('')
const lineIdMap = ref({})
const currentLineId = ref(null)

const handleLineChange = (lineName) => {
  console.log('🔄 产线选择变化：', lineName)
  const foundId = lineIdMap.value[lineName]
  if (foundId) {
    currentLineId.value = foundId
    console.log('✅ 找到产线ID：', currentLineId.value)
    ElMessage.success(`已选择产线：${lineName} (ID: ${currentLineId.value})`)
  } else {
    currentLineId.value = null
    console.error('❌ 未找到产线ID！')
    ElMessage.error('未找到产线ID，请检查产线数据')
  }
}

const fetchLines = async () => {
  lineLoading.value = true
  try {
    console.log('🏭 开始调用 /inv/getAll 接口...')
    const res = await invApi.getAll()
    console.log('🏭 产线接口完整返回：', res)
    
    let lineData = []
    if (Array.isArray(res)) {
      lineData = res
    } else if (Array.isArray(res.data)) {
      lineData = res.data
    } else if (res.data && Array.isArray(res.data.data)) {
      lineData = res.data.data
    }
    
    if (lineData.length === 0) {
      ElMessage.warning('产线列表为空，请检查后端接口')
      return
    }

    // 【核心修复】正确过滤 status=0 的产线
    console.log('🏭 开始过滤，原始数据：', lineData)
    
    const filteredLineData = lineData.filter(item => {
      // 直接获取 status，不要用 ||，避免 0 被当成 falsy
      const status = item.status
      
      console.log(`  检查产线：${item.pillName}，status=${status}，类型=${typeof status}`)
      
      // 只有当 status 严格等于 0 或 '0' 时才过滤掉
      if (status === 0 || status === '0') {
        console.log(`  ❌ 过滤掉：${item.pillName} (status=${status})`)
        return false
      }
      
      console.log(`  ✅ 保留：${item.pillName} (status=${status})`)
      return true
    })
    
    console.log('🏭 原始产线数量：', lineData.length)
    console.log('🏭 过滤后产线数量：', filteredLineData.length)
    console.log('🏭 过滤后的产线数据：', filteredLineData)

    if (filteredLineData.length === 0) {
      ElMessage.warning('没有可用的产线（所有产线status=0）')
      return
    }

    lineOptions.value = filteredLineData.map(item => {
      const id = item.id || item.lineId || item.line_id
      const name = item.pillName || item.lineName || item.line_name
      return {
        id: id,
        pillName: name,
        label: `[ID:${id}] ${name}`,
        value: name
      }
    })
    
    lineIdMap.value = {}
    filteredLineData.forEach(item => {
      const id = item.id || item.lineId || item.line_id
      const name = item.pillName || item.lineName || item.line_name
      if (id && name) {
        lineIdMap.value[name] = id
        lineIdMap.value[name.trim()] = id
      }
    })
    
    console.log('🏭 最终产线ID映射：', lineIdMap.value)
    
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
// ----------------------------------------------------

// 基础变量
const selectedFile = ref(null)
const imageUrl = ref('')
const loading = ref(false)
const llmLoading = ref(false)
const llmReport = ref('')

// 全局数据存储
const batchIdCounter = ref(1)
const detectionBatches = ref([])
const allDetections = ref([])
const totalStats = ref({ totalCount: 0, flawCount: 0 })

// 最新批次
const latestBatch = computed(() => {
  return detectionBatches.value.length > 0 
    ? detectionBatches.value[detectionBatches.value.length - 1] 
    : null
})

// 总合格率（前端显示用）
const totalQualifiedRate = computed(() => {
  if (totalStats.value.totalCount === 0) return 0
  return ((totalStats.value.totalCount - totalStats.value.flawCount) / totalStats.value.totalCount * 100)
})

// 工具函数：格式化时间
const formatTime = (time) => {
  return new Date(time).toLocaleString('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

// 工具函数：Base64转File对象
const base64ToFile = (base64Url, fileName) => {
  try {
    let base64 = base64Url
    let mime = 'image/png'
    
    if (base64Url.startsWith('data:image')) {
      const arr = base64Url.split(',')
      mime = arr[0].match(/:(.*?);/)[1]
      base64 = arr[1]
    }
    
    const bstr = atob(base64)
    let n = bstr.length
    const u8arr = new Uint8Array(n)
    while (n--) {
      u8arr[n] = bstr.charCodeAt(n)
    }
    return new File([u8arr], fileName || `detect_${Date.now()}.png`, { type: mime })
  } catch (error) {
    console.error('❌ Base64转File失败：', error)
    return null
  }
}

// 工具函数：上传图片到OSS
const uploadImageToOss = async (base64Url, fileName) => {
  if (!base64Url) {
    console.warn('⚠️ 空的base64地址，跳过OSS上传')
    return null
  }

  try {
    const file = base64ToFile(base64Url, fileName)
    if (!file) return null

    const formData = new FormData()
    formData.append('file', file)
    const res = await uploadToOss(formData)
    
    console.log('✅ OSS接口完整返回：', res)
    const ossUrl = res.data?.data || res.data || res
    
    if (ossUrl && ossUrl.startsWith('http')) {
      return ossUrl
    } else {
      throw new Error('OSS返回的地址无效：' + ossUrl)
    }
  } catch (error) {
    console.error('❌ OSS上传失败：', error)
    ElMessage.error('图片上传至OSS失败，将使用Python地址：' + (error.message || '未知错误'))
    return null
  }
}

// 工具函数：根据类别名称获取detectResult值
const getDetectResultByClass = (className) => {
  const lowerClassName = className ? className.toLowerCase().trim() : ''
  if (lowerClassName === 'contamination') {
    return DetectClassConstant.CONTAMINATION
  } else if (lowerClassName === 'crack') {
    return DetectClassConstant.CRACK
  } else if (lowerClassName === 'good') {
    return DetectClassConstant.GOOD
  } else if (lowerClassName === 'bulge') {
    return DetectClassConstant.BULGE
  } else if (lowerClassName === 'deficiency') {
    return DetectClassConstant.DEFICIENCY
  } else if (lowerClassName === 'stab') {
    return DetectClassConstant.STAB
  }
  return DetectClassConstant.GOOD
}

// 处理文件选择
const handleFileChange = (file) => {
  const isImage = file.raw.type.includes('image/')
  if (!isImage) {
    ElMessage.error('仅支持上传 JPG/PNG 格式的图片！')
    return
  }
  selectedFile.value = file.raw
  const reader = new FileReader()
  reader.onload = (e) => {
    imageUrl.value = e.target.result
  }
  reader.readAsDataURL(file.raw)
}

// 检测完成后调用 /inv/inc 接口
const startDetection = async () => {
  if (!selectedLine.value) {
    ElMessage.warning('请先选择产线！')
    return
  }
  if (!currentLineId.value) {
    ElMessage.warning('产线ID无效，请重新选择产线！')
    return
  }
  if (!selectedFile.value) {
    ElMessage.warning('请先上传图片！')
    return
  }

  loading.value = true
  const formData = new FormData()
  formData.append('file', selectedFile.value)
  formData.append('lineName', selectedLine.value)

  try {
    // 1. 调用Python后端检测图片
    const response = await detectImage(formData)
    console.log('✅ Python检测完成：', response)

    if (response.data.status === 'success') {
      // 2. 处理前端显示用的图片地址
      let displayImageUrl = null
      const annotatedImage = response.data.annotated_image
      if (annotatedImage) {
        if (annotatedImage.startsWith('data:image')) {
          displayImageUrl = annotatedImage
        } else if (annotatedImage.startsWith('http')) {
          displayImageUrl = annotatedImage
        } else if (annotatedImage.startsWith('/')) {
          displayImageUrl = `http://localhost:8888${annotatedImage}`
        } else {
          displayImageUrl = `data:image/png;base64,${annotatedImage}`
        }
        console.log('✅ 前端显示用图片地址：', displayImageUrl)
      }

      // 3. 保存到前端历史记录
      const currentBatchId = batchIdCounter.value++
      const batchInfo = {
        batchId: currentBatchId,
        lineName: selectedLine.value,
        lineId: currentLineId.value,
        detectTime: new Date().getTime(),
        originalImageUrl: imageUrl.value,
        annotatedImageUrl: displayImageUrl,
        batchTotal: response.data.total_count,
        batchFlaw: response.data.flaw_count
      }
      detectionBatches.value.push(batchInfo)
      const detectionsWithBatch = response.data.detections.map(item => ({
        ...item,
        batchId: currentBatchId,
        lineName: selectedLine.value,
        lineId: currentLineId.value
      }))
      allDetections.value.push(...detectionsWithBatch)
      totalStats.value.totalCount += response.data.total_count
      totalStats.value.flawCount += response.data.flaw_count

      // 4. 上传图片到OSS
      let ossImageUrl = null
      if (displayImageUrl) {
        console.log('☁️ 开始上传图片到OSS...')
        ossImageUrl = await uploadImageToOss(displayImageUrl, `annotated_${Date.now()}.png`)
        console.log('✅ OSS上传完成，地址：', ossImageUrl)
      }

      // 5. 构造DetectDTO并插入检测记录
      const firstDetection = response.data.detections && response.data.detections.length > 0 
        ? response.data.detections[0] 
        : null
      
      // 根据class_name获取detectResult值
      const className = firstDetection ? firstDetection.class_name : 'good'
      const finalDetectResult = getDetectResultByClass(className)
      
      const finalQualifiedRate = firstDetection ? Number(firstDetection.confidence.toFixed(4)) : 0.0
      const bboxStr = firstDetection ? firstDetection.bbox.join(',') : ''
      const finalFileUrl = ossImageUrl || displayImageUrl

      const detectDTO = {
        id: 0,
        lineId: currentLineId.value,
        detectType: DetectStatusConstant.IMAGE,
        fileUrl: finalFileUrl,
        bbox: bboxStr,
        qualifiedRate: finalQualifiedRate,
        detectResult: finalDetectResult
      }

      console.log('☕ 准备插入的DetectDTO：', detectDTO)
      console.log('  - 检测类别(class_name)：', className)
      console.log('  - 映射后的detectResult：', finalDetectResult)

      try {
        const insertRes = await insertDetectRecord(detectDTO)
        console.log('✅ Java检测记录插入响应：', insertRes)

        const isInsertSuccess = insertRes.data?.code === 200
          || insertRes.data?.code === 1
          || insertRes.data?.success === true
          || insertRes.code === 200
          || insertRes.success === true

        if (isInsertSuccess) {
          console.log('✅ 检测记录插入成功')

          // 库存增加由后端 DetectServiceImpl.Insert() 自动处理，前端无需重复调用
          ElMessage.success(`检测完成！新增 ${response.data.total_count} 个目标，库存已自动更新`)
        } else {
          ElMessage.warning('检测完成，但插入失败：' + (insertRes.data?.msg || insertRes.msg || '未知错误'))
        }
      } catch (insertError) {
        console.error('❌ 插入Java后端失败：', insertError)
        ElMessage.error('检测完成，但插入失败：' + (insertError.response?.data?.msg || insertError.message))
      }

      // 7. 清空当前上传
      selectedFile.value = null
      imageUrl.value = ''
      llmReport.value = ''
    } else {
      ElMessage.error('检测失败：' + (response.data.msg || '未知错误'))
    }
  } catch (error) {
    console.error('❌ 检测请求出错：', error)
    ElMessage.error('检测失败：' + (error.response?.data?.msg || error.message || '网络错误'))
  } finally {
    loading.value = false
  }
}

// 大模型分析
const callLLMAnalysis = async () => {
  if (allDetections.value.length === 0) {
    ElMessage.warning('暂无检测结果可分析！')
    return
  }

  llmLoading.value = true
  try {
    const payload = {
      totalStats: totalStats.value,
      totalQualifiedRate: totalQualifiedRate.value,
      detectionBatches: detectionBatches.value,
      allDetections: allDetections.value
    }
    
    const response = await analyzeWithLLM(payload)
    if (response.data.status === 'success') {
      llmReport.value = response.data.report
      ElMessage.success('全局分析完成！')
    }
  } catch (error) {
    ElMessage.error('分析失败：' + (error.response?.data?.message || error.message))
  } finally {
    llmLoading.value = false
  }
}

// 重置当前
const resetCurrent = () => {
  selectedFile.value = null
  imageUrl.value = ''
  ElMessage.info('已重置当前上传状态！')
}

// 清空所有
const resetAll = () => {
  batchIdCounter.value = 1
  detectionBatches.value = []
  allDetections.value = []
  totalStats.value = { totalCount: 0, flawCount: 0 }
  llmReport.value = ''
  selectedFile.value = null
  imageUrl.value = ''
  ElMessage.info('已清空所有检测结果！')
}

// 获取类别标签类型
const getClassTagType = (className) => {
  const typeMap = {
    'good': 'success',
    'contamination': 'warning',
    'crack': 'danger'
  }
  return typeMap[className] || 'info'
}

// 格式化报告
const formatReport = (report) => {
  return report
    .replace(/\n/g, '<br>')
    .replace(/\*\*(.*?)\*\*/g, '<strong>$1</strong>')
}

// 页面加载
onMounted(() => {
  fetchLines()
})
</script>

<style scoped>
.image-detection {
  min-height: 100vh;
  padding: 20px;
  background-color: #f0f2f5;
}

.top-bar-card {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border: none;
}
.top-bar-card :deep(.el-card__header) {
  border-bottom: none;
  padding: 15px 20px;
}
.top-bar-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.top-bar-title {
  color: white;
  font-size: 18pt;
  font-weight: 600;
}
.top-bar-actions {
  display: flex;
  align-items: center;
}
.line-label {
  color: white;
  margin-right: 10px;
  font-size: 14pt;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-weight: 600;
}

.preview-section, .annotated-image-section {
  margin-top: 20px;
  border-top: 1px solid #eee;
  padding-top: 20px;
}
.preview-section h4, .annotated-image-section h4 {
  margin-bottom: 10px;
  color: #333;
}
.button-group {
  margin-top: 20px;
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}
.stats-section {
  margin-bottom: 20px;
  padding: 15px;
  background-color: #f5f7fa;
  border-radius: 8px;
}
.result-table {
  margin-top: 20px;
}
.result-table h4 {
  margin-bottom: 10px;
  color: #333;
}
.bbox-text {
  font-family: 'Courier New', Courier, monospace;
  font-size: 14pt;
  color: #666;
}
.llm-report {
  margin-top: 20px;
}
.report-card {
  background-color: #f9f9f9;
  padding: 15px;
}
.report-content {
  line-height: 1.8;
  font-size: 14pt;
  color: #333;
}
.upload-demo {
  padding: 30px;
  text-align: center;
  border: 2px dashed #d9d9d9;
  border-radius: 8px;
  transition: all 0.3s;
}
.upload-demo:hover {
  border-color: #409eff;
  background-color: #f0f9ff;
}
.image-slot {
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  width: 100%;
  height: 200px;
  background: #f5f7fa;
  color: #909399;
  font-size: 14pt;
}
.image-url-tip {
  margin-top: 5px;
  font-size: 14pt;
  color: #666;
  word-break: break-all;
}
</style>