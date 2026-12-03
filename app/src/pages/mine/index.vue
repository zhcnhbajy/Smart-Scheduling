<template>
  <view class="page">
    <view class="card profile">
      <view class="avatar">{{ (user.nickname || 'U').slice(0, 1) }}</view>
      <view class="profile-main">
        <view class="name">{{ user.nickname || '未设置昵称' }}</view>
        <view class="sub">{{ maskPhone(user.phone) }}</view>
      </view>
      <view class="tag">{{ user.role === 1 ? '管理员' : '普通用户' }}</view>
    </view>

    <view class="card">
      <view class="title">免打扰时段</view>
      <view class="muted mt-s">该时段内的提醒将挂起，时段结束后继续推送</view>
      <view class="row gap mt">
        <picker mode="time" :value="quietStart" @change="(e) => (quietStart = e.detail.value)">
          <view class="picker">{{ quietStart || '开始' }}</view>
        </picker>
        <text class="sub">至</text>
        <picker mode="time" :value="quietEnd" @change="(e) => (quietEnd = e.detail.value)">
          <view class="picker">{{ quietEnd || '结束' }}</view>
        </picker>
        <view class="mini-save" @click="saveQuiet">保存</view>
      </view>
    </view>

    <view class="card">
      <view class="row-between">
        <view>
          <view class="title">通知抓取监听</view>
          <view class="muted mt-s">读取通知栏生成待办（需无障碍权限）</view>
        </view>
        <switch :checked="listening" color="#2f6bff" @change="toggleListen" />
      </view>
      <view class="btn-ghost mt" @click="simulateNotice">模拟一条通知（调试）</view>
    </view>

    <view class="card menu">
      <view class="menu-item" @click="go('/pages/grant/index')">
        <text>授权管理</text>
        <text class="arrow">›</text>
      </view>
      <view class="menu-item" @click="go('/pages/share/create')">
        <text>分享我的行程</text>
        <text class="arrow">›</text>
      </view>
      <view class="menu-item" @click="go('/pages/todo/parse')">
        <text>AI 解析待办</text>
        <text class="arrow">›</text>
      </view>
    </view>

    <view class="logout" @click="logout">退出登录</view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { userApi } from '@/api/user'
import { clearAuth, getUser, setUser } from '@/utils/auth'
import { closeNotify } from '@/utils/socket'
import { useNotification } from '@/services/notification'

const user = ref(getUser() || {})
const quietStart = ref('23:00')
const quietEnd = ref('07:00')
const listening = ref(false)

function maskPhone(phone) {
  if (!phone || phone.length !== 11) return phone || ''
  return `${phone.slice(0, 3)}****${phone.slice(7)}`
}

async function load() {
  const profile = await userApi.me()
  user.value = profile
  setUser(profile)
  if (profile.quietStart) quietStart.value = String(profile.quietStart).slice(0, 5)
  if (profile.quietEnd) quietEnd.value = String(profile.quietEnd).slice(0, 5)
  listening.value = useNotification().isRunning()
}

async function saveQuiet() {
  const payload = {
    quietStart: `${quietStart.value}:00`,
    quietEnd: `${quietEnd.value}:00`
  }
  const updated = await userApi.update(payload)
  setUser(updated)
  uni.showToast({ title: '已保存', icon: 'success' })
}

function toggleListen(e) {
  const notification = useNotification()
  if (e.detail.value) {
    notification.start()
    listening.value = true
    uni.showToast({ title: '已开启监听', icon: 'none' })
  } else {
    notification.stop()
    listening.value = false
    uni.showToast({ title: '已关闭监听', icon: 'none' })
  }
}

function simulateNotice() {
  useNotification().simulate()
  uni.showToast({ title: '已模拟通知', icon: 'none' })
}

function go(url) {
  uni.navigateTo({ url })
}

async function logout() {
  const res = await uni.showModal({ title: '退出登录', content: '确定退出当前账号？' })
  if (!res.confirm) return
  await userApi.logout().catch(() => {})
  closeNotify()
  clearAuth()
  uni.reLaunch({ url: '/pages/login/index' })
}

onShow(load)
</script>

<style scoped>
.profile {
  display: flex;
  align-items: center;
}
.avatar {
  width: 100rpx;
  height: 100rpx;
  border-radius: 50%;
  background: #2f6bff;
  color: #ffffff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 38rpx;
  margin-right: 22rpx;
}
.profile-main {
  flex: 1;
}
.name {
  font-size: 34rpx;
  font-weight: 600;
}
.mt {
  margin-top: 20rpx;
}
.mt-s {
  margin-top: 8rpx;
}
.row.gap {
  gap: 16rpx;
}
.picker {
  height: 76rpx;
  line-height: 76rpx;
  background: #f5f7fb;
  border-radius: 14rpx;
  padding: 0 24rpx;
  font-size: 28rpx;
}
.mini-save {
  margin-left: auto;
  padding: 16rpx 32rpx;
  border-radius: 999rpx;
  background: #2f6bff;
  color: #ffffff;
  font-size: 26rpx;
}
.menu {
  padding: 0 28rpx;
}
.menu-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 30rpx 0;
  border-bottom: 1rpx solid #eef1f7;
  font-size: 28rpx;
}
.menu-item:last-child {
  border-bottom: none;
}
.arrow {
  color: #b6becd;
  font-size: 34rpx;
}
.logout {
  margin: 40rpx 0 60rpx;
  text-align: center;
  color: #f56c6c;
  background: #ffffff;
  border-radius: 20rpx;
  padding: 26rpx 0;
  font-size: 30rpx;
}
</style>
