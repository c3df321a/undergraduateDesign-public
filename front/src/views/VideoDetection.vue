<template>
  <div class="camera-detection">
    <!-- 顶部模式切换 -->
    <el-card class="top-bar-card" style="margin-bottom: 20px">
      <div class="top-bar-content">
        <span class="top-bar-title">📷 药丸检测工作台</span>
        <div class="top-bar-actions">
          <el-radio-group v-model="mode" size="large">
            <el-radio-button value="camera">摄像头实时</el-radio-button>
            <el-radio-button value="upload">视频上传</el-radio-button>
          </el-radio-group>
        </div>
      </div>
    </el-card>

    <!-- ==================== 摄像头模式 ==================== -->
    <template v-if="mode === 'camera'">
      <!-- 产线选择 -->
      <el-card style="margin-bottom: 20px">
        <div style="display:flex;align-items:center;gap:15px">
          <span>选择产线：</span>
          <el-select v-model="selectedLine" placeholder="请选择产线" style="width:280px"
            :loading="lineLoading" @change="handleLineChange">
            <el-option v-for="item in lineOptions" :key="item.id"
              :label="`[ID:${item.id}] ${item.pillName}`" :value="item.pillName" />
          </el-select>
          <el-tag v-if="currentLineId" type="success">产线ID: {{ currentLineId }}</el-tag>
          <el-tag :type="isDetecting ? 'warning' : 'info'">{{ isDetecting ? '🔴 检测中' : '⚪ 未开始' }}</el-tag>
          <el-tag v-if="sentCount > 0" type="success">✅ 已上传: {{ sentCount }} 条</el-tag>
        </div>
      </el-card>

      <el-row :gutter="20">
        <el-col :span="16">
          <el-card>
            <template #header><span>📺 实时画面</span></template>
            <div class="video-container">
              <video ref="videoRef" style="display:none" autoplay muted playsinline />
              <canvas ref="canvasRef" style="width:100%;height:auto;background:#000;border-radius:8px" />
              <canvas ref="captureCanvasRef" style="display:none" />
            </div>
            <div class="button-group" style="margin-top:15px">
              <el-button type="primary" @click="startCamera" :disabled="isDetecting || !currentLineId">🎥 开启摄像头</el-button>
              <el-button type="success" @click="startDetection" :disabled="!isCameraOpen || isDetecting || !currentLineId" :loading="isConnecting">{{ isConnecting ? '连接中...' : '▶️ 开始检测' }}</el-button>
              <el-button @click="stopDetection" :disabled="!isDetecting">⏹️ 停止检测</el-button>
              <el-button type="danger" @click="stopCamera" :disabled="!isCameraOpen">📷 关闭摄像头</el-button>
            </div>
          </el-card>
        </el-col>
        <el-col :span="8">
          <el-card style="margin-bottom:20px">
            <template #header><span>📊 实时统计</span></template>
            <el-row :gutter="10">
              <el-col :span="12"><el-statistic title="当前帧检测数" :value="currentStats.totalCount" /></el-col>
              <el-col :span="12"><el-statistic title="当前帧瑕疵数" :value="currentStats.flawCount" /></el-col>
            </el-row>
            <el-row :gutter="10" style="margin-top:15px">
              <el-col :span="24"><el-statistic title="合格率" :value="currentStats.qualifiedRate" suffix="%" :precision="1" /></el-col>
            </el-row>
          </el-card>
          <el-card>
            <template #header><span>📋 检测结果</span></template>
            <div v-if="currentDetections.length > 0" class="detection-tags">
              <el-tag v-for="(det, i) in currentDetections" :key="i"
                :type="getClassTagType(det.class_name)" style="margin:0 8px 8px 0">
                {{ det.class_name }} ({{ (det.confidence * 100).toFixed(1) }}%)
              </el-tag>
            </div>
            <el-empty v-else description="暂无检测结果" :image-size="80" />
          </el-card>
        </el-col>
      </el-row>
    </template>

    <!-- ==================== 视频上传模式 ==================== -->
    <template v-if="mode === 'upload'">
      <el-row :gutter="20">
        <el-col :span="12">
          <el-card>
            <template #header><span>📹 上传视频</span></template>
            <el-upload
              ref="uploadRef"
              :auto-upload="false"
              :limit="1"
              accept="video/*"
              :on-change="handleVideoChange"
              :file-list="videoFileList"
              drag
            >
              <el-icon style="font-size:40px"><UploadFilled /></el-icon>
              <div style="margin-top:10px">拖拽或点击上传视频文件</div>
            </el-upload>

            <video v-if="videoUrl" ref="previewVideoRef" :src="videoUrl"
              controls style="width:100%;margin-top:15px;border-radius:8px;max-height:350px" />

            <div style="margin-top:15px">
              <el-select v-model="selectedLine" placeholder="请选择产线" style="width:220px"
                :loading="lineLoading" @change="handleLineChange">
                <el-option v-for="item in lineOptions" :key="item.id"
                  :label="`[ID:${item.id}] ${item.pillName}`" :value="item.pillName" />
              </el-select>
              <el-button type="primary" :loading="videoProcessing" :disabled="!videoFile || !currentLineId"
                @click="processVideo" style="margin-left:10px">
                {{ videoProcessing ? '检测中...' : '▶️ 开始检测' }}
              </el-button>
            </div>

            <el-progress v-if="videoProcessing" :percentage="videoProgress" style="margin-top:10px" />
          </el-card>
        </el-col>

        <el-col :span="12">
          <!-- 统计 -->
          <el-card style="margin-bottom:20px">
            <template #header><span>📊 检测统计</span></template>
            <el-row :gutter="10">
              <el-col :span="8"><el-statistic title="总药丸数" :value="videoPills.length" /></el-col>
              <el-col :span="8"><el-statistic title="合格数" :value="videoGoodCount" /></el-col>
              <el-col :span="8"><el-statistic title="瑕疵数" :value="videoPills.length - videoGoodCount" /></el-col>
            </el-row>
            <div style="margin-top:15px">
              <el-tag v-for="(cnt, cls) in videoClassCounts" :key="cls"
                :type="getClassTagType(cls)" style="margin:2px 4px">
                {{ cls }}: {{ cnt }}
              </el-tag>
            </div>
          </el-card>

          <!-- 结果列表 -->
          <el-card>
            <template #header>
              <span>📋 检出药丸列表</span>
              <el-tag v-if="videoInserted > 0" type="success" style="margin-left:10px">已入库: {{ videoInserted }}</el-tag>
            </template>
            <div style="max-height:500px;overflow-y:auto">
              <div v-for="(pill, i) in videoPills" :key="i"
                style="padding:10px 0;border-bottom:1px solid #eee">
                <div style="display:flex;align-items:flex-start;gap:10px">
                  <img v-if="pill.annotated_image" :src="pill.annotated_image"
                    style="width:160px;height:90px;object-fit:cover;border-radius:4px;cursor:pointer;border:1px solid #ddd"
                    @click="previewImage = pill.annotated_image; previewVisible = true" />
                  <div v-else style="width:160px;height:90px;background:#f5f5f5;border-radius:4px;display:flex;align-items:center;justify-content:center;color:#ccc;font-size:14pt">无图片</div>
                  <div style="flex:1;display:flex;align-items:center;justify-content:space-between">
                    <div>
                      <el-tag :type="getClassTagType(pill.class_name)" size="small">{{ pill.class_name }}</el-tag>
                      <span style="margin-left:8px;font-size:14pt;color:#606266">conf: {{ (pill.confidence * 100).toFixed(1) }}%</span>
                      <span style="margin-left:8px;font-size:14pt;color:#999">frame {{ pill.frame }}</span>
                    </div>
                    <div>
                      <el-tag v-if="pill._inserted" type="success" size="small">已入库</el-tag>
                      <el-tag v-else-if="pill._inserting" type="warning" size="small">OSS上传中...</el-tag>
                      <el-tag v-else type="info" size="small">等待入库</el-tag>
                    </div>
                  </div>
                </div>
              </div>
              <el-empty v-if="videoPills.length === 0" description="暂无检出" :image-size="60" />
            </div>

            <el-dialog v-model="previewVisible" title="检测截图" width="80%">
              <img :src="previewImage" style="width:100%;border-radius:8px" />
            </el-dialog>
          </el-card>
        </el-col>
      </el-row>
    </template>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { ElMessage } from 'element-plus'
