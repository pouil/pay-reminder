# Pay Reminder: Payment Reminders (Node.js Backend + Multi-Client Merchant Applications)

`main` is a multi-client project built around a shared Node.js backend; it is not an Android-only project. It currently contains:

- **Android merchant application**: A native Kotlin and Jetpack Compose application under `android/` that connects to the original order API and manages one order with multiple payment reminders.
- **WeChat merchant mini program**: A native WeChat mini program under `miniprogram/` that uses a separate batch-subscription API.
- **Original merchant website and buyer pages**: Served by `server.js`, retaining the legacy order-management workflow and buyer calendar pages.

The Android application and WeChat mini program share the deployed Node.js backend and administrator passcode, but they use different clients, APIs, and business-data models. Android orders and their multiple payment reminders do not appear as WeChat mini program batches, and vice versa. Android is a native mobile implementation of the original order-and-multiple-reminders capability. It is neither an Android version of the WeChat mini program nor a replacement for the original batch workflow.

## Client and Feature Comparison

| Client | Location | Core model | Authentication and API | Merchant sharing | Buyer entry point |
|---|---|---|---|---|---|
| Android merchant application | `android/` | Order + multiple payment reminders | `/api/login` Cookie; `/api/orders` | Locally generated ZXing QR code or copied link | Original `/t/{token}` buyer page |
| WeChat merchant mini program | `miniprogram/` | Batch + due date | `/api/v2/login` Bearer; `/api/v2/batches` | Backend-generated QR code or copied link | `/b/{token}` batch redirect page |
| Original web merchant dashboard | `server.js` | Order + multiple payment reminders | `/api/login` Cookie; `/api/orders` | QR code displayed in the browser or copied link | Original `/t/{token}` buyer page |

The Android client has been merged into `main` and is maintained alongside the batch-subscription feature, mini program, and backend code. It does not require replacing the existing WeChat mini program, and the two sets of records are not combined into a single list.

## Android Merchant Application

The Android client is intended for a single merchant who collects a deposit first and one or more later payments afterward. It was developed with Android Studio, can be built as a Debug APK, and can run on an Android emulator or physical Android device. The minimum supported version is Android 8.0 (API 26).

### Main Features

- Sign in by entering the backend root URL and administrator passcode. The server address and session cookie are stored, but the administrator passcode is not.
- Create orders containing the buyer's name, item, deposit amount, and deposit date. Creating an order automatically opens its detail page.
- View and delete orders. The detail page displays an order summary and the buyer's public link.
- Add multiple payment reminders to one order. Each reminder can independently specify a title, amount, due date, number of advance reminder days, and note.
- Edit or delete an individual payment reminder without affecting the other reminders in the same order.
- Copy the `/t/{token}` buyer link or use ZXing to generate a QR code locally on the device.
- Validate required fields, monetary formats, dates, and reminder days on the client. Network timeouts, incorrect passcodes, expired sessions, and other errors are converted into user-readable messages.
- When a session becomes invalid (HTTP 401), the local cookie is cleared and the user is returned to the login page. If a backend restart invalidates a session, the user does not need to manually clear application data.

The Android app is the merchant client. Buyers still do not need to install an app or register an account; they open the link shared by the merchant in a browser to view the order, deposit, and payment reminders.

### Technologies and Structure

- Kotlin, Jetpack Compose, Material 3, and Navigation Compose
- MVVM, Repository, `StateFlow`, one-time UI events, and Kotlin Coroutines
- REST communication with Retrofit, OkHttp, and Moshi
- DataStore Preferences for storing the server address and session
- ZXing Core for local QR code generation

See the [Android Architecture](android/docs/ARCHITECTURE.md) for the layered structure, screen flow, and data model, the [Android README](android/README.md) for complete setup instructions, and the [Android Test Report](android/docs/TEST_CASES.md) for test results and known limitations.

## Download the Android APK

