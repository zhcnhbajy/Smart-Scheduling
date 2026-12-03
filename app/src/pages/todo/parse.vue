<template>
  <view class="page">
    <view class="card">
      <view class="title">粘贴通知原文</view>
      <view class="sub tip">支持课程通知、快递取件、会议、面试、缴费等场景文本</view>
      <textarea
        v-model="text"
        class="textarea"
        placeholder="例如：明天下午三点图书馆三楼讨论大创项目，记得带电脑"
        maxlength="500"
      />
      <view class="row gap">
        <view class="btn-ghost flex-1" @click="simulate">模拟一条通知</view>
        <view class="btn-primary flex-1" @click="parse">{{ parsing ? '解析中...' : 'AI 解析' }}</view>
      </view>
    </view>

    <view v-if="result" class="card">
      <view class="row-between">
        <text class="title">解析结果</text>
        <text class="tag" :class="result.confidence === 1 ? 'ok' : 'warn'">
          {{ result.confidence === 1 ? '高置信 · 自动入库' : '低置信 · 请确认' }}
        </text>
      </view>

      <view class="kv">
        <text class="k">标题</text>
        <text class="v">{{ result.title || '-' }}</text>
      </view>
      <view class="kv">
        <text class="k">事件类型</text>
        <text class="v">{{ result.eventType || '-' }}</text>
      </view>
      <view class="kv">
        <text class="k">开始时间</text>
        <text class="v">{{ result.startTime || '-' }}</text>
      </view>
      <view class="kv">
        <text class="k">截止时间</text>
        <text class="v">{{ result.deadline || '-' }}</text>
      </view>
      <view class="kv">
        <text class="k">地点</text>
        <text class="v">{{ result.location || '-' }}</text>
      </view>
      <view class="kv">
        <text class="k">标签</text>
        <text class="v">{{ result.tag || '-' }}</text>
      </view>
      <view class="kv">
        <text class="k">原始分数</text>
        <text class="v">{{ result.score != null ? result.score : '-' }}</text>
      </view>

      <view class="btn-primary save-btn" @click="confirmCreate">
        {{ result.confidence === 1 ? '直接入库' : '确认加入待办' }}
      </view>
      <view class="muted center">AI 结果仅为建议，最终由你确认</view>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { aiApi } from '@/api/ai'
import { useNotification } from '@/services/notification'

const text = ref('')
const result = ref(null)
const parsing = ref(false)

function simulate() {
  useNotification().simulate()
}

function handleNotice(notice) {
  text.value = `${notice.title}：${notice.content}`
}

async function parse() {
  if (!text.value.trim()) {
    uni.showToast({ title: '请先输入通知文本', icon: 'none' })
    return
  }
  parsing.value = true
  try {
    result.value = await aiApi.parse(text.value)
  } finally {
    parsing.value = false
  }
}

async function confirmCreate() {
  await aiApi.createTodo(text.value)
  uni.showToast({ title: '已加入待办', icon: 'success' })
  result.value = null
  text.value = ''
  setTimeout(() => uni.switchTab({ url: '/pages/todo/list' }), 700)
}

onLoad(() => {
  const notification = useNotification()
  notification.start(handleNotice)
  uni.$on('notification', handleNotice)
})
</script>

<style scoped>
.tip {
  margin: 10rpx 0 20rpx;
}
.textarea {
  width: 100%;
  height: 220rpx;
  background: #f5f7fb;
  border-radius: 14rpx;
  padding: 20rpx 22rpx;
  font-size: 28rpx;
  box-sizing: border-box;
  margin-bottom: 24rpx;
}
.row.gap {
  gap: 16rpx;
}
.flex-1 {
  flex: 1;
}
.tag.ok {
  background: #eaf9f3;
  color: #22b07d;
}
.tag.warn {
  background: #fff7e8;
  color: #f0a020;
}
.kv {
  display: flex;
  padding: 16rpx 0;
  border-bottom: 1rpx solid #eef1f7;
}
.kv:last-of-type {
  border-bottom: none;
}
.k {
  width: 160rpx;
  color: #6b7686;
  font-size: 26rpx;
}
.v {
  flex: 1;
  font-size: 28rpx;
}
.save-btn {
  margin-top: 26rpx;
}
.center {
  text-align: center;
  margin-top: 16rpx;
}
</style>
