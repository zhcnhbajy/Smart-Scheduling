<template>
  <view class="page">
    <view class="header">
      <view>
        <view class="greeting">{{ greeting }}，{{ user.nickname || '同学' }}</view>
        <view class="sub">{{ todayLabel }}</view>
      </view>
      <view class="avatar">{{ (user.nickname || 'U').slice(0, 1) }}</view>
    </view>

    <view class="stats">
      <view class="stat-card">
        <view class="stat-value">{{ stats.todoCount }}</view>
        <view class="stat-label">待办</view>
      </view>
      <view class="stat-card">
        <view class="stat-value">{{ stats.scheduleCount }}</view>
        <view class="stat-label">今日行程</view>
      </view>
      <view class="stat-card">
        <view class="stat-value">{{ stats.busyMinute }}</view>
        <view class="stat-label">忙碌分钟</view>
      </view>
    </view>

    <view class="card">
      <view class="row-between">
        <text class="title">今日行程</text>
        <text class="link" @click="go('/pages/schedule/index')">全部</text>
      </view>
      <view v-if="schedules.length === 0" class="empty">今天还没有行程，试试 AI 排程</view>
      <view v-for="item in schedules" :key="item.id" class="schedule-item">
        <view class="time-bar">
          <text class="time">{{ formatClock(item.startTime) }}</text>
          <text class="time-sub">{{ formatClock(item.endTime) }}</text>
        </view>
        <view class="schedule-main">
          <view class="row-between">
            <text class="schedule-title">{{ item.title }}</text>
            <text v-if="item.hardConstraint === 1" class="tag hard">硬约束</text>
          </view>
          <text class="sub">{{ item.location || '未填写地点' }}</text>
        </view>
      </view>
    </view>

    <view class="card">
      <view class="title">快捷操作</view>
      <view class="quick-grid">
        <view class="quick-item" @click="go('/pages/todo/parse')">
          <view class="quick-icon">AI</view>
          <text>AI 解析通知</text>
        </view>
        <view class="quick-item" @click="go('/pages/schedule/plan')">
          <view class="quick-icon">排</view>
          <text>智能排程</text>
        </view>
        <view class="quick-item" @click="go('/pages/share/paste')">
          <view class="quick-icon">链</view>
          <text>粘贴行程链接</text>
        </view>
        <view class="quick-item" @click="go('/pages/todo/edit')">
          <view class="quick-icon">+</view>
          <text>新建待办</text>
        </view>
      </view>
    </view>

    <view class="card">
      <view class="row-between">
        <text class="title">待办速览</text>
        <text class="link" @click="go('/pages/todo/list')">全部</text>
      </view>
      <view v-if="todos.length === 0" class="empty">暂无待办</view>
      <view v-for="todo in todos" :key="todo.id" class="todo-row">
        <view class="dot" :class="priorityClass(todo.priority)"></view>
        <text class="todo-title">{{ todo.title }}</text>
        <text class="tag">{{ todo.tag || '未分类' }}</text>
      </view>
    </view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { todoApi } from '@/api/todo'
import { scheduleApi } from '@/api/schedule'
import { userApi } from '@/api/user'
import { getUser, requireLogin, setUser } from '@/utils/auth'
import { formatClock, today } from '@/utils/format'

const user = ref(getUser() || {})
const schedules = ref([])
const todos = ref([])
const stats = ref({ todoCount: 0, scheduleCount: 0, busyMinute: 0 })

const greeting = computed(() => {
  const hour = new Date().getHours()
  if (hour < 6) return '凌晨好'
  if (hour < 12) return '早上好'
  if (hour < 14) return '中午好'
  if (hour < 18) return '下午好'
  return '晚上好'
})

const todayLabel = computed(() => {
  const d = new Date()
  const week = ['日', '一', '二', '三', '四', '五', '六'][d.getDay()]
  return `${d.getFullYear()}年${d.getMonth() + 1}月${d.getDate()}日 星期${week}`
})

