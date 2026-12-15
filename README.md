# Focus Guard — Study Focus Android App

একটা offline Android app, যেটা distraction app (YouTube, Facebook, ইত্যাদি) খোলার সময় কতক্ষণ ব্যবহার করবেন তা জিজ্ঞেস করে, সময় শেষে reminder/alarm দেয়, এবং সব data এক local file-এ রাখে।

## ⚠️ আপডেট করার আগে

এই ভার্সনে login/signup পুরো সরিয়ে ফেলা হয়েছে (শুধু নাম থাকবে), যার জন্য ডাটাবেস স্কিমা বদলেছে। **আগের ভার্সনের APK থেকে যদি কিছু গুরুত্বপূর্ণ data থাকে, নতুনটা install করার আগে Settings → Export করে ব্যাকআপ নিয়ে রাখুন** — আপডেটের ফলে পুরোনো data রিসেট হয়ে যাবে।

## GitHub repo আপডেট করবেন কীভাবে

আগের সব ফাইল মুছে এই পুরো project আবার আপলোড করুন (অনেক ফাইল যোগ/সরানো হয়েছে, তাই partial update না করে পুরোটাই বদলানো নিরাপদ):

1. আপনার GitHub repo-তে যান, root-এর সব ফাইল/ফোল্ডার select করে **delete** করুন
2. এই ZIP নিজের কম্পিউটারে unzip করুন
3. `FocusGuard` ফোল্ডারের **ভেতরের** সবকিছু (settings.gradle, build.gradle, app/, gradle/, .github/, README.md সহ) repo-র root-এ আপলোড করুন — বাইরের `FocusGuard` ফোল্ডারটা নয়
4. Commit করলেই GitHub Actions নিজে থেকে build শুরু করবে (Actions ট্যাব থেকে progress দেখা যাবে)
5. Build শেষ হলে সেই run-এর **Artifacts** সেকশন থেকে `app-debug` ZIP ডাউনলোড করুন — ভেতরে `.apk` ফাইল পাবেন

`.github/workflows/build.yml` এখন এই ZIP-এর ভেতরেই আছে, আগের troubleshooting-এ পাওয়া সব fix (buildscript repositories, Gradle 8.4) আগে থেকেই বসানো।

## App প্রথমবার চালু করার পর

1. নাম লিখুন (বা আগের backup থেকে **Import** করুন)
2. একে একে Notification, Accessibility, "Display over other apps", এবং (ঐচ্ছিক) Battery optimization — এই permission গুলো চাওয়া হবে
3. **Sessions** ট্যাবে "+ New focus session" দিয়ে একটা session বানান:
   - নাম, duration, reminder interval, repeat on/off
   - Alert type (একাধিক বেছে নেওয়া যায়: Notification/Sound/Vibration/Full-screen)
   - চাইলে প্রতিদিন নির্দিষ্ট সময়ে (যেমন 9:30 AM) automatically শুরু হওয়ার শিডিউল
   - App selection পেজে সার্চ করুন, বা "+ Social media"/"+ Games" প্রিসেট দিয়ে একসাথে বেছে নিন
4. Session **Activate** করুন (বা শিডিউল করা থাকলে এমনিতেই চালু হবে)
5. বেছে নেওয়া app খুললেই popup আসবে — কত মিনিট ব্যবহার করবেন জিজ্ঞেস করবে
6. Active session চলাকালীন **Pause/Resume** এবং **Edit** করা যায়
7. **History** ট্যাবে সর্বশেষ ১০০টা activation-এর রেকর্ড দেখা যাবে
8. **Settings** ট্যাবে নাম বদলানো, Theme (Light/Dark/System), permission আবার check করা, এবং Export/Import — সব এক জায়গায়

## Feature → Code Mapping

