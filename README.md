# TickDone

一个类似滴答清单的 Android 待办应用：轻量、本地优先、无广告无埋点。

**当前进度：M1 核心功能**（v0.1.0）

- 清单与收件箱管理（新建 / 重命名 / 删除）
- 任务增删改查：优先级、标签、子任务、备注、到期日期与时间
- 本地提醒（通知 + 开机重排）
- 「今天」页：逾期与今日任务分组
- iOS 风格 UI：大圆角卡片、底部毛玻璃 Tab、默认蓝色主题（浅色 / 深色跟随系统）

## 路线图

- M2：智能清单、搜索筛选、日历三视图、小组件、中文日期文本解析、手势与批量操作
- M2.5：轻量奖励机制（连续打卡、积分、成就徽章、热力图）
- M3：WebDAV 同步、多主题色、应用图标、CI 打包、上架 F-Droid

## 构建

要求：JDK 17+、Android SDK（compileSdk 37）、Gradle 8.14+。

```bash
gradle assembleDebug        # 构建调试 APK
gradle testDebugUnitTest    # 单元测试
```

调试 APK 输出到 `app/build/outputs/apk/debug/`。

## 许可证

GPL-3.0
