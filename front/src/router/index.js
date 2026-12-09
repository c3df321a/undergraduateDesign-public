import { createRouter, createWebHistory } from 'vue-router'
import ImageDetection from '../views/ImageDetection.vue'
import VideoDetection from '../views/VideoDetection.vue'
import LLMReserve from '../views/LLMReserve.vue'
// 新增页面
import Login from '../views/Log_in.vue'
import UserManage from '../views/UserManage.vue'
import DataStatistics from '../views/DataStatistics.vue'
import RecordList from '../views/RecordList.vue'
import InventoryManage from '../views/InventoryManage.vue'

const routes = [
  { path: '/', redirect: '/login' },
  { path: '/login', name: 'Login', component: Login, meta: { title: '用户登录' } },
  { path: '/image-detection', name: 'ImageDetection', component: ImageDetection, meta: { title: '图片检测' } },
  { path: '/video-detection', name: 'VideoDetection', component: VideoDetection, meta: { title: '视频流检测' } },
  { path: '/llm-reserve', name: 'LLMReserve', component: LLMReserve, meta: { title: '大模型接口' } },
  { path: '/user-manage', name: 'UserManage', component: UserManage, meta: { title: '用户管理' } },
  { path: '/data-statistics', name: 'DataStatistics', component: DataStatistics, meta: { title: '数据统计' } },
  { path: '/record-list', name: 'RecordList', component: RecordList, meta: { title: '识别记录' } },
  { path: '/inventory-manage', name: 'InventoryManage', component: InventoryManage, meta: { title: '库存管理' } },
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('token')
  if (to.path !== '/login' && !token) {
    next('/login')
  } else {
    next()
  }
})

export default router