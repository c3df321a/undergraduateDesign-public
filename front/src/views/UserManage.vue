<template>
  <el-card>
    <!-- 顶部操作栏 -->
    <div class="header">
      <el-button type="primary" @click="openAddUser">+ 新增用户</el-button>
      <el-input v-model="search" placeholder="搜索用户名" style="width: 250px; margin-left: 20px" @keyup.enter="getUserList" />
      <el-button type="default" style="margin-left: 10px" @click="getUserList">搜索</el-button>
    </div>

    <!-- 用户列表表格 -->
    <el-table :data="tableData" border style="width: 100%; margin-top: 20px" v-loading="loading">
      <el-table-column label="ID" prop="id" width="80" />
      <el-table-column label="用户名" prop="username" />
      <el-table-column label="角色" prop="role" width="120">
        <template #default="{row}">
          <el-tag :type="row.role === 'admin' ? 'danger' : 'success'">
            {{ row.role === 'admin' ? '管理员' : '普通用户' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" prop="status" width="100">
        <template #default="{row}">
          <el-switch 
            v-model="row.status" 
            :active-value="1" 
            :inactive-value="0" 
            @change="changeStatus(row)" 
          />
        </template>
      </el-table-column>
      <el-table-column label="操作" width="100">
        <template #default="{row}">
          <el-button type="primary" size="small" @click="openEditUser(row)">编辑</el-button>
        </template>
      </el-table-column>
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

    <!-- 新增/编辑弹窗 -->
    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑用户' : '新增用户'">
      <el-form :model="form" label-width="80px" ref="formRef" :rules="formRules">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" :disabled="isEdit" placeholder="请输入用户名" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input 
            v-model="form.password" 
            type="password" 
            :placeholder="isEdit ? '不修改则留空' : '请输入密码'" 
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveUser" :loading="btnLoading">确认</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { ElMessage } from 'element-plus'
// 引入用户管理API（删除了 deleteUser）
import { 
  getUserPage, 
  addUser, 
  updateUser, 
  changeUserStatus, 
  getUserById 
} from '../api/userApi'

// 响应式数据定义
const search = ref('')
const dialogVisible = ref(false)
const loading = ref(false)
const btnLoading = ref(false)
const formRef = ref(null)
const isEdit = ref(false)
const pageNum = ref(1)
const pageSize = ref(10)
const total = ref(0)
const tableData = ref([])

// 表单数据（删除了 role 字段）
const form = reactive({ 
  id: '', 
  username: '', 
  password: '',
  status: 1 
})

// 动态表单校验规则（删除了 role 校验）
const formRules = computed(() => {
  const baseRules = {
    username: [{ required: true, message: '请输入用户名', trigger: 'blur' }]
  }
  
  // 新增时密码必填且长度校验
  if (!isEdit.value) {
    baseRules.password = [
      { required: true, message: '请输入密码', trigger: 'blur' },
      { min: 6, message: '密码长度不能少于6位', trigger: 'blur' }
    ]
  } else {
    // 编辑时密码可选，但填写了就需要长度校验
    baseRules.password = [
      { min: 6, message: '密码长度不能少于6位', trigger: 'blur' }
    ]
  }
  return baseRules
})

// 页面加载时获取用户列表
onMounted(() => {
  getUserList()
})

// ------------------------------
// 核心业务逻辑
// ------------------------------

/**
 * 1. 获取用户分页列表
 */
const getUserList = () => {
  loading.value = true
  const params = {
    page: pageNum.value,
    pageSize: pageSize.value,
    username: search.value
  }
  getUserPage(params).then(res => {
    console.log('后端返回完整数据：', res)
    tableData.value = res.data.data.records
    total.value = res.data.data.total
  }).catch(() => {
    ElMessage.error('获取用户列表失败')
  }).finally(() => {
    loading.value = false
  })
}

/**
 * 2. 打开新增用户弹窗
 */
const openAddUser = () => {
  isEdit.value = false
  // 重置表单（删除了 role）
  Object.assign(form, {
    id: '',
    username: '',
    password: '',
    status: 1
  })
  dialogVisible.value = true
  // 重置表单校验
  formRef.value?.resetFields()
}

/**
 * 3. 打开编辑用户弹窗
 */
const openEditUser = async (row) => {
  isEdit.value = true
  try {
    loading.value = true
    const res = await getUserById(row.id)
    console.log('编辑回显数据：', res)
    // 编辑回显（删除了 role）
    Object.assign(form, {
      id: res.data.id,
      username: res.data.username,
      status: Number(res.data.status),
      password: ''
    })
    dialogVisible.value = true
  } catch (error) {
    ElMessage.error('获取用户详情失败')
  } finally {
    loading.value = false
  }
}

/**
 * 4. 保存用户（新增/编辑）
 */
const saveUser = () => {
  formRef.value.validate(valid => {
    if (valid) {
      btnLoading.value = true
      if (!isEdit.value) {
        // 新增用户
        addUser(form).then(() => {
          ElMessage.success('新增用户成功')
          dialogVisible.value = false
          getUserList()
        }).catch(()=>{
          ElMessage.error('新增用户失败')
        }).finally(() => btnLoading.value = false)
      } else {
        // 编辑用户
        updateUser(form).then(() => {
          ElMessage.success('修改用户成功')
          dialogVisible.value = false
          getUserList()
        }).catch(()=>{
          ElMessage.error('修改用户失败')
        }).finally(() => btnLoading.value = false)
      }
    }
  })
}

/**
 * 5. 修改用户状态
 */
const changeStatus = (row) => {
  changeUserStatus(row.status, row.id).then(() => {
    ElMessage.success('状态修改成功')
  }).catch(() => {
    // 失败时回滚状态
    row.status = row.status === 1 ? 0 : 1
    ElMessage.error('状态修改失败')
  })
}

// 分页事件处理
const handleSizeChange = (val) => {
  pageSize.value = val
  getUserList()
}
const handleCurrentChange = (val) => {
  pageNum.value = val
  getUserList()
}
</script>

<style scoped>
.header { display: flex; align-items: center; }
</style>