import { UploadFilled } from '@element-plus/icons-vue'
import { getLineList, WS_CAMERA_URL } from '../api/videoApi'
import { uploadToOss, insertDetectRecord } from '../api/detection'

const PYTHON_URL = 'http://localhost:8888'

const base64ToFile = (base64Url, fileName) => {
  const arr = base64Url.split(',')
  const mime = arr[0]?.match(/:(.*?);/)?.[1] || 'image/jpeg'
  const bstr = atob(arr[1] || arr[0])
  const u8 = new Uint8Array(bstr.length)
  for (let i = 0; i < bstr.length; i++) u8[i] = bstr.charCodeAt(i)
  return new File([u8], fileName, { type: mime })
}

// ---- 共享 ----
const mode = ref('upload')
const lineOptions = ref([])
const lineLoading = ref(false)
const selectedLine = ref('')
const lineIdMap = ref({})
const currentLineId = ref(null)

const handleLineChange = (name) => {
  currentLineId.value = lineIdMap.value[name] || null
}

const fetchLines = async () => {
  lineLoading.value = true
  try {
    const res = await getLineList()
    let data = []
    if (Array.isArray(res)) data = res
    else if (Array.isArray(res.data)) data = res.data
    else if (res.data && Array.isArray(res.data.data)) data = res.data.data
    const filtered = data.filter(item => item.status !== 0 && item.status !== '0')
    lineOptions.value = filtered.map(item => {
      const id = item.id || item.lineId || item.line_id
      const name = item.pillName || item.lineName || item.line_name
      return { id, pillName: name, label: `[ID:${id}] ${name}`, value: name }
    })
    lineIdMap.value = {}
    filtered.forEach(item => {
      const id = item.id || item.lineId || item.line_id
      const name = item.pillName || item.lineName || item.line_name
      if (id && name) lineIdMap.value[name] = id
    })
    if (lineOptions.value.length > 0) {
      selectedLine.value = lineOptions.value[0].pillName
      handleLineChange(selectedLine.value)
    }
  } catch (e) {
    ElMessage.error('获取产线失败')
  } finally { lineLoading.value = false }
}

