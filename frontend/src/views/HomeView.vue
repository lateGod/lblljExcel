<template>
  <div class="home-container">
    <div class="bg-decoration bg-circle-1"></div>
    <div class="bg-decoration bg-circle-2"></div>
    <div class="bg-decoration bg-circle-3"></div>

    <div class="content-card">
      <h1>biubiu</h1>
      <p class="subtitle">{{ message }}</p>
      <div class="actions">
        <router-link to="/excel-upload" class="btn-primary">Excel文件处理</router-link>
        <!-- 登录功能已取消 <button @click="logout">退出登录</button> -->
      </div>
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
  message.value = '欢迎使用gejy为产品经理的Excel文件处理系统，有需要变动请随时联系gejy！电话：13277729576'
})

/* 登录功能已取消
const logout = () => {
  localStorage.removeItem('token')
  router.push('/login')
}
*/
</script>

<style scoped>
.home-container {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
  overflow: hidden;
  background: linear-gradient(135deg, #e0f7fa 0%, #e8f5e9 40%, #f3e5f5 100%);
}

/* 背景装饰圆形 */
.bg-decoration {
  position: absolute;
  border-radius: 50%;
  filter: blur(80px);
  opacity: 0.55;
  pointer-events: none;
}

.bg-circle-1 {
  width: 400px;
  height: 400px;
  background: radial-gradient(circle, #81d4fa 0%, transparent 70%);
  top: -100px;
  left: -100px;
}

.bg-circle-2 {
  width: 350px;
  height: 350px;
  background: radial-gradient(circle, #a5d6a7 0%, transparent 70%);
  bottom: -80px;
  right: -80px;
}

.bg-circle-3 {
  width: 300px;
  height: 300px;
  background: radial-gradient(circle, #ce93d8 0%, transparent 70%);
  top: 40%;
  right: 10%;
}

/* 内容卡片 */
.content-card {
  position: relative;
  z-index: 1;
  background: rgba(255, 255, 255, 0.72);
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
  padding: 60px 50px;
  border-radius: 24px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.08);
  max-width: 580px;
  width: 90%;
  text-align: center;
  border: 1px solid rgba(255, 255, 255, 0.5);
  animation: fadeInUp 0.8s ease-out;
}

@keyframes fadeInUp {
  from {
    opacity: 0;
    transform: translateY(30px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.content-card h1 {
  font-size: 2.8rem;
  color: #2c3e50;
  margin: 0 0 20px 0;
  font-weight: 700;
  letter-spacing: 2px;
}

.subtitle {
  font-size: 1.15rem;
  color: #555;
  line-height: 1.8;
  margin: 0 0 35px 0;
}

.actions {
  display: flex;
  gap: 15px;
  justify-content: center;
  margin-top: 10px;
  flex-wrap: wrap;
}

.btn-primary {
  display: inline-block;
  padding: 14px 36px;
  background: linear-gradient(135deg, #42b883 0%, #36996f 100%);
  color: white;
  text-decoration: none;
  border-radius: 50px;
  font-size: 1.05rem;
  font-weight: 600;
  cursor: pointer;
  border: none;
  box-shadow: 0 4px 15px rgba(66, 184, 131, 0.35);
  transition: all 0.3s ease;
}

.btn-primary:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(66, 184, 131, 0.45);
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
