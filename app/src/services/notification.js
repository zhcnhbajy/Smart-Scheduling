/**
 * 无障碍通知抓取统一入口
 *
 * 说明：App 端最终需通过 UTS 原生插件（uni_modules/notification-listener）
 * 桥接 Android AccessibilityService；当前初版框架提供统一接口与 H5 模拟数据，
 * 后续接入插件时只需替换 start/stop 内部实现，页面无需改动。
 */

let running = false
let mockTimer = null

/** 示例通知，用于 H5 联调与演示 */
const MOCK_NOTICES = [
  { pkg: 'com.tencent.mm', title: '课程通知', content: '明天下午三点图书馆三楼讨论大创项目，请携带电脑' },
  { pkg: 'com.taobao.taobao', title: '取件提醒', content: '您的快递已到菜鸟驿站，请在今晚22:00前取件' },
  { pkg: 'com.alibaba.android.dingtalk', title: '会议提醒', content: '下午14:00 在行政楼302开会，需提前10分钟到场' }
]

let cursor = 0
let listener = null

const notification = {
  /** 启动监听，listener(notice) 回调通知原文 */
  start(callback) {
    if (callback) listener = callback
    if (running) return
    running = true

    // #ifdef APP-PLUS
    // 接入 UTS 插件后替换为：
    // const plugin = uni.requireNativePlugin('notification-listener')
    // plugin.startListening((notice) => listener && listener(notice))
    // #endif

    // #ifdef H5
    mockTimer = setInterval(() => {
      const notice = MOCK_NOTICES[cursor % MOCK_NOTICES.length]
      cursor += 1
      if (listener) listener({ ...notice, time: Date.now() })
    }, 30000)
    // #endif
  },

  stop() {
    running = false
    if (mockTimer) {
      clearInterval(mockTimer)
      mockTimer = null
    }
    // #ifdef APP-PLUS
    // const plugin = uni.requireNativePlugin('notification-listener')
    // plugin.stopListening()
    // #endif
  },

  /** 手动触发一条模拟通知（H5 调试用） */
  simulate() {
    const notice = MOCK_NOTICES[cursor % MOCK_NOTICES.length]
    cursor += 1
    if (listener) listener({ ...notice, time: Date.now() })
  },

  isRunning() {
    return running
  }
}

export function useNotification() {
  return notification
}
