# StreamApp: YouTube ভিডিও দেখার নেটিভ Android অ্যাপ (Kotlin + Jetpack Compose)

আসল YouTube কনটেন্ট আসে **অফিসিয়াল YouTube Data API v3** থেকে (তালিকা, সার্চ, কমেন্ট, বিবরণ),
আর ভিডিও চলে **YouTube IFrame Player API**-তে। নামে/লোগোতে YouTube ব্র্যান্ড ব্যবহার করা হয়নি।

## ১) API key নেওয়া (একবারের কাজ)
1. https://console.cloud.google.com → নতুন প্রজেক্ট
2. **APIs & Services → Library → "YouTube Data API v3" → Enable**
3. **Credentials → Create credentials → API key**
4. key-র **API restrictions** এ শুধু "YouTube Data API v3" বাছুন।

> সতর্কতা: key টা APK-র ভেতরে থাকে, কেউ চাইলে বের করে নিতে পারে। তাই restrict করুন
> এবং Cloud Console-এ কোটা অ্যালার্ট দিন। দিনে ১০,০০০ ইউনিট কোটা: search = ১০০, বাকিগুলো = ১।

## ২) GitHub দিয়ে APK বানানো
1. `StreamApp` ফোল্ডারের ভেতরের সব ফাইল একটা নতুন GitHub রিপোর **root**-এ আপলোড করুন
   (যাতে `settings.gradle.kts` ও `.github/` রিপোর একদম উপরে থাকে)।
2. রিপো → **Settings → Secrets and variables → Actions → New repository secret**
   নাম: `YOUTUBE_API_KEY`, মান: আপনার key।
3. **Actions → Build APK → Run workflow** (বা `main` এ push করলেই চলবে)।
4. শেষ হলে রানের পাতার **Artifacts → StreamApp-debug-apk** থেকে APK নামিয়ে ফোনে ইনস্টল করুন।

## লোকালি চালালে
`~/.gradle/gradle.properties` এ লিখুন: `YOUTUBE_API_KEY=আপনার_key`, তারপর Android Studio-তে Run।

## ফিচার
| ফিচার | কীভাবে |
|---|---|
| Home (ট্রেন্ডিং + ক্যাটাগরি চিপ) | `videos?chart=mostPopular` (region: BD, `YouTubeRepo.REGION`) |
| Search | `search` + `videos` |
| Watch: প্লেয়ার | IFrame API, YouTube-এর নিজস্ব কন্ট্রোল |
| Watch: বিবরণ, লাইক/ভিউ, কমেন্ট | `videos`, `commentThreads` |
| মিনি প্লেয়ার (অ্যাপের ভেতরে) | ব্যাক/নিচের তীর = মিনি, ট্যাপ = খোলা, X = বন্ধ |
| সিস্টেম PiP (অ্যাপের বাইরে) | Watch স্ক্রিনে ভিডিও চলা অবস্থায় Home চাপলে |
| Shorts ট্যাব | YouTube-এর নিজের Shorts পেইজ WebView-তে (m.youtube.com/shorts), key লাগে না; এখানে পরীক্ষা করা হয়নি |
| History / Search history | ডিভাইসে সংরক্ষিত (লগইন লাগে না) |
| Settings → Playback | PiP টগল, প্লেব্যাক গতি (প্লেয়ার সেটিংস) |

## যা নেই / শুধু ডিজাইন
- **Subscriptions (সাবস্ক্রিপশন ফিড), Library (Watch later/Liked), Login/Account:**
  এগুলো ব্যবহারকারীর Google অ্যাকাউন্ট (OAuth) লাগে। এখন শুধু ডিজাইন। Subscriptions-এ এখন ট্রেন্ডিং দেখায়।
- **ব্যাকগ্রাউন্ড প্লে:** YouTube-এর নীতিতে এমবেড প্লেয়ার আড়ালে চলতে পারে না, তাই বাদ।
- লাইক/সাবস্ক্রাইব/কমেন্ট করা: OAuth ছাড়া সম্ভব নয়; ওই বোতামগুলো ভিডিওটা YouTube অ্যাপে খোলে।
- Description-এর Google Lens, Transcript, Summarize বোতাম শুধু ডিজাইন।
- প্লেয়ারের Quality/Captions/Audio Track/Lock screen/Ambient/Stable volume/VR মেনু-আইটেম শুধু ডিজাইন; Playback speed, Loop, Sleep timer কাজ করে।
- ফুলস্ক্রিন বোতাম বন্ধ (`fs: 0`); এর জন্য আলাদা WebChromeClient লাগবে।

## সমস্যা হলে
- **"API key সেট করা নেই":** GitHub Secret / gradle.properties দেখুন।
- **Error 153 / 152 (প্লেয়ার কনফিগারেশন):** `PlayerHub.kt`-র `ORIGIN` ধ্রুবকে নিজের কোনো https ডোমেইন দিন।
- **Error 101/150:** ভিডিওর মালিক এমবেড বন্ধ রেখেছেন; "Open in YouTube" বোতাম আসে।
- **HTTP 403 quota:** দিনের কোটা শেষ, পরের দিন চলবে (সার্চ কম করুন)।

## নীতি/শর্ত
YouTube API Services Terms ও Developer Policies মেনে চলা আপনার দায়িত্ব। বিশেষ করে প্লেয়ারের উপর ওভারলে না
করা, প্লেয়ার/কন্ট্রোল না লুকানো, এবং আপনার অ্যাপ প্রকাশ করলে Privacy Policy রাখা।

## লগিং (AppLog)

- `Application.onCreate()`-এ `AppLog.init(this)`; ফাইল: `filesDir/applog/applog-YYYYMMDD.jsonl` (UTC, ৪ MB-তে নতুন অংশ)।
- ফ্লো: event → `EventRecorder` (পরিষ্কার + শেষ ৩০ সেকেন্ডের buffer) → `LogQueue` → `applog-writer` থ্রেড → JSONL। কলার থ্রেডে ডিস্কে লেখা হয় না।
- ডিস্কে যায়: WARN, ERROR, FATAL; ERROR-এর আগে একই correlationId/tag-এর সাম্প্রতিক ইভেন্ট (context) আগে লেখা হয়। DEBUG/INFO শুধু মেমরিতে।
- একই ত্রুটি বারবার হলে ১০ সেকেন্ডের জানালায় একটা `repeat` সারাংশ।
- কুকি/টোকেন/API key → `[REDACTED]`; URL → `url#<hash>`; IP → `ip#<hash>`।
- ৩ দিনের পুরনো ফাইল মুছে যায়, মোট সর্বোচ্চ ২০ MB। ক্র্যাশ (uncaught) ও Android 11+ এ আগের ক্র্যাশ/ANR কারণ লেখা হয়।
- ফাইল আনতে: `adb exec-out run-as com.example.streamapp cat files/applog/applog-YYYYMMDD.jsonl` (debug বিল্ড)।
- হোম (`HomeFeed`) ও ভিডিও পেজ (`VideoPage`) লোড ব্যর্থ হলে `ERROR` হিসেবে লেখা হয়।

## পেজ লোড

Activity → `HomeViewModel`/`VideoPageViewModel` → Repository → `HttpClient` (OkHttp, coroutine cancel ⇒ call cancel, শুধু নেটওয়ার্ক-ত্রুটিতে ২৫০ms পরে একবার retry)। হোম/ভিডিও পেজ WebView-তে লোড হয় না; ভিডিও চলে YouTube-এর IFrame প্লেয়ারে। ভিডিও পেজের সময়সীমা ৪৫ সেকেন্ড।

টেস্ট: `gradle testDebugUnitTest`