const getClassTagType = (name) => {
  const m = { good: 'success', contamination: 'warning', crack: 'danger', bulge: '', deficiency: 'info', stab: 'danger' }
  return m[name] || 'info'
}

const DetectStatusConstant = { IMAGE: 0, VIDEO: 1 }

// ---- 摄像头模式 ----
const videoRef = ref(null)
const canvasRef = ref(null)
const captureCanvasRef = ref(null)
const isCameraOpen = ref(false)
const isDetecting = ref(false)
const isConnecting = ref(false)
const sentCount = ref(0)
let ws = null, mediaStream = null, animationFrameId = null, canvasCtx = null, captureCtx = null, sendTimer = null
const currentDetections = ref([])
const targetTracker = ref({})

const currentStats = computed(() => {
  const total = currentDetections.value.length
  const flaw = currentDetections.value.filter(d => d.class_name !== 'good').length
  return { totalCount: total, flawCount: flaw, qualifiedRate: total === 0 ? 0 : ((total - flaw) / total * 100) }
})

const getBboxFromDetection = (det) => {
  if (det.bbox && Array.isArray(det.bbox) && det.bbox.length === 4) return det.bbox
  if (det.last_bbox && Array.isArray(det.last_bbox) && det.last_bbox.length === 4) return det.last_bbox
  return null
}

const uploadImageToOss = async (base64Url, fileName) => {
  if (!base64Url) return null
  try {
    const arr = base64Url.split(',')
    const mime = arr[0]?.match(/:(.*?);/)?.[1] || 'image/png'
    const bstr = atob(arr[1] || arr[0])
    const u8 = new Uint8Array(bstr.length)
    for (let i = 0; i < bstr.length; i++) u8[i] = bstr.charCodeAt(i)
    const file = new File([u8], fileName, { type: mime })
    const fd = new FormData(); fd.append('file', file)
    const r = await uploadToOss(fd)
    const url = r.data?.data || r.data
    return url?.startsWith('http') ? url : null
  } catch (e) { return null }
}

const getDetectResultByClass = (className) => {
  const m = { contamination: 0, crack: 1, good: 2, bulge: 3, deficiency: 4, stab: 5 }
  return m[className?.toLowerCase()] ?? 2
}