| Feature | File |
|---|---|
| Light/Dark/System theme | `FocusGuardApp.kt`, `data/ProfileManager.kt`, `res/values(-night)/colors.xml` |
| App logo (shield + check, vector, কোনো bitmap লাগেনি) | `res/drawable/ic_launcher_*.xml`, `res/mipmap-anydpi-v26/` |
| তিনটা ট্যাব (Sessions/History/Settings) | `DashboardActivity.kt`, `res/menu/bottom_nav_menu.xml` |
| App selection: সার্চ, Select all, Social/Games প্রিসেট | `AppSelectionActivity.kt`, `ui/InstalledAppAdapter.kt` |
| Multi-select alert type | `SessionSetupActivity.kt`, `service/FocusTimerService.kt` |
| Active session: Edit/Pause/Resume | `ui/SessionAdapter.kt`, `ui/SessionsFragment.kt` |
| সব permission একে একে চাওয়া | `PermissionsActivity.kt` |
| Clock-wise schedule (9:30 AM স্টাইল) | `SessionSetupActivity.kt` (TimePickerDialog), `service/SessionScheduler.kt`, `service/SessionAlarmReceiver.kt`, `service/BootReceiver.kt` |
| History সর্বোচ্চ ১০০ | `data/Daos.kt` (`enforceHistoryLimit`), `ui/HistoryFragment.kt` |
| Login/Signup বাদ, শুধু নাম/Import | `WelcomeActivity.kt`, `data/ProfileManager.kt` |
| Bug fix: delete করার পরও session চলতে থাকা | `service/FocusTimerService.kt` (`stopAndClear`), `ui/SessionsFragment.kt` (`deleteSession`) |

## যা Simplify করা হয়েছে

- **Schedule সময়** ঠিক সেকেন্ডে না হয়ে ১-২ মিনিট flexible — Android-এর "exact alarm" permission এড়াতে ইচ্ছাকৃতভাবে এভাবে রাখা হয়েছে (ব্যাটারি সাশ্রয়ী)।
- DB একটাই ফাইল (`focusguard.db`), কারণ এখন একটা ডিভাইসে একটাই প্রোফাইল। নাম আলাদাভাবে SharedPreferences-এ থাকে, তাই backup import করলে নাম বদলায় না।
- Social/Games প্রিসেট অ্যাপের নিজস্ব Android category + পরিচিত প্যাকেজ-নামের তালিকা মিলিয়ে কাজ করে — ১০০% সব অ্যাপ ধরতে নাও পারে, প্রয়োজনে ম্যানুয়ালি যোগ করা যাবে।
- Full-screen alarm lock screen-এর উপর দেখাতে পারে, কিন্তু device-ভেদে (OEM battery restriction) কিছুটা আচরণ ভিন্ন হতে পারে।

## সর্বশেষ আপডেট

- **Stay-in-app mode ("class" ব্যবহার)**: Session type-এ "Stay focused in one app" বেছে নিলে, সেই app থেকে বের হলেই reminder আসবে — distraction block করার বদলে একটা নির্দিষ্ট app-এ (যেমন ক্লাসের app) থাকতে উৎসাহ দেয়। `service/AppMonitorAccessibilityService.kt`, `service/AlertFirer.kt`।
- **সেকেন্ড-লেভেল টাইমিং**: blocked app-এ ঢোকার সময় এখন "1:30" (১ মিনিট ৩০ সেকেন্ড) বা শুধু "5" (৫ মিনিট) লেখা যায়। `TimeLimitOverlayActivity.kt`।
- **লাইভ countdown overlay**: টপ বার বা island (ক্যামেরার পাশে) স্টাইলে, Settings থেকে on/off ও স্টাইল বদলানো যায়। `service/FocusTimerService.kt` (`showOverlayIfEnabled`), Settings ট্যাব।
- **Bug fix**: "+ New focus session"-এ tap করলে যদি app বন্ধ হয়ে যাচ্ছে বলে মনে হয়, এটা ঠিক করার জন্য exact crash log (Logcat-এ "FATAL EXCEPTION" অংশ) লাগবে — কোডের স্ট্যাটিক রিভিউতে স্পষ্ট কারণ পাওয়া যায়নি। Android Studio-র Logcat ট্যাব থেকে বা `adb logcat *:E` দিয়ে সেই লাল stack trace অংশটা পাঠালে exact lineসহ ঠিক করে দেব।
- **Permission আবার আবার না চাওয়া**: আগে app চালু হওয়ার সময় সবসময় Permissions স্ক্রিনে পাঠাতো। এখন সব critical permission (Notification, Accessibility, Overlay) আগে থেকেই থাকলে সরাসরি Dashboard-এ চলে যাবে। `WelcomeActivity.kt`, `PermissionsActivity.criticalGranted()`।
- **নতুন logo**: আগের আইকনের বদলে navy শিল্ড + সাদা ফোকাস-রিং + টিল ক্রসহেয়ার, আপনার দেওয়া ডিজাইন অনুযায়ী হুবহু রিক্রিয়েট করা vector drawable। পুরো app-এর color theme ও navy/teal-এ আপডেট হয়েছে। `res/drawable/ic_launcher_*.xml`, `res/values(-night)/colors.xml`।

## পরের ধাপে যোগ করা যায়

- Dashboard-এ daily/weekly usage chart
- Pomodoro-type ready preset
- Streak tracking
