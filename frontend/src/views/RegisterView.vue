<template>
  <!-- 登录功能已取消
  <div class="register">
    <h2>注册</h2>
    <form @submit.prevent="handleRegister">
      <div class="form-group">
        <label for="username">用户名</label>
        <input 
          id="username"
          v-model="username"
          type="text"
          placeholder="请输入用户名"
          required
        />
      </div>

      <div class="form-group">
        <label for="email">邮箱</label>
        <input 
          id="email"
          v-model="email"
          type="email"
          placeholder="请输入邮箱"
          required
        />
      </div>
      
      <div class="form-group">
        <label for="password">密码</label>
        <input 
          id="password"
          v-model="password"
          type="password"
          placeholder="请输入密码（至少6位）"
          required
        />
      </div>

      <p v-if="error" class="error">{{ error }}</p>

      <button type="submit">注册</button>
    </form>
    
    <p class="link">
      已有账号？<router-link to="/login">立即登录</router-link>
    </p>
  </div>
  -->
  <div class="register"><h2>注册功能已取消</h2></div>
</template>

<script setup lang="ts">
// 登录功能已取消
</script>

<style scoped>
.register {
  max-width: 400px;
  margin: 50px auto;
  padding: 20px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  border-radius: 8px;
}

h2 {
  text-align: center;
  color: #35495e;
}

.form-group {
  margin-bottom: 15px;
}

label {
  display: block;
  margin-bottom: 5px;
  color: #666;
}

input {
  width: 100%;
  padding: 10px;
  border: 1px solid #ddd;
  border-radius: 4px;
  box-sizing: border-box;
}

button {
  width: 100%;
  padding: 12px;
  background-color: #42b883;
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 16px;
}

button:hover {
  background-color: #36996f;
}

.error {
  color: red;
  text-align: center;
}

.link {
  text-align: center;
  margin-top: 15px;
}

.link a {
  color: #42b883;
}
</style>
