<template>
  <el-card>
    <div class="header">
      <el-button type="primary" @click="handleAdd">+ 新增库存</el-button>
      <el-input 
        v-model="searchForm.pillName" 
        placeholder="搜索药丸名称" 
        style="width: 250px; margin-left: 20px"
        @keyup.enter="getList"
      />
      <el-button type="default" style="margin-left: 10px" @click="getList">搜索</el-button>
    </div>

    <el-table 
      :data="tableData" 
      border 
      style="width: 100%; margin-top: 20px"
      v-loading="loading"
    >
      <el-table-column label="库存ID" prop="id" width="100" />
      <el-table-column label="药丸名称" prop="pillName" />
      <el-table-column label="库存数量" prop="stockNum" width="120" />
      <el-table-column label="状态" prop="status" width="100">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'danger'">
            {{ row.status === 1 ? '正常' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="备注" prop="remark" />
      <el-table-column label="操作" width="180">
        <template #default="{ row }">
          <el-button size="small" @click="handleEdit(row)">编辑</el-button>
          <el-button type="danger" size="small" @click="handleDelete(row.id)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div style="margin-top: 20px; text-align: right">
      <el-pagination
        v-model:current-page="pagination.page"
        v-model:page-size="pagination.pageSize"
        :page-sizes="[10, 20, 50]"
        :total="pagination.total"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="getList"
        @current-change="getList"
      />
    </div>

    <el-dialog 
      v-model="dialogVisible" 
      :title="isEdit ? '编辑库存' : '新增库存'" 
      width="500px" 
      @close="resetForm"
    >
      <el-form 
        :model="form" 
        label-width="80px"
        :rules="formRules"
        ref="formRef"
      >
        <el-form-item label="药丸名称" prop="pillName">
          <el-input v-model="form.pillName" placeholder="请输入药丸名称" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-select v-model="form.status" style="width: 100%">
            <el-option label="正常" :value="1" />
            <el-option label="停用" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" type="textarea" placeholder="请输入备注" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit">确认</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { invApi } from '@/api/invApi'

// 搜索
const searchForm = reactive({ pillName: '' })

// 分页
const pagination = reactive({ page: 1, pageSize: 10, total: 0 })

// 表格
const tableData = ref([])
const loading = ref(false)

// 弹窗
const dialogVisible = ref(false)
const isEdit = ref(false)
const formRef = ref(null)

// 表单
const form = reactive({
  id: 0,
  pillName: '',
  remark: '',
  status: 1
})

// 校验
const formRules = reactive({
  pillName: [{ required: true, message: '请输入药丸名称', trigger: 'blur' }]
})

// 重置
const resetForm = () => {
  console.log('【重置表单】执行 resetForm')
  form.id = 0
  form.pillName = ''
  form.remark = ''
  form.status = 1
  isEdit.value = false
  console.log('【重置表单】重置后的 form:', { ...form })
  console.log('【重置表单】重置后的 isEdit:', isEdit.value)
}

// 获取列表
const getList = async () => {
  try {
    loading.value = true
    const res = await invApi.getPage({
      pillName: searchForm.pillName,
      page: pagination.page,
      pageSize: pagination.pageSize
    })
    tableData.value = res.data.data.records || []
    pagination.total = res.data.data.total || 0
  } finally {
    loading.value = false
  }
}

// 新增
const handleAdd = () => {
  console.log('====================================')
  console.log('【点击新增】触发 handleAdd')
  resetForm()
  isEdit.value = false
  console.log('【点击新增】设置 isEdit =', isEdit.value)
  dialogVisible.value = true
  console.log('====================================')
}

// 编辑
const handleEdit = (row) => {
  console.log('====================================')
  console.log('【点击编辑】触发 handleEdit')
  console.log('【点击编辑】接收到的行数据 row:', row)
  resetForm()
  isEdit.value = true
  console.log('【点击编辑】设置 isEdit =', isEdit.value)
  
  // 赋值
  form.id = row.id
  form.pillName = row.pillName
  form.remark = row.remark
  form.status = row.status
  
  console.log('【点击编辑】赋值后的 form:', { ...form })
  dialogVisible.value = true
  console.log('====================================')
}

// 提交（真正修复点 + 全量打印）
const handleSubmit = async () => {
  console.log('====================================')
  console.log('【提交表单】触发 handleSubmit')
  console.log('【提交表单】当前 isEdit:', isEdit.value)
  console.log('【提交表单】当前 form (原始):', { ...form })
  console.log('【提交表单】form.pillName:', form.pillName)
  console.log('【提交表单】form.remark:', form.remark)
  console.log('【提交表单】form.status:', form.status)
  console.log('【提交表单】form.id:', form.id)

  // 表单校验
  console.log('【提交表单】开始表单校验...')
  await formRef.value.validate()
  console.log('【提交表单】表单校验通过')

  // 构造干净参数，确保后端 DTO 能收到
  const params = {
    pillName: form.pillName,
    remark: form.remark,
    status: form.status
  }

  // 编辑才传 id
  if (isEdit.value) {
    params.id = form.id
    console.log('【提交表单】是编辑状态，追加 id:', params.id)
  }

  console.log('【提交表单】最终构造的请求参数 params:', params)
  console.log('【提交表单】params 的 JSON 字符串:', JSON.stringify(params))
  console.log('====================================')

  try {
    if (isEdit.value) {
      console.log('【提交表单】>>> 调用 invApi.update 接口')
      await invApi.update(params)
      ElMessage.success('修改成功')
    } else {
      console.log('【提交表单】>>> 调用 invApi.insert 接口')
      await invApi.insert(params)
      ElMessage.success('新增成功')
    }
    console.log('【提交表单】接口调用成功，关闭弹窗并刷新列表')
    dialogVisible.value = false
    getList()
  } catch (e) {
    console.error('【提交表单】接口调用失败:', e)
  }
}

// 删除
const handleDelete = async (id) => {
  await ElMessageBox.confirm('确定删除?')
  await invApi.delete(id)
  ElMessage.success('删除成功')
  getList()
}

onMounted(() => getList())
</script>

<style scoped>
.header { display: flex; align-items: center; }
</style>