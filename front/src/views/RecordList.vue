<template>
  <el-card>
    <!-- 搜索区域 -->
    <div class="header">
      <span style="font-weight: 600; margin-right: 10px">按产线ID搜索：</span>
      <el-input 
        v-model="search" 
        placeholder="请输入产线ID（不输入则查询全部）" 
        style="width: 250px" 
        clearable
        @keyup.enter="getList"
      />
      <el-button type="default" style="margin-left: 10px" @click="getList">搜索</el-button>
      <el-button style="margin-left: 10px" @click="resetSearch">重置</el-button>
    </div>

    <!-- 检测结果表格 -->
    <el-table :data="tableData" border style="width: 100%; margin-top: 20px" v-loading="loading">
      <el-table-column label="检测时间" prop="createTime" width="180" sortable />
      <el-table-column label="产线ID" prop="lineId" width="100" sortable />
      <el-table-column label="用户ID" prop="userId" width="100" sortable />
      <el-table-column label="检测类型" prop="detectType" width="100">
        <template #default="{ row }">
          <el-tag :type="getDetectTypeTagType(row.detectType)">
            {{ getDetectTypeText(row.detectType) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="检测图片" prop="fileUrl" width="120">
        <template #default="{ row }">
          <el-image 
            v-if="row.fileUrl"
            :src="row.fileUrl" 
            style="width: 60px; height: 60px; cursor: pointer" 
            fit="cover"
            @click="previewImage(row.fileUrl)"
          >
            <template #error><div class="image-slot">加载失败</div></template>
          </el-image>
          <span v-else style="color: #999">无图片</span>
        </template>
      </el-table-column>
      <el-table-column label="置信度" prop="qualifiedRate" width="120" sortable>
        <template #default="{ row }">
          {{ (row.qualifiedRate * 100).toFixed(2) }}%
        </template>
      </el-table-column>
      <!-- 【核心修改】检测结果列：按照新规则显示 -->
      <el-table-column label="检测结果" prop="detectResult" width="120">
        <template #default="{ row }">
          <el-tag :type="getDetectResultTagType(row.detectResult)">
            {{ getDetectResultText(row.detectResult) }}
          </el-tag>
        </template>
      </el-table-column>
<!--       <el-table-column label="操作" width="120" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" size="small" link @click="viewDetail(row)">
            查看详情
          </el-button>
        </template>
      </el-table-column> -->
    </el-table>

    <!-- 分页组件 -->
    <el-pagination
      @size-change="handleSizeChange"
      @current-change="handleCurrentChange"
      :current-page="pageNum"
      :page-sizes="[5, 10, 20, 50]"
      :page-size="pageSize"
      layout="total, sizes, prev, pager, next, jumper"
      :total="total"
      style="margin-top: 20px; text-align: right"
    />

    <!-- 独立的图片预览组件 -->
    <el-image-viewer
      v-if="previewVisible"
      :url-list="[previewImageUrl]"
      :initial-index="0"
      @close="previewVisible = false"
    />
  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElImageViewer } from 'element-plus'
import { getDetectPage } from '../api/detectResultApi'


// 【核心修改1】检测结果映射常量：和检测工作台页面保持一致
const DetectClassConstant = {
  CONTAMINATION: 0,
  CRACK: 1,
  GOOD: 2,
  BULGE: 3,       // 新增：凸起
  DEFICIENCY: 4,  // 缺失
  STAB: 5         // 突刺
}

// ---------------- 响应式数据 ----------------
const search = ref('')
const loading = ref(false)
const pageNum = ref(1)
const pageSize = ref(10)
const total = ref(0)
const tableData = ref([])

// 图片预览相关变量
const previewVisible = ref(false)
const previewImageUrl = ref('')

// ---------------- 工具函数 ----------------

// 检测类型映射
const getDetectTypeText = (detectType) => {
  const typeMap = { 0: '图片检测', 1: '视频检测' }
  return typeMap[detectType] || '未知'
}
const getDetectTypeTagType = (detectType) => {
  const colorMap = { 0: 'primary', 1: 'success' }
  return colorMap[detectType] || 'info'
}

// 【核心修改2】检测结果文字映射：contamination=0, crack=1, good=2
const getDetectResultText = (detectResult) => {
  const resultMap = {
    [DetectClassConstant.CONTAMINATION]: '污染',
    [DetectClassConstant.CRACK]: '裂纹',
    [DetectClassConstant.GOOD]: '合格',
    [DetectClassConstant.BULGE]: '凸起',
    [DetectClassConstant.DEFICIENCY]: '缺失',
    [DetectClassConstant.STAB]: '突刺'
  }
  return resultMap[detectResult] || '未知'
}

// 【核心修改3】检测结果标签颜色映射：和检测工作台页面保持一致
const getDetectResultTagType = (detectResult) => {
  const colorMap = {
    [DetectClassConstant.GOOD]: 'success',
    [DetectClassConstant.CONTAMINATION]: 'warning',
    [DetectClassConstant.CRACK]: 'danger',
    [DetectClassConstant.BULGE]: '',
    [DetectClassConstant.DEFICIENCY]: 'info',
    [DetectClassConstant.STAB]: 'danger'
  }
  return colorMap[detectResult] || 'info'
}

// ---------------- 核心业务逻辑 ----------------

/**
 * 获取检测结果列表
 */
const getList = () => {
  loading.value = true
  const params = {
    page: pageNum.value,
    pageSize: pageSize.value,
    lineId: search.value
  }
  
  getDetectPage(params).then(res => {
    tableData.value = res.data.data.records
    total.value = res.data.data.total
  }).catch(() => {
    ElMessage.error('获取检测记录失败')
  }).finally(() => {
    loading.value = false
  })
}

/**
 * 点击图片预览
 */
const previewImage = (url) => {
  if (!url) {
    ElMessage.warning('图片地址无效')
    return
  }
  previewImageUrl.value = url
  previewVisible.value = true
}

/**
 * 重置搜索
 */
const resetSearch = () => {
  search.value = ''
  pageNum.value = 1
  getList()
}

/**
 * 查看详情
 */

/* const viewDetail = (row) => {
  console.log('查看详情：', row)
  ElMessage.info('查看详情：' + JSON.stringify(row, null, 2))
} */

// ---------------- 分页事件处理 ----------------
const handleSizeChange = (val) => {
  pageSize.value = val
  getList()
}
const handleCurrentChange = (val) => {
  pageNum.value = val
  getList()
}

// ---------------- 页面加载 ----------------
onMounted(() => {
  getList()
})
</script>

<style scoped>
.header { display: flex; align-items: center; }
.image-slot {
  display: flex;
  justify-content: center;
  align-items: center;
  width: 60px;
  height: 60px;
  background: #f5f7fa;
  color: #909399;
  font-size: 14pt;
  border-radius: 4px;
}
</style>