[Download Pay Reminder Android v1.0.0](https://github.com/pouil/pay-reminder/releases/download/v1.0.0-android/app-debug.apk)

See all [GitHub Releases](https://github.com/pouil/pay-reminder/releases).

### Build and Run

First start the Node.js backend from the repository root using the instructions below and set `ADMIN_PIN`. Then build the Android Debug APK in PowerShell:

```powershell
cd android
.\gradlew.bat assembleDebug
```


- **Local emulator**: The default address is `http://127.0.0.1:3000`. When using a local backend, first run `adb reverse tcp:3000 tcp:3000`. Port forwarding may need to be recreated after the emulator restarts.
- **Physical phone connecting to a local backend**: Enter the computer's LAN address. The phone and computer must be on the same network.
- **Physical phone connecting to a public backend**: Enter the HTTPS root URL provided by Render. `adb reverse` is not required. The backend's `PUBLIC_BASE_URL` must use that same public root URL so that buyer links can be opened from other devices.

Render hosts only the Node.js backend, buyer pages, and calendar feeds; it does not host the APK. `render-demo.yaml` is intended for a free demonstration service that can sleep and lose data. `render.yaml` is intended for a paid single-instance deployment with a persistent disk. After `main` is updated, whether Render redeploys automatically depends on the service's auto-deploy settings.

## Batch Subscriptions and the Native WeChat Merchant Mini Program (Original Workflow)

This release retains the original order website and buyer calendar URLs while providing a separate batch feature. Buyers do not need to install an application or register; they subscribe through their system calendar to receive ongoing reminders. The merchant client is a native WeChat mini program, not a website wrapped as an app.

See the **[Deployment and User Guide](docs/OPERATIONS.md)** for complete operating instructions, configuration, device limitations, and network limitations. The older instructions are retained for historical reference; the top of this document and the guide are the current source of truth.

See the [MVP Status Checklist](docs/STATUS.md) for completed work and the final physical-device acceptance steps. See [.env.example](.env.example) for configuration references; values must be set manually and are not loaded automatically.

See the [Deployment Guide](docs/DEPLOY.md) for public-deployment configuration and step-by-step instructions. A hosting account and cost confirmation are required; this paid deployment has not yet been performed.

For a classroom demonstration only, start with the [Free Demonstration Guide](docs/FREE-DEMO.md) and use `render-demo.yaml`. The free service can sleep and lose batch data, so it must not be used for long-term reminders.

## Run the Backend

Node.js 20+ is required. On the first run, execute `npm ci`, then set the following environment variables in PowerShell:

```powershell
$env:ADMIN_PIN = 'replace-with-your-own-strong-passcode'
$env:PUBLIC_BASE_URL = 'https://your-public-domain.example'
npm start
```

`PUBLIC_BASE_URL` must be an HTTPS domain that both buyers and calendar clients can access directly. It must not contain a trailing path, and the service must not require an additional sharing code through a gateway. The service listens on port 3000 by default; use a reverse proxy to provide HTTPS. In deployment, persist the directory containing `data.json` and back it up regularly. If no passcode is configured, the service still falls back to `8888`, which is suitable only for local demonstrations.

## Import the Merchant Mini Program

1. Import `miniprogram/` into WeChat Developer Tools and replace the `touristappid` in `project.config.json` with your own AppID.
2. Add the backend HTTPS domain to the allowed `request` and `downloadFile` domains in the WeChat Public Platform.
3. Enter the same backend address and administrator passcode on the login page. This version is a single-merchant tool and does not provide multi-merchant registration.
4. Create a batch, set its due date and number of advance reminder days, then display the QR code or copy the link to send to the buyer. The QR code encodes an ordinary HTTPS URL; it is not a mini program code.
5. For local debugging, you may disable allowed-domain validation in Developer Tools and use `http://127.0.0.1:3000`. A physical phone cannot use that address to reach the computer; physical-device testing requires a public HTTPS address.

## Buyer Experience and Boundaries

Scanning the QR code opens a minimal redirect page. Tap **Enable Calendar Reminders** and follow the system prompts to subscribe. The WeChat built-in browser may require the user to select the top-right menu and open the page in the system browser. Some phones cannot complete the process in only two taps, and system calendar applications that do not support URL subscriptions cannot provide continuous synchronization. The copied subscription URL remains available as a compatibility option; a one-time ICS download is not presented as a replacement for a subscription.

The calendar subscription URL and event UID remain unchanged, while modifying a batch increments `SEQUENCE`. Changes are applied when the client next refreshes; updates are not guaranteed to be real time. Canceling a batch returns events with `STATUS:CANCELLED` and no `VALARM`. The due date is evaluated in Beijing time: the batch remains active on the due date and is marked ended the following day. Historical events are retained and events are not duplicated, so no new reminders are produced after the batch ends. Ended or canceled batches cannot be reopened; create a new batch instead. A buyer leaves by unsubscribing from the calendar in the system calendar application.

This version provides daily reminders. It creates two all-day events for each reminder: one N days in advance and one on the due date. `VALARM` is set to 09:00 on the day of the event. Calendar clients may apply their own reminder settings or ignore subscription alarms, so notification behavior must be verified on physical devices. The system does not track individual subscriber identities, payments, or read receipts, and calendar-fetch counts are not treated as subscriber counts.

## Verification and Classroom Demonstration

Run `npm test`. The tests cover authentication, invalid dates, batch creation, `UID`/`SEQUENCE` behavior after rescheduling, canceled alarms, QR-code PNG output, public endpoints, and `HEAD` requests.

Physical-device acceptance flow: create a future batch → subscribe from the buyer's browser → change the date and note as the merchant → wait for or force a calendar refresh and confirm that the original event is updated → cancel the batch and confirm that the alarms are removed → remove the buyer's subscription. Also verify WeChat QR-code scanning and redirection, subscription entry points on iPhone and the target Android device, notification permissions, and whether reminders are displayed. Automated tests cannot replace WeChat compilation or testing in real calendar clients.

The current WeChat mini program deliverable is runnable source code and has not yet been submitted for WeChat review or formally released. The free Render demonstration backend has been used for integration testing, but long-term deployment still requires persistent storage, your own AppID, a formal domain, platform-specific entity and privacy configuration, and physical-device acceptance testing.

## New API Endpoints

- `POST /api/v2/login`: Exchange the passcode for a 24-hour Bearer session. The session becomes invalid when the service restarts.
- `GET/POST /api/v2/batches`: List and create batches.
- `PUT /api/v2/batches/:id`: Modify a batch; pass `action=cancel` to cancel it.
- `GET /api/v2/batches/:id/qr`: Return an authenticated QR-code PNG.
- `GET /api/v2/public/:token`: Return read-only batch information for buyers.
- `GET/HEAD /calendar/:token.ics`: Provide the persistent calendar subscription URL.
- `GET /b/:token`: Provide the buyer redirect page.

---

The following is documentation for the legacy feature set. The original website remains available, and the newer batch workflow above does not depend on legacy orders.

# Pay Reminder

A single-merchant order-reminder tool for small businesses that collect a deposit first and final payments later.

The merchant records an order and its payment schedule in the dashboard → generates a buyer link → the buyer opens the link and **subscribes** to the schedule in the phone's built-in calendar → when the merchant changes a date or adds another schedule item, the buyer's calendar synchronizes automatically. Buyers do not need to download an app, register, or add the merchant on WeChat.

> Typical example: A pour-over coffee gift box requires a deposit of CNY 150 and a final payment of CNY 350 due on November 20. After the buyer subscribes, the calendar displays a reminder on November 18 (two days in advance) and another on November 20 (the due date).

---

## Feature Overview

### Merchant Client (Dashboard `/`)

- Passcode login. The default is `8888`, and the cookie is stored for 30 days so the merchant does not need to sign in again for every operation.
- Create orders with the buyer's name, item name, deposit amount, and deposit date.
- Delete orders.
- Add, edit, and delete payment schedule items under each order, including the item name, amount, **due date**, **number of advance reminder days**, and notes.
- Copy the buyer link with one click or display a QR code. The link acts as the credential, and the token is a random 16-character value.
- Request-diagnostics endpoint to help investigate problems such as a buyer being unable to add the calendar.

### Buyer Client (`/t/<token>`)

- Display order information: item, deposit, and list of scheduled payments.
- **1. One-tap subscription**: Open the system calendar's add-subscription flow directly. This is generally the simplest option on iPhone.
- **2. Copy subscription URL**: Manually paste the URL into the calendar application. This works across platforms.
- **3. Download `.ics`**: One-time import for calendar applications that do not support URL subscriptions.
- Automatically advise users to open the page in a browser when it is opened inside WeChat or QQ.
- Display a red warning if the sharing code is missing from the link, preventing unsuccessful attempts.

### Calendar Synchronization Mechanism

- Standard iCalendar (`.ics`) subscription feeds containing `VALARM` reminders.
- Two events are generated: one on the due date and one N days in advance, providing two reminder points.
- Events contain `SEQUENCE` and `LAST-MODIFIED`. When the merchant changes a schedule item, subscribed clients apply the change.
- Events contain `REFRESH-INTERVAL`, allowing clients to refresh at the suggested frequency, subject to each client's actual limitations.
- Supports `GET`, `HEAD`, and `OPTIONS` for compatibility with calendar clients that probe a URL using `HEAD` first.

---

## User Guide

### 1. Merchant: Create the First Order

1. Open the dashboard URL and sign in with passcode `8888`.
2. Select **New Order** and enter the buyer's name (for example, “Ms. Wang”), item (for example, “manual coffee grinder”), deposit amount, and deposit date.
3. Under that order card, select **Add Payment Reminder** and enter a name (for example, “Final Payment”), amount, due date, and number of advance reminder days.
4. Send the order's buyer link to the buyer. It can be sent directly in WeChat.

### 2. Buyer: Subscribe to the Schedule in the Phone Calendar

**iPhone / iPad (recommended)**

1. Open the link sent by the merchant and select **1. One-Tap Subscription (try this first)**.
2. If the address in the pop-up begins with `http://`, **change it manually to `https://`** by changing only those five characters, then select **Next**.
3. If `Validation failed` appears, use: Settings → Calendar → Accounts → Add Account → Other → **Add Subscribed Calendar** → paste the link copied using option 2. The link must begin with `https://`. Then save the subscription.

**macOS**: Calendar app → File → New Calendar Subscription → paste the link.

**Android + Google Calendar**: The Google Calendar mobile app itself has no subscription entry point. On a computer, open `calendar.google.com` → select the + beside **Other calendars** at the lower left → **From URL** → paste the link. After the phone signs in to the same account, the calendar synchronizes automatically.

**Samsung and some manufacturer calendars**: These calendars do not support **subscriptions by URL** and can only import `.ics` files as a one-time operation that does not update automatically. A workaround is to use Google Calendar's web subscription flow as described above, then enable that Google account's calendar in Samsung Calendar.

**Opening the link in WeChat, QQ, or Alipay**: First select the top-right menu and choose **Open in Browser**, then follow the instructions above.

### 3. Merchant: Change a Schedule Item

In the dashboard, select **Edit** beside the schedule item → change its date, amount, or reminder days → save. A buyer's subscribed calendar synchronizes on its next refresh. iOS can be configured to refresh from every 15 minutes to once an hour, while Google Calendar typically takes approximately 12–24 hours. **If the buyer used a one-time `.ics` download instead of a subscription, the calendar will never update.** In that case, ask the buyer to download the file again or switch to a subscription.

---

## Frequently Asked Questions

**Q: The buyer cannot add the calendar and sees `Validation failed`. What should we do?**

In most cases, the link begins with `http://`. A hosting gateway may redirect HTTP to HTTPS with a 302 response, but iOS calendar subscription validation does not follow that redirect and treats it as a failure. Ask the buyer to change the address to `https://` and try again. If it still fails, add it manually through **Settings → Calendar → Add Subscribed Calendar**.

**Q: The buyer sees a “link is incomplete” message when opening it.**

The sharing code at the end of the link is missing. That code is an access credential used by the hosting platform. Forward the merchant's **complete link** unchanged instead of retyping it.

**Q: I changed the schedule, but nothing changed in the buyer's calendar.**

Calendar subscription refreshes are delayed, ranging from several hours to a day. In addition, if the buyer performed a one-time `.ics` import, the calendar will never update.

**Q: Does it work on Samsung phones?**

Samsung Calendar does not support URL subscriptions. See the Samsung section above.

**Q: Can reminders occur at an exact time?**

The current events are **all-day events** and are scheduled by date. The notification time is determined by each calendar client's default settings. For example, iOS commonly uses 09:00 on the event date.

---

## Technical Implementation

- **Zero dependencies**: Pure Node.js `http`, `fs`, and `crypto`; a single `server.js` file; data stored in `data.json`.
- The dashboard and buyer page's HTML, CSS, and JavaScript are embedded in `server.js`, so there is no build step or front-end framework.
- Authentication: The dashboard uses an `admin` HTTP-only session cookie, while the buyer page uses an unguessable `token`.
- The server listens on `process.env.PORT` and binds to `0.0.0.0`, allowing it to be deployed to any Node-compatible host.

### Quick Start

```bash
npm start                 # Default: http://0.0.0.0:3000
cp data.example.json data.json   # Optional: start with sample data
```

### Routes

| Method | Path | Description |
|---|---|---|
| GET | `/`, `/admin` | Merchant dashboard with passcode login |
| POST | `/api/login` | `{pin}` → set the admin cookie |
| GET/POST | `/api/orders` | List or create orders |
| DELETE | `/api/orders/:id` | Delete an order |
| POST | `/api/orders/:id/reminders` | Add a payment reminder |
| PUT/DELETE | `/api/orders/:id/reminders/:rid` | Update or delete a payment reminder |
| GET | `/t/:token` | Buyer page |
| GET | `/api/public/order/:token` | Order JSON read by the buyer page |
| GET | `/ics/:token.ics` | Calendar subscription feed (`GET`/`HEAD`/`OPTIONS`) |
| GET | `/api/debug/log?key=…` | Recent request diagnostics |

### Deployment Notes

- The service must listen on `PORT` and bind to `0.0.0.0`.
- If the hosting platform requires a sharing code, such as `?sharecode=…`, **the calendar feed URL itself must include that code**. iOS calendar clients and Safari do not share cookies.
- If a gateway forces an HTTP-to-HTTPS redirect, iOS subscriptions can fail. Always provide an HTTPS link.
- Back up the online `data.json` before publishing a new release; otherwise local data may overwrite it.

---

## Calendar Compatibility

| Platform / App | URL subscription | Entry point |
|---|---|---|
| iOS / iPadOS 15+ | ✅ | Settings → Calendar → Accounts → Add Account → Other → Add Subscribed Calendar |
| macOS Calendar | ✅ | File → New Calendar Subscription |
| Google Calendar on the web | ✅ | Other calendars + → From URL |
| Outlook | ✅ | Add calendar → Subscribe from web |
| Xiaomi / Huawei / OPPO / vivo | ⚠️ Varies by model | Calendar settings → Subscribed calendars / Calendar accounts |
| Samsung Calendar | ❌ | Supports `.ics` import only; Google Calendar subscription is recommended instead |
| Built-in browsers in WeChat / QQ / Alipay | ❌ | Select **Open in Browser** first |

---

## Security Notes

- The token in a buyer link is an access credential. Do not publish it or share screenshots containing it.
- The default passcode `8888` is for demonstration only. In actual use, set a strong value for the `ADMIN_PIN` environment variable instead of retaining the default.
- `data.json` may contain actual buyer information and is listed in `.gitignore`. Never commit it to a public repository.
