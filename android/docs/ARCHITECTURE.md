# Application Architecture

## 系统结构

```text
Android 商家端
    ↓ Cookie 会话 + REST API
Node.js 后端
    ├── 订单与补款日程接口
    ├── /t/{token} 买家网页
    └── /ics/{token}.ics 日历源
                      ↓
               买家系统日历
```

## Android 分层

- `data/model`：订单、补款日程、请求和响应 DTO
- `data/network`：Retrofit 接口、动态 base URL 和异常模型
- `data/local`：DataStore 保存服务器地址和 `admin` 会话 Cookie
- `data/repository`：登录 Cookie 提取、订单 API 与错误映射
- `domain`：服务器地址、金额、日期和补款表单校验
- `ui/viewmodel`：订单列表、登录、增删改状态和事件
- `ui/screens`：登录、订单列表、创建订单、订单详情
- `ui/components`：日期选择器、二维码生成器
- `ui/navigation`：Navigation Compose 路由

## 页面导航

```text
start
  ├── login
  └── orders
        ├── create
        └── detail/{orderId}
```

创建订单成功后导航到详情页。详情页包含定金摘要、买家链接、补款表单和补款日程列表。

## 数据设计

订单包含 `id`、`token`、`buyer`、`item`、`depositAmount`、`depositDate` 和 `reminders`。

每条补款日程包含 `id`、`title`、`amount`、`due`、`remindDays`、`note`、`seq` 和 `updatedAt`。

## 关键决策

1. 使用后端旧版订单 API，因为它与“订单 + 多日程”需求完全一致。
2. 登录使用 Cookie 会话；DataStore 只保存服务器地址和 Cookie，不保存管理口令。
3. 后端重启会生成新的会话值，遇到 401 时自动清除 Cookie 并回到登录页。
4. 二维码由 ZXing 在 Android 本地生成，不依赖后端 HTTPS 二维码接口。
5. 详情和编辑从已加载订单列表按 id 查找，不依赖不存在的单订单 GET 接口。
6. 买家链接由当前配置的服务器地址和订单 token 组成，因此实体手机应配置局域网或公网地址。
