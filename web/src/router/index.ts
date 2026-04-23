import { createRouter, createWebHistory } from 'vue-router'
import DefaultLayout from '../layout/DefaultLayout.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      name: 'Login',
      component: () => import('../views/Login.vue')
    },
    {
      path: '/register',
      name: 'Register',
      component: () => import('../views/Register.vue')
    },
    {
      path: '/',
      component: DefaultLayout,
      children: [
        {
          path: '',
          name: 'Home',
          component: () => import('../views/Home.vue')
        },
        {
          path: 'training',
          name: 'Training',
          component: () => import('../views/Training.vue')
        },
        {
          path: 'course/:id',
          name: 'CourseDetail',
          component: () => import('../views/CourseDetail.vue')
        },
        {
          path: 'exam/:id',
          name: 'Exam',
          component: () => import('../views/Exam.vue')
        },
        {
          path: 'profile',
          name: 'Profile',
          component: () => import('../views/Profile.vue')
        },
        {
          path: 'admin',
          name: 'Admin',
          component: () => import('../views/Admin.vue')
        },
        {
          path: 'resources',
          name: 'Resources',
          component: () => import('../views/Resources.vue')
        },
        {
          path: 'analytics',
          name: 'Analytics',
          component: () => import('../views/Analytics.vue')
        }
      ]
    }
  ]
})

// Navigation guard
router.beforeEach((to, _from, next) => {
  const token = localStorage.getItem('bsptp-token')
  if (to.name !== 'Login' && to.name !== 'Register' && !token) {
    next({ name: 'Login' })
  } else {
    next()
  }
})

export default router