const sendDetectResultToJava = async (detectData, targetId) => {
  if (targetTracker.value[targetId]?.uploadStarted) return false
  if (targetTracker.value[targetId]) targetTracker.value[targetId].uploadStarted = true
  try {
    const ossUrl = await uploadImageToOss(detectData.annotatedImage, `cam_${targetId}_${Date.now()}.jpg`)
    const bbox = detectData.bbox || [0, 0, 0, 0]
    const dto = {
      lineId: currentLineId.value,
      detectType: DetectStatusConstant.VIDEO,
      fileUrl: ossUrl || '',
      bbox: bbox.join(','),
      qualifiedRate: detectData.confidence || 0,
      detectResult: getDetectResultByClass(detectData.className)
    }
    await insertDetectRecord(dto)
    if (targetTracker.value[targetId]) targetTracker.value[targetId].sent = true
    sentCount.value++
    return true
  } catch (e) { return false }
}

const startCamera = async () => {
  try {
    mediaStream = await navigator.mediaDevices.getUserMedia({ video: { width: 1280, height: 720 } })
    videoRef.value.srcObject = mediaStream
    await videoRef.value.play()
    canvasCtx = canvasRef.value.getContext('2d')
    captureCtx = captureCanvasRef.value.getContext('2d')
    canvasRef.value.width = captureCanvasRef.value.width = 1280
    canvasRef.value.height = captureCanvasRef.value.height = 720
    isCameraOpen.value = true; ElMessage.success('摄像头已开启')
    const render = () => {
      if (!isDetecting.value && canvasCtx && videoRef.value) canvasCtx.drawImage(videoRef.value, 0, 0, 1280, 720)
      if (isCameraOpen.value) animationFrameId = requestAnimationFrame(render)
    }; render()
  } catch (e) { ElMessage.error('摄像头开启失败') }
}

const startDetection = async () => {
  targetTracker.value = {}; sentCount.value = 0; isConnecting.value = true
  ws = new WebSocket(WS_CAMERA_URL)
  ws.onopen = () => { isDetecting.value = true; isConnecting.value = false; sendFrameToServer() }
  ws.onmessage = (e) => {
    const data = JSON.parse(e.data)
    if (data.status !== 'success') return
    currentDetections.value = data.detections || []
    const now = Date.now()
    const currentIds = new Set()
    currentDetections.value.forEach(det => {
      const bid = getBboxFromDetection(det)
      const tid = det.id ? `trk_${det.id}` : `trk_${det.class_name}_${JSON.stringify(bid?.map(c => Math.round(c / 10) * 10) || [])}`
      currentIds.add(tid)
      if (!targetTracker.value[tid]) targetTracker.value[tid] = { firstSeen: now, sent: false, uploadStarted: false }
      const dur = (now - targetTracker.value[tid].firstSeen) / 1000
      if (dur >= 2 && !targetTracker.value[tid].uploadStarted) {
        sendDetectResultToJava({ bbox: bid, confidence: det.confidence, className: det.class_name, annotatedImage: data.annotated_image }, tid)
      }
    })
    Object.keys(targetTracker.value).forEach(id => { if (!currentIds.has(id)) delete targetTracker.value[id] })
    if (data.annotated_image && canvasCtx) {
      const img = new Image(); img.onload = () => { if (isDetecting.value) canvasCtx.drawImage(img, 0, 0, 1280, 720) }
      img.src = data.annotated_image
    }
  }
  ws.onerror = () => { isConnecting.value = false; stopDetection() }
  ws.onclose = () => { isDetecting.value = false; isConnecting.value = false }
}

const sendFrameToServer = () => {
  if (!ws || ws.readyState !== WebSocket.OPEN || !isDetecting.value) return
  captureCtx.drawImage(videoRef.value, 0, 0, 1280, 720)
  ws.send(JSON.stringify({ image: captureCanvasRef.value.toDataURL('image/jpeg', 0.6) }))
  sendTimer = setTimeout(sendFrameToServer, 200)
}

const stopDetection = () => {
  clearTimeout(sendTimer)
  if (ws) { ws.close(); ws = null }
  isDetecting.value = false; currentDetections.value = []
  if (canvasCtx && videoRef.value && isCameraOpen.value) canvasCtx.drawImage(videoRef.value, 0, 0, 1280, 720)
}

const stopCamera = () => {
  stopDetection(); cancelAnimationFrame(animationFrameId)
  if (mediaStream) { mediaStream.getTracks().forEach(t => t.stop()); mediaStream = null }
  if (videoRef.value) videoRef.value.srcObject = null
  isCameraOpen.value = false
}

// ---- 视频上传模式 ----
const uploadRef = ref(null)
const previewVideoRef = ref(null)
const videoFile = ref(null)
const videoUrl = ref(null)
const videoFileList = ref([])
const videoProcessing = ref(false)
const videoProgress = ref(0)
const videoPills = ref([])
const videoInserted = ref(0)
const previewImage = ref('')
const previewVisible = ref(false)

