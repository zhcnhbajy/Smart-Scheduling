<template>
  <view class="page">
    <view class="card">
      <view class="field">
        <text class="label">标题 *</text>
        <input v-model="form.title" class="input" placeholder="例如：项目组周会" maxlength="60" />
      </view>

      <view class="field">
        <text class="label">地点</text>
        <input v-model="form.location" class="input" placeholder="例如：行政楼 302" />
      </view>

      <view class="field">
        <text class="label">开始时间 *</text>
        <view class="row gap">
          <picker mode="date" :value="dateValue" @change="(e) => (dateValue = e.detail.value)">
            <view class="picker">{{ dateValue }}</view>
          </picker>
          <picker mode="time" :value="startClock" @change="(e) => (startClock = e.detail.value)">
            <view class="picker">{{ startClock }}</view>
          </picker>
        </view>
      </view>

      <view class="field">
        <text class="label">结束时间 *</text>
        <view class="row gap">
          <picker mode="time" :value="endClock" @change="(e) => (endClock = e.detail.value)">
            <view class="picker">{{ endClock }}</view>
          </picker>
        </view>
      </view>

      <view class="field switch-row">
        <view>
          <view class="label-inline">硬约束（不可被 AI 调整）</view>
          <view class="muted">固定课程、会议等，排程时会被锁死</view>
        </view>
        <switch :checked="form.hardConstraint === 1" color="#2f6bff" @change="(e) => (form.hardConstraint = e.detail.value ? 1 : 0)" />
      </view>

      <view class="field">
        <text class="label">提前提醒</text>
        <picker :range="remindOptions" :value="remindIndex" @change="onRemindChange">
          <view class="picker full">{{ remindOptions[remindIndex] }}</view>
        </picker>
      </view>

      <view class="field">
        <text class="label">备注</text>
        <textarea v-model="form.remark" class="textarea" placeholder="非敏感备注会同步到云端" maxlength="300" />
      </view>

      <view class="field switch-row">
        <view>
          <view class="label-inline">敏感备注仅存本机</view>
          <view class="muted">开启后备注不上传云端，仅保存在本机</view>
        </view>
        <switch :checked="form.remarkLocalOnly === 1" color="#2f6bff" @change="onLocalOnlyChange" />
      </view>

      <view class="btn-primary" @click="save">{{ id ? '保存修改' : '创建行程' }}</view>
    </view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { scheduleApi } from '@/api/schedule'
import { today } from '@/utils/format'

const id = ref(null)
const dateValue = ref(today())
const startClock = ref('09:00')
const endClock = ref('10:00')
const form = ref({
  title: '',
  location: '',
  hardConstraint: 0,
  remark: '',
  remarkLocalOnly: 0,
  remindOffsetMinutes: 15
})

const remindOptions = ['提前 5 分钟', '提前 15 分钟', '提前 30 分钟', '提前 60 分钟']
const remindValues = [5, 15, 30, 60]
const remindIndex = computed(() => {
  const idx = remindValues.indexOf(form.value.remindOffsetMinutes)
  return idx < 0 ? 1 : idx
})

function onRemindChange(e) {
  form.value.remindOffsetMinutes = remindValues[Number(e.detail.value)]
}

function onLocalOnlyChange(e) {
  form.value.remarkLocalOnly = e.detail.value ? 1 : 0
}

function buildDateTime(date, clock) {
  return `${date}T${clock.length === 5 ? `${clock}:00` : clock}`
}

async function loadDetail(scheduleId) {
  const data = await scheduleApi.get(scheduleId)
  form.value = {
    title: data.title,
    location: data.location,
    hardConstraint: data.hardConstraint || 0,
    remark: data.remark || '',
    remarkLocalOnly: data.remarkLocalOnly || 0,
    remindOffsetMinutes: data.remindOffsetMinutes || 15
  }
  if (data.startTime) {
    dateValue.value = String(data.startTime).slice(0, 10)
    startClock.value = String(data.startTime).slice(11, 16)
  }
  if (data.endTime) {
    endClock.value = String(data.endTime).slice(11, 16)
  }
}

async function save() {
  if (!form.value.title.trim()) {
    uni.showToast({ title: '请填写标题', icon: 'none' })
    return
  }
  const startTime = buildDateTime(dateValue.value, startClock.value)
  const endTime = buildDateTime(dateValue.value, endClock.value)
  if (endTime <= startTime) {
    uni.showToast({ title: '结束时间必须晚于开始时间', icon: 'none' })
    return
  }

  const payload = {
    title: form.value.title,
    location: form.value.location,
    startTime,
    endTime,
    hardConstraint: form.value.hardConstraint,
    remark: form.value.remarkLocalOnly === 1 ? null : form.value.remark,
    remarkLocalOnly: form.value.remarkLocalOnly,
    remindOffsetMinutes: form.value.remindOffsetMinutes,
    source: 2
  }

  if (form.value.remarkLocalOnly === 1 && form.value.remark) {
    const local = uni.getStorageSync('local_remark') || {}
    local[id.value || `new_${Date.now()}`] = form.value.remark
    uni.setStorageSync('local_remark', local)
  }

  if (id.value) {
    await scheduleApi.update(id.value, payload)
    uni.showToast({ title: '已保存', icon: 'success' })
  } else {
    await scheduleApi.create(payload)
    uni.showToast({ title: '已创建', icon: 'success' })
  }
  setTimeout(() => uni.navigateBack(), 600)
}

onLoad((options) => {
  if (options && options.date) dateValue.value = options.date
  if (options && options.id) {
    id.value = Number(options.id)
    loadDetail(id.value)
  }
})
</script>

<style scoped>
.field {
  margin-bottom: 28rpx;
}
.label {
  display: block;
  font-size: 26rpx;
  color: #6b7686;
  margin-bottom: 12rpx;
}
.label-inline {
  font-size: 28rpx;
  margin-bottom: 6rpx;
}
.input {
  height: 84rpx;
  background: #f5f7fb;
  border-radius: 14rpx;
  padding: 0 22rpx;
  font-size: 28rpx;
}
.textarea {
  width: 100%;
  height: 160rpx;
  background: #f5f7fb;
  border-radius: 14rpx;
  padding: 18rpx 22rpx;
  font-size: 28rpx;
  box-sizing: border-box;
}
.row.gap {
  gap: 16rpx;
}
.picker {
  min-width: 220rpx;
  height: 84rpx;
  line-height: 84rpx;
  background: #f5f7fb;
  border-radius: 14rpx;
  padding: 0 22rpx;
  font-size: 28rpx;
  text-align: center;
}
.picker.full {
  width: 100%;
  box-sizing: border-box;
}
.switch-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #f5f7fb;
  border-radius: 14rpx;
  padding: 20rpx 22rpx;
}
</style>