function priorityClass(priority) {
  if (priority === 3) return 'high'
  if (priority === 1) return 'low'
  return 'mid'
}

function go(url) {
  if (url.includes('/pages/todo/list') || url.includes('/pages/schedule/index')) {
    uni.switchTab({ url })
  } else {
    uni.navigateTo({ url })
  }
}

async function load() {
  if (!requireLogin()) return
  const date = today()
  const [list, todoPage, profile] = await Promise.all([
    scheduleApi.list({ startDate: date, endDate: date }),
    todoApi.page({ current: 1, size: 5, status: 0 }),
    userApi.me().catch(() => null)
  ])
  if (profile) {
    user.value = profile
    setUser(profile)
  }
  schedules.value = list || []
  todos.value = (todoPage && todoPage.records) || []
  let busyMinute = 0
  schedules.value.forEach((s) => {
    if (s.startTime && s.endTime) {
      busyMinute += Math.max(0, (new Date(s.endTime) - new Date(s.startTime)) / 60000)
    }
  })
  stats.value = {
    todoCount: (todoPage && todoPage.total) || 0,
    scheduleCount: schedules.value.length,
    busyMinute: Math.round(busyMinute)
  }
}

onShow(load)
</script>

<style scoped>
.header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16rpx 8rpx 28rpx;
}
.greeting {
  font-size: 40rpx;
  font-weight: 700;
}
.avatar {
  width: 84rpx;
  height: 84rpx;
  border-radius: 50%;
  background: #2f6bff;
  color: #fff;
  font-size: 32rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}
.stats {
  display: flex;
  gap: 18rpx;
  margin-bottom: 24rpx;
}
.stat-card {
  flex: 1;
  background: #ffffff;
  border-radius: 20rpx;
  padding: 26rpx 0;
  text-align: center;
  box-shadow: 0 4rpx 18rpx rgba(31, 39, 51, 0.05);
}
.stat-value {
  font-size: 44rpx;
  font-weight: 700;
  color: #2f6bff;
}
.stat-label {
  font-size: 24rpx;
  color: #6b7686;
  margin-top: 6rpx;
}
.link {
  color: #2f6bff;
  font-size: 26rpx;
}
.schedule-item {
  display: flex;
  padding: 22rpx 0;
  border-bottom: 1rpx solid #eef1f7;
}
.schedule-item:last-child {
  border-bottom: none;
}
.time-bar {
  width: 120rpx;
  display: flex;
  flex-direction: column;
}
.time {
  font-size: 30rpx;
  font-weight: 600;
}
.time-sub {
  font-size: 22rpx;
  color: #9aa3b2;
  margin-top: 4rpx;
}
.schedule-main {
  flex: 1;
}
.schedule-title {
  font-size: 30rpx;
  font-weight: 500;
}
.tag.hard {
  background: #fff1e8;
  color: #f0a020;
}
.quick-grid {
  display: flex;
  flex-wrap: wrap;
  margin-top: 22rpx;
}
.quick-item {
  width: 25%;
  display: flex;
  flex-direction: column;
  align-items: center;
  font-size: 24rpx;
  color: #1f2733;
}
.quick-icon {
  width: 84rpx;
  height: 84rpx;
  border-radius: 22rpx;
  background: #eaf0ff;
  color: #2f6bff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 30rpx;
  font-weight: 600;
  margin-bottom: 12rpx;
}
.todo-row {
  display: flex;
  align-items: center;
  padding: 20rpx 0;
  border-bottom: 1rpx solid #eef1f7;
}
.todo-row:last-child {
  border-bottom: none;
}
.dot {
  width: 14rpx;
  height: 14rpx;
  border-radius: 50%;
  margin-right: 16rpx;
  background: #f0a020;
}
.dot.high {
  background: #f56c6c;
}
.dot.low {
  background: #22b07d;
}
.todo-title {
  flex: 1;
  font-size: 28rpx;
}
</style>
