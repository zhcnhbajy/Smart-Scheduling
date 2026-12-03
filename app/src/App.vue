<script>
import { isLogin } from '@/utils/auth'
import { connectNotify, closeNotify } from '@/utils/socket'
import { useNotification } from '@/services/notification'

export default {
  onLaunch() {
    if (isLogin()) {
      connectNotify()
      // 启动通知抓取监听（App 端为 UTS 原生插件实现，H5 为模拟数据）
      useNotification().start()
    }
  },
  onShow() {
    if (isLogin()) connectNotify()
  },
  onHide() {
    // 保留连接，后台仍可接收授权/提醒消息
  }
}
</script>

<style>
page {
  background-color: #f5f7fb;
  color: #1f2733;
  font-size: 28rpx;
  font-family: -apple-system, BlinkMacSystemFont, 'PingFang SC', 'Helvetica Neue', sans-serif;
}

/* 通用布局工具类 */
.page {
  padding: 24rpx;
  box-sizing: border-box;
}
.card {
  background: #ffffff;
  border-radius: 20rpx;
  padding: 28rpx;
  margin-bottom: 24rpx;
  box-shadow: 0 4rpx 18rpx rgba(31, 39, 51, 0.05);
}
.row {
  display: flex;
  align-items: center;
}
.row-between {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.title {
  font-size: 32rpx;
  font-weight: 600;
}
.sub {
  color: #6b7686;
  font-size: 24rpx;
}
.muted {
  color: #9aa3b2;
  font-size: 24rpx;
}
.btn-primary {
  background: #2f6bff;
  color: #ffffff;
  border-radius: 16rpx;
  font-size: 30rpx;
  padding: 22rpx 0;
  text-align: center;
}
.btn-ghost {
  background: #eaf0ff;
  color: #2f6bff;
  border-radius: 16rpx;
  font-size: 28rpx;
  padding: 18rpx 0;
  text-align: center;
}
.tag {
  display: inline-block;
  padding: 4rpx 14rpx;
  border-radius: 999rpx;
  font-size: 22rpx;
  background: #eaf0ff;
  color: #2f6bff;
}
.divider {
  height: 1rpx;
  background: #e6eaf2;
  margin: 20rpx 0;
}
.empty {
  text-align: center;
  color: #9aa3b2;
  font-size: 26rpx;
  padding: 60rpx 0;
}
</style>
