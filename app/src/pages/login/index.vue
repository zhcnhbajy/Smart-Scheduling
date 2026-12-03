<template>
  <view class="login">
    <view class="hero">
      <view class="logo">SS</view>
      <view class="hero-title">AI 智能行程协同</view>
      <view class="hero-sub">通知抓取 · 智能排程 · 好友协同</view>
    </view>

    <view class="form card">
      <view class="field">
        <text class="label">手机号</text>
        <input
          v-model="phone"
          class="input"
          type="number"
          maxlength="11"
          placeholder="请输入 11 位手机号"
        />
      </view>
      <view class="field">
        <text class="label">验证码</text>
        <view class="code-row">
          <input v-model="code" class="input flex-1" type="number" maxlength="6" placeholder="6 位验证码" />
          <view class="code-btn" :class="{ disabled: sending }" @click="sendCode">
            {{ sending ? '发送中' : '获取验证码' }}
          </view>
        </view>
      </view>

      <view v-if="devCode" class="dev-tip">
        演示模式验证码：<text class="dev-code">{{ devCode }}</text>（已自动填入）
      </view>

      <view class="btn-primary login-btn" @click="login">
        {{ loading ? '登录中...' : '登录 / 注册' }}
      </view>
      <view class="muted agree">未注册手机号将自动创建账号</view>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { authApi } from '@/api/auth'
import { setToken, setUser } from '@/utils/auth'
import { connectNotify } from '@/utils/socket'

const phone = ref('')
const code = ref('')
const sending = ref(false)
const loading = ref(false)
const devCode = ref('')

async function sendCode() {
  if (!/^1[3-9]\d{9}$/.test(phone.value)) {
    uni.showToast({ title: '请输入正确的手机号', icon: 'none' })
    return
  }
  sending.value = true
  try {
    const data = await authApi.sendCode(phone.value)
    if (data && data.devCode) {
      devCode.value = data.devCode
      code.value = data.devCode
    } else {
      uni.showToast({ title: '验证码已发送', icon: 'none' })
    }
  } finally {
    sending.value = false
  }
}

async function login() {
  if (!/^1[3-9]\d{9}$/.test(phone.value)) {
    uni.showToast({ title: '请输入正确的手机号', icon: 'none' })
    return
  }
  if (!code.value || code.value.length < 4) {
    uni.showToast({ title: '请输入验证码', icon: 'none' })
    return
  }
  loading.value = true
  try {
    const data = await authApi.login(phone.value, code.value)
    setToken(data.token)
    setUser(data.user)
    connectNotify()
    uni.reLaunch({ url: '/pages/index/index' })
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login {
  min-height: 100vh;
  background: linear-gradient(180deg, #2f6bff 0%, #5b87ff 38%, #f5f7fb 38%, #f5f7fb 100%);
  padding: 0 40rpx;
  box-sizing: border-box;
}
.hero {
  padding: 120rpx 0 60rpx;
  color: #ffffff;
}
.logo {
  width: 96rpx;
  height: 96rpx;
  border-radius: 28rpx;
  background: rgba(255, 255, 255, 0.22);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 40rpx;
  font-weight: 700;
  margin-bottom: 28rpx;
}
.hero-title {
  font-size: 48rpx;
  font-weight: 700;
  margin-bottom: 12rpx;
}
.hero-sub {
  font-size: 26rpx;
  opacity: 0.85;
}
.form {
  margin-top: 20rpx;
}
.field {
  margin-bottom: 28rpx;
}
.label {
  display: block;
  font-size: 26rpx;
  color: #6b7686;
  margin-bottom: 12rpx;
}
.input {
  height: 84rpx;
  background: #f5f7fb;
  border-radius: 14rpx;
  padding: 0 22rpx;
  font-size: 28rpx;
}
.code-row {
  display: flex;
  align-items: center;
}
.flex-1 {
  flex: 1;
}
.code-btn {
  width: 190rpx;
  height: 84rpx;
  line-height: 84rpx;
  text-align: center;
  margin-left: 16rpx;
  border-radius: 14rpx;
  background: #eaf0ff;
  color: #2f6bff;
  font-size: 26rpx;
}
.code-btn.disabled {
  opacity: 0.6;
}
.dev-tip {
  font-size: 24rpx;
  color: #22b07d;
  background: #eaf9f3;
  border-radius: 12rpx;
  padding: 16rpx 20rpx;
  margin-bottom: 24rpx;
}
.dev-code {
  font-weight: 700;
  letter-spacing: 4rpx;
}
.login-btn {
  margin-top: 12rpx;
}
.agree {
  text-align: center;
  margin-top: 24rpx;
}
</style>
