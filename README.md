# Focus Guard — Study Focus Android App

একটা offline Android app, যেটা distraction app (YouTube, Facebook, ইত্যাদি) খোলার সময় কতক্ষণ ব্যবহার করবেন তা জিজ্ঞেস করে, সময় শেষে reminder/alarm দেয়, এবং সব data local account file-এ রাখে।

## এই Project Open করবেন কীভাবে

1. [Android Studio](https://developer.android.com/studio) ইনস্টল করুন (ইন্টারনেট দরকার, Gradle dependency download করার জন্য)
2. `File → Open` দিয়ে এই `FocusGuard` ফোল্ডারটা খুলুন
3. Gradle sync শেষ হওয়া পর্যন্ত অপেক্ষা করুন (প্রথমবার কিছুক্ষণ সময় লাগতে পারে)
4. একটা Android ফোন (USB debugging অন) বা emulator কানেক্ট করে ▶ Run চাপুন

> এই sandbox-এ Android SDK বা ইন্টারনেট না থাকায় এখানে build/compile করে দেখানো সম্ভব হয়নি — কোডটা সঠিকভাবে লেখা, কিন্তু Android Studio-তে প্রথমবার sync করার সময় কোনো ছোটখাটো syntax ভুল থাকলে সেটা ঠিক করা লাগতে পারে।

## App প্রথমবার চালু করার পর

1. **Signup** করে account বানান (username + password)
2. Dashboard থেকে **"Enable Accessibility permission"** চাপুন → System Settings-এ গিয়ে Focus Guard অন করুন (এটা Android-এর নিজস্ব নিয়ম, user নিজে manually অন করতে হয়, hide করে রাখা যায় না — এটাই transparent approach)
3. **"+ New focus session"** দিয়ে একটা session বানান:
   - নাম, duration, reminder interval, repeat on/off, alert type
   - কোন কোন app watch/block করবেন বেছে নিন
4. Session **Activate** করুন
5. এখন থেকে বেছে নেওয়া app খুললেই popup আসবে — কত মিনিট ব্যবহার করবেন জিজ্ঞেস করবে, সময় শেষ হলে notification আসবে

## Feature → Code Mapping

| Feature                                                            | File                                            |
| ------------------------------------------------------------------ | ----------------------------------------------- |
| Blocked app detect করা                                             | `service/AppMonitorAccessibilityService.kt`     |
| "কত মিনিট?" popup                                                  | `TimeLimitOverlayActivity.kt`                   |
| Countdown + reminder/alarm                                         | `service/FocusTimerService.kt`                  |
| Session তৈরি (duration, interval, repeat, alert type, target apps) | `SessionSetupActivity.kt`                       |
| App list থেকে target app বাছাই                                     | `AppSelectionActivity.kt`                       |
| Account (signup/login, প্রতিটার আলাদা .db file)                    | `data/AccountManager.kt`, `data/AppDatabase.kt` |
| Dashboard (sessions, extra-time log)                               | `DashboardActivity.kt`                          |
| Backup/Restore folder বেছে নেওয়া (cloud sync compatible)          | `util/BackupHelper.kt`, `BackupActivity.kt`     |

## যা Simplify করা হয়েছে (বাস্তব Android সীমাবদ্ধতার কারণে)

- SQLite database সরাসরি একটা cloud folder (content:// URI)-তে রাখা Android-এ সম্ভব না — তাই প্রতিটা account-এর DB app-এর নিজের internal storage-এ `username.db` নামে থাকে (এটাই সত্যিকারের "আলাদা ফাইল"), আর **Export** বাটন দিয়ে সেই ফাইলটা যেকোনো folder-এ কপি করা যায়।
- Password SHA-256 + salt দিয়ে hash করে রাখা হয় — production-এর জন্য bcrypt/Argon2-এ upgrade করা ভালো।
- App blocking "soft" — user চাইলে আবার সময় চাইতে পারে (hard block না, impulsive scrolling আটকানোর জন্য friction তৈরি করে)।

## পরের ধাপে যোগ করা যায়

- Full-screen alarm UI (এখন শুধু notification)
- Dashboard-এ daily/weekly usage chart
- Pomodoro-type ready preset
- Streak tracking