const videoGoodCount = computed(() => videoPills.value.filter(p => p.class_name === 'good').length)
const videoClassCounts = computed(() => {
  const counts = {}
  videoPills.value.forEach(p => { counts[p.class_name] = (counts[p.class_name] || 0) + 1 })
  return counts
})

const handleVideoChange = (file) => {
  videoFile.value = file.raw
  videoUrl.value = URL.createObjectURL(file.raw)
}

const processVideo = () => {
  if (!videoFile.value) return
  videoProcessing.value = true; videoProgress.value = 0; videoPills.value = []; videoInserted.value = 0

  const fd = new FormData(); fd.append('file', videoFile.value)
  const xhr = new XMLHttpRequest()
  xhr.open('POST', `${PYTHON_URL}/detect_video`)
  let lastIndex = 0

  xhr.onreadystatechange = () => {
    if (xhr.readyState === 3 || xhr.readyState === 4) {
      const newText = xhr.responseText.substring(lastIndex)
      lastIndex = xhr.responseText.length
      const lines = newText.split('\n')
      for (const line of lines) {
        if (!line.startsWith('data: ')) continue
        try {
          const data = JSON.parse(line.slice(6))
          if (data.progress !== undefined) {
            videoProgress.value = data.progress
          }
        } catch (e) { /* partial JSON, ignore */ }
      }
    }
  }

  xhr.onload = async () => {
    // 解析最后一条完整结果
    const lines = xhr.responseText.split('\n')
    let result = null
    for (let i = lines.length - 1; i >= 0; i--) {
      if (lines[i].startsWith('data: ')) {
        try {
          const data = JSON.parse(lines[i].slice(6))
          if (data.status === 'success') { result = data; break }
        } catch (e) { /* skip */ }
      }
    }
    if (result) {
      videoProgress.value = 100
      videoPills.value = (result.pills || []).map(p => ({ ...p, _inserted: false, _inserting: false }))
      videoInserted.value = 0
      ElMessage.success(`检测完成：${videoPills.value.length} 个药丸，正在自动入库...`)
      for (let i = 0; i < videoPills.value.length; i++) {
        await autoInsertPill(i)
      }
    }
    videoProcessing.value = false
  }

  xhr.onerror = () => {
    ElMessage.error('视频检测失败: 网络错误')
    videoProcessing.value = false
  }

  xhr.send(fd)
}

const autoInsertPill = async (index) => {
  const pill = videoPills.value[index]
  if (!pill || pill._inserted || !currentLineId.value) return
  pill._inserting = true
  try {
    // 上传标注图到OSS
    let ossUrl = ''
    if (pill.annotated_image) {
      const file = base64ToFile(pill.annotated_image, `video_pill_${index}_${Date.now()}.jpg`)
      const fd = new FormData(); fd.append('file', file)
      const ossRes = await uploadToOss(fd)
      ossUrl = ossRes.data?.data || ossRes.data || ''
      if (typeof ossUrl !== 'string' || !ossUrl.startsWith('http')) ossUrl = ''
    }
    // 插入检测记录
    await insertDetectRecord({
      lineId: currentLineId.value,
      detectType: DetectStatusConstant.VIDEO,
      fileUrl: ossUrl,
      bbox: (pill.bbox || [0, 0, 0, 0]).join(','),
      qualifiedRate: pill.confidence,
      detectResult: getDetectResultByClass(pill.class_name)
    })
    pill._inserted = true; videoInserted.value++
  } catch (e) { console.error('入库失败:', e) }
  finally { pill._inserting = false }
}

onMounted(() => fetchLines())
onUnmounted(() => { if (isCameraOpen.value) stopCamera(); if (videoUrl.value) URL.revokeObjectURL(videoUrl.value) })
</script>

<style scoped>
.camera-detection { min-height: 100vh; padding: 20px; background-color: #f0f2f5; }
.top-bar-card { background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); border: none; }
.top-bar-content { display: flex; justify-content: space-between; align-items: center; }
.top-bar-title { color: white; font-size: 18pt; font-weight: 600; }
.video-container { border-radius: 8px; overflow: hidden; box-shadow: 0 2px 12px rgba(0,0,0,0.1); }
.button-group { display: flex; gap: 10px; flex-wrap: wrap; }
.detection-tags { margin-top: 10px; }
</style>
