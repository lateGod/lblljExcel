import { createRouter, createWebHistory } from 'vue-router'
import HomeView from '../views/HomeView.vue'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      name: 'home',
      component: HomeView,
      // 登录功能已取消 meta: { requiresAuth: true }
    },
    /* 登录功能已取消
    {
      path: '/login',
      name: 'login',
      component: () => import('../views/LoginView.vue')
    },
    {
      path: '/register',
      name: 'register',
      component: () => import('../views/RegisterView.vue')
    },
    */
    {
      path: '/excel-upload',
      name: 'excelUpload',
      component: () => import('../views/ExcelUploadView.vue')
      // 登录功能已取消 meta: { requiresAuth: true }
    }
  ]
})

/* 登录功能已取消
router.beforeEach((to, _from, next) => {
  const isAuthenticated = localStorage.getItem('token')
  if (to.meta.requiresAuth && !isAuthenticated) {
    next('/login')
  } else {
    next()
  }
})
*/

export default router
