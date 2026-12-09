<template>
  <el-container class="app-container" v-if="$route.path !== '/login'">
    <el-aside width="240px">
      <div class="logo">
        <h2>💊 药丸检测系统</h2>
      </div>
      <el-menu
        :default-active="activeMenu"
        router
        background-color="#545c64"
        text-color="#fff"
        active-text-color="#ffd04b"
      >
        <el-menu-item index="/image-detection">
          <el-icon><Picture /></el-icon>
          <span>图片检测</span>
        </el-menu-item>
        <el-menu-item index="/video-detection">
          <el-icon><VideoCamera /></el-icon>
          <span>视频流检测</span>
        </el-menu-item>
        <el-menu-item index="/llm-reserve">
          <el-icon><ChatDotRound /></el-icon>
          <span>大模型接口</span>
        </el-menu-item>
        <el-menu-item index="/user-manage">
          <el-icon><User /></el-icon>
          <span>用户管理</span>
        </el-menu-item>
        <el-menu-item index="/data-statistics">
          <el-icon><DataAnalysis /></el-icon>
          <span>数据统计</span>
        </el-menu-item>
        <el-menu-item index="/record-list">
          <el-icon><Document /></el-icon>
          <span>识别记录</span>
        </el-menu-item>
        <el-menu-item index="/inventory-manage">
          <el-icon><Goods /></el-icon>
          <span>库存管理</span>
        </el-menu-item>
        <el-menu-item @click="logout">
          <el-icon><SwitchButton /></el-icon>
          <span>退出登录</span>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header>
        <h3>{{ currentTitle }}</h3>
        <div style="margin-left: auto">
          <el-tag type="success">当前用户：{{ currentUser }}</el-tag>
        </div>
      </el-header>
      <el-main>
        <router-view />
      </el-main>
    </el-container>
  </el-container>
  <router-view v-else />
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Picture, VideoCamera, ChatDotRound, User, DataAnalysis, Document, Goods, SwitchButton } from '@element-plus/icons-vue'
// 【核心修复1】：改为引入 loginApi.js，路径用 ./api/loginApi
import { logout as logoutApi } from './api/loginApi'

const route = useRoute()
const router = useRouter()
const activeMenu = computed(() => route.path)
const currentTitle = computed(() => route.meta.title || '药丸检测系统')

// 从 localStorage 读取当前用户名
const currentUser = computed(() => {
  const userInfo = localStorage.getItem('userInfo')
  if (userInfo) {
    try {
      const parsed = JSON.parse(userInfo)
      return parsed.userName || parsed.username || 'admin'
    } catch (e) {
      return 'admin'
    }
  }
  return 'admin'
})

// 退出登录函数
const logout = async () => {
  try {
    // 1. 调用后端退出接口
    await logoutApi()
  } catch (error) {
    // 接口失败不影响退出，仅打印日志
    console.error('退出接口调用失败：', error)
  } finally {
    // 2. 清除本地存储
    localStorage.removeItem('userInfo')
    localStorage.removeItem('token')
    // 3. 提示成功
    ElMessage.success('退出登录成功')
    // 4. 跳转到登录页
    router.push('/login')
  }
}
</script>

<style scoped>
.app-container { height: 100vh; }
.el-aside { background-color: #545c64; color: #fff; }
.logo { padding: 20px; text-align: center; border-bottom: 1px solid #434a50; }
.logo h2 { margin: 0; font-size: 18pt; }
.el-header { background-color: #fff; border-bottom: 1px solid #e6e6e6; display: flex; align-items: center; padding: 0 20px; }
.el-header h3 { margin: 0; }
.el-main { background-color: #f0f2f5; padding: 20px; }
</style>

<style>
/* 全局 Element Plus 组件字体大小统一为正文 14pt */
.el-menu-item,
.el-menu-item span,
.el-table,
.el-table th,
.el-table td,
.el-table .cell,
.el-form-item__label,
.el-input__inner,
.el-input__wrapper,
.el-textarea__inner,
.el-button,
.el-button span,
.el-tag,
.el-pagination,
.el-pagination button,
.el-pagination span,
.el-dialog,
.el-dialog__body,
.el-select .el-input__inner,
.el-select-dropdown__item,
.el-radio__label,
.el-checkbox__label,
.el-dropdown-menu__item,
.el-statistic__head,
.el-statistic__number,
.el-empty__description,
.el-descriptions__label,
.el-descriptions__content,
.el-upload__text,
.el-upload__tip,
.el-tooltip__content,
.el-message,
.el-notification,
.el-result__title,
.el-result__subtitle,
.el-tabs__item,
.el-breadcrumb__item,
.el-alert,
.el-popconfirm,
.el-popover,
.el-step__title,
.el-step__description,
.el-collapse-item__header,
.el-collapse-item__content,
.el-card__body,
.el-overlay .el-message-box,
.el-overlay .el-dialog {
  font-size: 14pt !important;
}

/* 侧边栏菜单字号 */
.el-menu-item {
  font-size: 14pt !important;
}

/* 表格内容 */
.el-table {
  font-size: 14pt;
}
.el-table th,
.el-table td {
  font-size: 14pt;
}
.el-table th > .cell,
.el-table td > .cell {
  font-size: 14pt;
}

/* 表单 */
.el-form-item__label {
  font-size: 14pt;
}
.el-input__inner {
  font-size: 14pt;
}

/* 按钮 */
.el-button {
  font-size: 14pt;
}

/* 分页 */
.el-pagination {
  font-size: 14pt;
}

/* 弹窗 */
.el-dialog__body {
  font-size: 14pt;
}

/* 标签 */
.el-tag {
  font-size: 14pt;
}

/* 描述列表 */
.el-descriptions__label,
.el-descriptions__content {
  font-size: 14pt;
}
</style>