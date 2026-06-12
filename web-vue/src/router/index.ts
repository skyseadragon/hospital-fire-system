import { createRouter, createWebHistory } from 'vue-router'
import type { RouteRecordRaw } from 'vue-router'
import NProgress from 'nprogress'
import 'nprogress/nprogress.css'

// 路由配置
const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/index.vue'),
    meta: { title: '登录' },
  },
  {
    path: '/',
    name: 'Layout',
    component: () => import('@/components/Layout/index.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: '/dashboard',
        name: 'Dashboard',
        component: () => import('@/views/dashboard/index.vue'),
        meta: { title: '首页', icon: 'House' },
      },
      {
        path: '/monitor',
        name: 'Monitor',
        component: () => import('@/views/monitor/index.vue'),
        meta: { title: '实时监控', icon: 'VideoCamera' },
      },
      {
        path: '/camera',
        name: 'Camera',
        component: () => import('@/views/camera/index.vue'),
        meta: { title: '摄像头管理', icon: 'Camera' },
      },
      {
        path: '/fire',
        name: 'Fire',
        component: () => import('@/views/fire/index.vue'),
        meta: { title: '火灾事件', icon: 'Warning' },
      },
      {
        path: '/inspection',
        name: 'Inspection',
        component: () => import('@/views/inspection/index.vue'),
        meta: { title: '消防检查', icon: 'List' },
      },
      {
        path: '/feedback',
        name: 'Feedback',
        component: () => import('@/views/feedback/index.vue'),
        meta: { title: '用户反馈', icon: 'ChatDotRound' },
      },
      {
        path: '/user',
        name: 'User',
        component: () => import('@/views/user/index.vue'),
        meta: { title: '用户管理', icon: 'User', admin: true },
      },
      {
        path: '/log',
        name: 'Log',
        component: () => import('@/views/log/index.vue'),
        meta: { title: '系统日志', icon: 'Document', admin: true },
      },
      {
        path: '/statistics',
        name: 'Statistics',
        component: () => import('@/views/statistics/index.vue'),
        redirect: '/statistics/overview',
        meta: { title: '统计分析', icon: 'DataLine', admin: true },
        children: [
          {
            path: '/statistics/overview',
            name: 'StatisticsOverview',
            component: () => import('@/views/statistics/Overview.vue'),
            meta: { title: '统计概览', icon: 'DataAnalysis' },
          },
          {
            path: '/statistics/fire-event',
            name: 'FireEventStatistics',
            component: () => import('@/views/statistics/FireEvent.vue'),
            meta: { title: '火灾事件统计', icon: 'Warning' },
          },
          {
            path: '/statistics/device-status',
            name: 'DeviceStatusStatistics',
            component: () => import('@/views/statistics/DeviceStatus.vue'),
            meta: { title: '设备状态统计', icon: 'Monitor' },
          },
          {
            path: '/statistics/inspection',
            name: 'InspectionStatistics',
            component: () => import('@/views/statistics/Inspection.vue'),
            meta: { title: '消防检查统计', icon: 'List' },
          },
          {
            path: '/statistics/feedback',
            name: 'FeedbackStatistics',
            component: () => import('@/views/statistics/Feedback.vue'),
            meta: { title: '用户反馈统计', icon: 'ChatDotRound' },
          },
        ],
      },
    ],
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('@/views/error/404.vue'),
    meta: { title: '404' },
  },
]

// 创建路由实例
const router = createRouter({
  history: createWebHistory(),
  routes,
})

// 路由守卫
router.beforeEach((to, from, next) => {
  // 开启进度条
  NProgress.start()

  // 设置标题
  document.title = String(to.meta.title) + ' - ' + import.meta.env.VITE_APP_TITLE

  // 判断是否需要登录权限
  if (to.path !== '/login') {
    // 获取用户信息
    const userInfo = localStorage.getItem('userInfo')
    if (!userInfo) {
      next('/login')
      return
    }

    // 判断是否需要管理员权限
    if (to.meta.admin) {
      const user = JSON.parse(userInfo)
      if (user.role !== 1) {
        next('/dashboard')
        return
      }
    }
  }

  next()
})

// 路由后置守卫
router.afterEach(() => {
  // 关闭进度条
  NProgress.done()
})

export default router 