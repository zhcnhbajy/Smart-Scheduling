<template>
  <view class="page">
    <view class="date-bar card">
      <view class="nav" @click="shift(-1)">‹</view>
      <view class="date-info" @click="pickDate">
        <view class="date-main">{{ date }}</view>
        <view class="sub">{{ date === today() ? '今天' : weekdayText }}</view>
      </view>
      <view class="nav" @click="shift(1)">›</view>
    </view>

    <view class="row gap mb">
      <view class="btn-ghost flex-1" @click="goCreate">+ 新建行程</view>
      <view class="btn-primary flex-1" @click="goPlan">AI 智能排程</view>
    </view>

    <view v-if="list.length === 0" class="card empty">当天暂无行程</view>

    <view v-for="item in list" :key="item.id" class="card schedule-card" @click="goEdit(item.id)">
      <view class="row-between">
        <view class="row gap-s">
          <view class="time-block">
            <text class="time">{{ formatClock(item.startTime) }}</text>
            <text class="time-sub">{{ formatClock(item.endTime) }}</text>
          </view>
          <view>
            <view class="schedule-title">{{ item.title }}</view>
            <view class="sub">{{ item.location || '未填写地点' }}</view>
          </view>
        </view>
        <view class="right-col">
          <text v-if="item.hardConstraint === 1" class="tag hard">硬约束</text>
          <text class="tag" :class="statusClass(item.status)">{{ statusText(item.status) }}</text>
        </view>
      </view>
      <view v-if="item.remark" class="remark">备注：{{ item.remark }}</view>
      <view v-if="item.remarkLocalOnly === 1" class="remark muted">敏感备注仅保存在本机</view>
    </view>

    <view class="card">
      <view class="title">快捷入口</view>
      <view class="quick-row">
        <view class="quick" @click="goPaste">粘贴好友行程链接</view>
        <view class="quick" @click="goGrant">好友忙闲</view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { scheduleApi } from '@/api/schedule'
import { requireLogin } from '@/utils/auth'
import { addDays, formatClock, today } from '@/utils/format'
import { SCHEDULE_STATUS_TEXT } from '@/utils/constants'

const date = ref(today())
const list = ref([])

const weekdayText = computed(() => {
  const d = new Date(`${date.value}T00:00:00`)
  return ['周日', '周一', '周二', '周三', '周四', '周五', '周六'][d.getDay()]
})

function statusText(status) {
  return SCHEDULE_STATUS_TEXT[status] || ''
}
function statusClass(status) {
  if (status === 2) return 'done'
  if (status === 3) return 'cancel'
  return ''
}

function shift(delta) {
  date.value = addDays(date.value, delta)
  load()
}

function pickDate() {
  uni.showActionSheet({
    itemList: ['今天', '明天', '后天'],
    success: (res) => {
      date.value = addDays(today(), res.tapIndex)
      load()
    }
  })
}

async function load() {
  if (!requireLogin()) return
  list.value = await scheduleApi.list({ startDate: date.value, endDate: date.value })
}

function goCreate() {
  uni.navigateTo({ url: `/pages/schedule/edit?date=${date.value}` })
}
function goEdit(id) {
  uni.navigateTo({ url: `/pages/schedule/edit?id=${id}` })
}
function goPlan() {
  uni.navigateTo({ url: `/pages/schedule/plan?date=${date.value}` })
}
function goPaste() {
  uni.navigateTo({ url: '/pages/share/paste' })
}
function goGrant() {
  uni.navigateTo({ url: '/pages/grant/busy' })
}

onShow(load)
</script>

<style scoped>
.date-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 20rpx 28rpx;
}
.nav {
  width: 70rpx;
  height: 70rpx;
  line-height: 66rpx;
  text-align: center;
  font-size: 40rpx;
  color: #2f6bff;
  background: #eaf0ff;
  border-radius: 50%;
}
.date-info {
  text-align: center;
}
.date-main {
  font-size: 34rpx;
  font-weight: 600;
}
.mb {
  margin-bottom: 24rpx;
}
.row.gap {
  gap: 16rpx;
}
.flex-1 {
  flex: 1;
}
.row.gap-s {
  gap: 20rpx;
}
.time-block {
  width: 110rpx;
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
}
.schedule-title {
  font-size: 30rpx;
  font-weight: 500;
}
.right-col {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 10rpx;
}
.tag.hard {
  background: #fff1e8;
  color: #f0a020;
}
.tag.done {
  background: #eaf9f3;
  color: #22b07d;
}
.tag.cancel {
  background: #f1f2f5;
  color: #9aa3b2;
}
.remark {
  margin-top: 18rpx;
  font-size: 26rpx;
  color: #6b7686;
  background: #f5f7fb;
  border-radius: 12rpx;
  padding: 14rpx 18rpx;
}
.quick-row {
  display: flex;
  gap: 16rpx;
  margin-top: 20rpx;
}
.quick {
  flex: 1;
  text-align: center;
  padding: 22rpx 0;
  border-radius: 14rpx;
  background: #f5f7fb;
  color: #2f6bff;
  font-size: 26rpx;
}
</style>
