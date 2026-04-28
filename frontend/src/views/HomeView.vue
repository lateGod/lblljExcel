<template>
  <div class="home">
    <h1>欢迎!</h1>
    <p>{{ message }}</p>
    <div class="actions">
      <router-link to="/excel-upload" class="btn-primary">Excel文件处理</router-link>
      <!-- 登录功能已取消 <button @click="logout">退出登录</button> -->
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
/* 登录功能已取消
import { authApi } from '../services/api'
import { useRouter } from 'vue-router'

const router = useRouter()
*/
const message = ref('')

onMounted(async () => {
  /* 登录功能已取消
  try {
    const response = await authApi.getHello()
    message.value = response.data.message
  } catch (error) {
    message.value = '加载失败'
  }
  */
  message.value = '欢迎使用Excel文件处理系统'
})

/* 登录功能已取消
const logout = () => {
  localStorage.removeItem('token')
  router.push('/login')
}
*/
</script>

<style scoped>
.home {
  max-width: 600px;
  margin: 50px auto;
  padding: 20px;
  text-align: center;
}

.actions {
  display: flex;
  gap: 15px;
  justify-content: center;
  margin-top: 20px;
  flex-wrap: wrap;
}

.btn-primary {
  display: inline-block;
  padding: 10px 20px;
  background-color: #42b883;
  color: white;
  text-decoration: none;
  border-radius: 4px;
  font-size: 16px;
  cursor: pointer;
  border: none;
}

.btn-primary:hover {
  background-color: #36996f;
}

button {
  padding: 10px 20px;
  background-color: #ff6b6b;
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 16px;
}

button:hover {
  background-color: #ee5a5a;
}
</style>
