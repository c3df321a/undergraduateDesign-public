<template>
  <div class="login-container">
    <el-card class="login-card">
      <h2 class="title">💊 药丸瑕疵检测系统</h2>
      <el-form :model="form" :rules="rules" ref="formRef" label-width="80px">
        <el-form-item label="账号" prop="username">
          <el-input v-model="form.username" placeholder="请输入账号" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="form.password" type="password" placeholder="请输入密码" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" block @click="login" :loading="loading">登录</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
// 引入独立的登录API
import { userLogin } from '../api/loginApi'

const router = useRouter()
const formRef = ref(null)
const loading = ref(false)
const form = ref({ username: '', password: '' })
const rules = ref({
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
})

// 登录逻辑
const login = () => {
  formRef.value.validate((valid) => {
    if (!valid) return

    loading.value = true
    userLogin(form.value)
      .then((res) => {

        const responseData = res?.data


        if (responseData?.code === 0) {

          

          let errorMsg = '账号或密码错误'
          
          
          if (responseData?.msg?.includes('锁定')) {
            errorMsg = '账号已被锁定，请联系管理员'
          }

          else if (responseData?.msg) {
            errorMsg = responseData.msg
          }

          ElMessage.error(errorMsg)
          return
        }

        if (responseData?.code === 1) {

          
          const userInfo = responseData?.data
          

          
          if (userInfo?.status === 0) {
            ElMessage.error('账号已被锁定，请联系管理员')
            return
          }

          
          ElMessage.success('登录成功')
          localStorage.setItem('userInfo', JSON.stringify(userInfo))
          localStorage.setItem('token', userInfo.token)
          router.push('/image-detection')
          return
        }


        
        ElMessage.error(responseData?.msg || '登录失败，请稍后重试')
      })
      .catch((err) => {

        
        console.error('=== 登录异常 ===', err)
        ElMessage.error('网络错误，请稍后重试')
      })
      .finally(() => {
        loading.value = false
      })
  })
}
</script>

<style scoped>
.login-container { height: 100vh; display: flex; align-items: center; justify-content: center; background-color: #f0f2f5; }
.login-card { width: 400px; padding: 30px; }
.title { text-align: center; margin-bottom: 30px; color: #409eff; font-size: 18pt; }
</style>