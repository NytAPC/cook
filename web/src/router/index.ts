import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import AnalyzeView from '../views/AnalyzeView.vue'
import HomeView from '../views/HomeView.vue'
import IngredientsView from '../views/IngredientsView.vue'
import LoginView from '../views/LoginView.vue'
import RecipesView from '../views/RecipesView.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      component: LoginView,
      meta: {
        public: true,
        layout: 'blank',
      },
    },
    {
      path: '/',
      redirect: '/home',
    },
    {
      path: '/home',
      component: HomeView,
    },
    {
      path: '/ingredients',
      component: IngredientsView,
    },
    {
      path: '/ai/analyze',
      component: AnalyzeView,
    },
    {
      path: '/ai/recipes',
      component: RecipesView,
    },
  ],
})

router.beforeEach((to) => {
  const authStore = useAuthStore()
  const hasToken = Boolean(authStore.token)
  const isPublicRoute = to.meta.public === true

  if (hasToken && to.path === '/login') {
    return '/home'
  }

  if (isPublicRoute) {
    return true
  }
  if (!hasToken) {
    return {
      path: '/login',
      query: { redirect: to.fullPath },
    }
  }
  return true
})

export default router
