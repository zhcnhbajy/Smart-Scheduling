<template>
  <view class="page">
    <view class="toolbar">
      <view class="tabs">
        <view
          v-for="tab in statusTabs"
          :key="tab.value"
          class="tab"
          :class="{ active: query.status === tab.value }"
          @click="changeStatus(tab.value)"
        >
          {{ tab.label }}
        </view>
      </view>
      <view class="add-btn" @click="goEdit()">+ 新建</view>
    </view>

    <scroll-view scroll-x class="tag-scroll">
      <view
        class="tag-chip"
        :class="{ active: !query.tag }"
        @click="changeTag('')"
      >全部</view>
      <view
        v-for="tag in tags"
        :key="tag"
        class="tag-chip"
        :class="{ active: query.tag === tag }"
        @click="changeTag(tag)"
      >{{ tag }}</view>
    </scroll-view>

    <view v-if="list.length === 0 && !loading" class="card empty">
      暂无待办，点击右上角新建或使用 AI 解析
    </view>

    <view v-for="item in list" :key="item.id" class="card todo-card">
      <view class="row-between" @click="goEdit(item.id)">
        <view class="todo-head">
          <text class="todo-title" :class="{ done: item.status === 1 }">{{ item.title }}</text>
          <view class="meta">
            <text class="tag">{{ item.tag || '未分类' }}</text>
            <text class="priority" :class="priorityClass(item.priority)">{{ priorityText(item.priority) }}</text>
            <text v-if="item.confidence === 2" class="tag low-conf">低置信</text>
          </view>
        </view>
      </view>
      <view class="sub line">
        <text v-if="item.deadline">截止 {{ formatTime(item.deadline) }}</text>
        <text v-if="item.location"> · {{ item.location }}</text>
      </view>
      <view v-if="item.rrule" class="sub line">周期：{{ rruleText(item.rrule) }}</view>

      <view v-if="item.status === 0" class="actions">
        <view class="action ghost" @click="complete(item)">完成</view>
        <view class="action ghost" @click="postpone(item)">延期 30 分钟</view>
        <view class="action danger" @click="abandon(item)">放弃</view>
      </view>
      <view v-else class="actions">
        <text class="sub">{{ statusText(item.status) }}</text>
      </view>
    </view>

    <view v-if="hasMore && list.length > 0" class="load-more" @click="loadMore">
      {{ loading ? '加载中...' : '加载更多' }}
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { todoApi } from '@/api/todo'
import { requireLogin } from '@/utils/auth'
import { formatTime } from '@/utils/format'
import { PRIORITY_TEXT, RRULE_PRESETS, TAGS, TODO_STATUS_TEXT } from '@/utils/constants'

const statusTabs = [
  { label: '待办', value: 0 },
  { label: '已完成', value: 1 },
  { label: '已延期', value: 2 },
  { label: '已放弃', value: 3 },
  { label: '全部', value: -1 }
]

const tags = ref(TAGS)
const list = ref([])
const loading = ref(false)
const current = ref(1)
const size = 10
const hasMore = ref(false)
const query = ref({ status: 0, tag: '' })

function statusText(status) {
  return TODO_STATUS_TEXT[status] || ''
}
function priorityText(priority) {
  return PRIORITY_TEXT[priority] || '中'
}
function priorityClass(priority) {
  if (priority === 3) return 'high'
  if (priority === 1) return 'low'
  return 'mid'
}
function rruleText(rrule) {
  const preset = RRULE_PRESETS.find((p) => p.value === rrule)
  return preset ? preset.label : rrule
}

async function load(reset = true) {
  if (!requireLogin()) return
  if (reset) {
    current.value = 1
    list.value = []
  }
  loading.value = true
  try {
    const params = { current: current.value, size }
    if (query.value.status >= 0) params.status = query.value.status
    if (query.value.tag) params.tag = query.value.tag
    const page = await todoApi.page(params)
    const records = page.records || []
    list.value = reset ? records : list.value.concat(records)
    hasMore.value = list.value.length < page.total
    if (page.total === 0 && !query.value.tag) {
      const remoteTags = await todoApi.tags().catch(() => [])
      if (remoteTags && remoteTags.length) tags.value = remoteTags
    }
  } finally {
    loading.value = false
  }
}

function loadMore() {
  if (loading.value || !hasMore.value) return
  current.value += 1
  load(false)
}

function changeStatus(value) {
  query.value.status = value
  load()
}

function changeTag(tag) {
  query.value.tag = tag
  load()
}

function goEdit(id) {
  uni.navigateTo({ url: id ? `/pages/todo/edit?id=${id}` : '/pages/todo/edit' })
}

async function complete(item) {
  await todoApi.complete(item.id)
  uni.showToast({ title: '已完成', icon: 'success' })
  load()
}

async function postpone(item) {
  await todoApi.postpone(item.id, 30)
  uni.showToast({ title: '已延期 30 分钟', icon: 'none' })
  load()
}

async function abandon(item) {
  const res = await uni.showModal({ title: '放弃待办', content: `确定放弃「${item.title}」？` })
  if (!res.confirm) return
  await todoApi.abandon(item.id)
  uni.showToast({ title: '已放弃', icon: 'none' })
  load()
}

onShow(() => load())
</script>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20rpx;
}
.tabs {
  display: flex;
  background: #ffffff;
  border-radius: 999rpx;
  padding: 6rpx;
}
.tab {
  padding: 12rpx 24rpx;
  font-size: 26rpx;
  color: #6b7686;
  border-radius: 999rpx;
}
.tab.active {
  background: #2f6bff;
  color: #ffffff;
}
.add-btn {
  color: #2f6bff;
  font-size: 28rpx;
  padding: 12rpx 4rpx;
}
.tag-scroll {
  white-space: nowrap;
  margin-bottom: 20rpx;
}
.tag-chip {
  display: inline-block;
  padding: 10rpx 26rpx;
  margin-right: 14rpx;
  background: #ffffff;
  color: #6b7686;
  border-radius: 999rpx;
  font-size: 26rpx;
}
.tag-chip.active {
  background: #eaf0ff;
  color: #2f6bff;
}
.todo-head {
  flex: 1;
}
.todo-title {
  font-size: 32rpx;
  font-weight: 600;
}
.todo-title.done {
  color: #9aa3b2;
  text-decoration: line-through;
}
.meta {
  margin-top: 12rpx;
  display: flex;
  align-items: center;
  gap: 12rpx;
}
.priority {
  font-size: 22rpx;
  padding: 4rpx 14rpx;
  border-radius: 999rpx;
  background: #fff7e8;
  color: #f0a020;
}
.priority.high {
  background: #ffecec;
  color: #f56c6c;
}
.priority.low {
  background: #eaf9f3;
  color: #22b07d;
}
.tag.low-conf {
  background: #fff7e8;
  color: #f0a020;
}
.line {
  margin-top: 10rpx;
}
.actions {
  display: flex;
  margin-top: 22rpx;
  gap: 14rpx;
}
.action {
  flex: 1;
  text-align: center;
  padding: 16rpx 0;
  border-radius: 12rpx;
  font-size: 26rpx;
}
.action.ghost {
  background: #eaf0ff;
  color: #2f6bff;
}
.action.danger {
  background: #ffecec;
  color: #f56c6c;
}
.load-more {
  text-align: center;
  color: #6b7686;
  font-size: 26rpx;
  padding: 24rpx 0 40rpx;
}
</style>
