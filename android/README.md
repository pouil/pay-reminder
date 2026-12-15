# Pay Reminder Merchant for Android

Android 商家端连接现有 Node.js 后端，面向“先收定金、后收尾款”的单商家。商家先创建订单，再为同一订单添加多条补款日程，并可逐条编辑或删除。由Android Studio 规范开发

## 下载 Android APK

[下载 Pay Reminder Android v1.0.0](https://github.com/pouil/pay-reminder/releases/download/v1.0.0-android/app-debug.apk)

查看全部 [GitHub Releases](https://github.com/pouil/pay-reminder/releases)。

该附件是用于课程演示和测试的 Debug APK。

## 业务流程

1. 商家输入服务器地址和管理口令。
2. 新建订单：买家称呼、商品、已收定金金额、定金日期。
3. 创建后自动进入订单详情：显示“买家称呼 * 商品”和定金信息。
4. 填写事项、金额、补款到期日、提前提醒天数、备注。
5. 添加后可查看日程列表，并对每条日程编辑或删除。
6. 复制 `/t/<token>` 买家链接或显示客户端生成的二维码。
7. 买家浏览器打开链接后查看商品、定金和补款日程，并订阅系统日历。

## 技术栈

- Kotlin、Jetpack Compose、Material 3
- Navigation Compose
- MVVM、Repository、StateFlow、Coroutines
- Retrofit、OkHttp、Moshi
- DataStore Preferences
- ZXing Core，用于 Android 端离线生成二维码

## 后端接口

- `POST /api/login`：登录并保存 `admin` 会话 Cookie
- `GET /api/orders`：订单列表
- `POST /api/orders`：创建订单
- `DELETE /api/orders/{id}`：删除订单
- `POST /api/orders/{id}/reminders`：添加补款日程
- `PUT /api/orders/{id}/reminders/{rid}`：修改补款日程
- `DELETE /api/orders/{id}/reminders/{rid}`：删除补款日程
- `GET /t/{token}`：买家订单提醒页面

## 运行

启动后端：

```powershell
cd ..\pay-reminder
npm ci
$env:ADMIN_PIN = 'test-123456'
$env:DEBUG_KEY = 'debug-123456'
$env:PUBLIC_BASE_URL = 'http://192.168.1.16:3000'
$env:PORT = '3000'
npm start
```

Android Studio 打开本项目并运行 `app`。在当前环境先建立端口转发：

```powershell
adb reverse tcp:3000 tcp:3000
```

App 默认地址为 `http://127.0.0.1:3000`。已经保存 `http://10.0.2.2:3000` 的旧安装会自动迁移到该地址。

实体手机填写电脑局域网地址或公网 HTTPS 地址。App 在订单详情页会明确提示 `10.0.2.2`、`127.0.0.1`、`localhost` 链接不能直接给实体手机使用。

## 中文输入

订单名称、商品、事项和备注输入框不过滤中文字符，Compose UI 测试已经实际输入并验证“王女士”。

Android 模拟器自带英文键盘时，需要安装或切换支持中文的输入法（例如 Gboard 中文拼音），或在模拟器设置中添加中文语言和键盘；实体手机切换到系统中文输入法即可。

## 华为日历

华为/荣耀系统日历不同版本不一定提供“任意 ICS 网址持续订阅”：

- 官方支持的 URL 导入通常是一次性导入 `.ics` / `.vcs`。
- 一次导入后，商家以后修改或新增日程不会同步到该日历。
- 需要持续同步时，应使用支持 CalDAV 的日历账户或能订阅该网址的第三方日历。
- 买家页面提供“下载 .ics 一次性导入”作为华为设备兼容入口。

## 测试

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest
.\gradlew.bat lintDebug
.\gradlew.bat connectedDebugAndroidTest
```

Debug APK 位于 `app/build/outputs/apk/debug/app-debug.apk`。
