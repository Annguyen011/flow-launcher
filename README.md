<div align="center">

# Flow Launcher

**Trình khởi chạy Android tối giản · Siêu nhẹ (2.4 MB) · Chuẩn tiếng Việt · Riêng tư tuyệt đối**

[![Android CI](https://github.com/Annguyen011/flow-launcher/actions/workflows/android-ci.yml/badge.svg)](https://github.com/Annguyen011/flow-launcher/actions/workflows/android-ci.yml)
![Release](https://img.shields.io/badge/release-v1.1.2-60A5FA?style=flat)
![Signed APK](https://img.shields.io/badge/signed%20APK-2.4%20MB-34D399?style=flat)
![Android](https://img.shields.io/badge/Android-8.0%20%E2%80%93%2015%20(API%2026%E2%80%9335)-A78BFA?style=flat)
![Tests](https://img.shields.io/badge/tests-21%2F21%20PASSED-22C55E?style=flat)
![Kotlin](https://img.shields.io/badge/Kotlin%20%2B%20Compose-Material%203-F472B6?style=flat)

<br/>

<img src="docs/screenshots/hero_showcase.jpg" alt="Flow Launcher v1.1.1 — Màn hình chính, Danh sách ứng dụng A-Z và Thẻ xếp lớp Gần đây" width="100%"/>

*Flow Launcher v1.1.1: Màn hình chính một tay tối giản + Thanh Recents bên trái · Danh sách ứng dụng A–Z siêu mượt với 65+ icon vector Lawnicons · Ngăn xếp ứng dụng gần đây dạng thẻ xếp lớp.*

### 🎬 Video Giới Thiệu Chính Thức (Tự phát trực tiếp · Bấm để xem bản Full HD 1080p có giọng Thái Sơn)

<a href="https://github.com/Annguyen011/flow-launcher/releases/download/v1.1.1/FlowLauncher-v1.1.1-Intro.mp4">
  <img src="docs/screenshots/flow_intro_preview.gif" alt="Flow Launcher v1.1.1 — Video Giới Thiệu Trực Tiếp" width="90%"/>
</a>

<br/>

👉 **[Xem / Tải bản Full HD 1080p có thuyết minh Thái Sơn (MP4 · 8.8 MB)](https://github.com/Annguyen011/flow-launcher/releases/download/v1.1.1/FlowLauncher-v1.1.1-Intro.mp4)**

</div>

---

## 🎨 5 Chủ Đề Độc Bản & Nghệ Thuật Icon Riêng Từng Theme

<div align="center">
<img src="docs/screenshots/themes_showcase.jpg" alt="5 Chủ đề Flow Launcher — Lucian Lab, Pure AMOLED, Nordic Frost, Tokyo Night, Snow White" width="100%"/>
</div>

| Theme | Phong cách | Thiết kế Icon đặc trưng |
|-------|------------|-------------------------|
| **Lucian Lab** | Obsidian · Swiss Minimal | Kính mờ smoked-graphite, ánh phản chiếu 45° & chấm định vị Thụy Sĩ |
| **Pure AMOLED** | Đen tuyệt đối `#000000` · Tiết kiệm pin OLED | Lõi đen sâu, viền kép hairline neon trắng-xanh |
| **Nordic Frost** | Arctic Slate · Xanh Bắc Âu dịu mắt | Dáng viên sỏi băng tròn mềm với ánh sáng băng đỉnh |
| **Tokyo Night** | Midnight · Cyberpunk Neon | Khối vát góc chéo (cut-corner), viền neon hồng→cyan & vân CRT mảnh |
| **Snow White** | Alabaster · Sáng sắc nét | Gạch sứ trắng mịn, giữ sắc màu tự nhiên & chấm xanh cobalt |

---

## 🎵 Live Now Playing Media · Thông Số Phần Cứng · Két Ứng Dụng Ẩn

<div align="center">
<img src="docs/screenshots/media_vault_showcase.jpg" alt="Live Media Card, Chip Thông Số Phần Cứng & Két Ứng Dụng Ẩn Bí Mật" width="100%"/>
</div>

---

## 🔍 Universal Search 2.0 · Theme Studio & Focus Profiles

<div align="center">
<img src="docs/screenshots/search_studio_showcase.jpg" alt="Universal Search 2.0, Máy Tính Nhanh & Theme Studio" width="100%"/>
</div>

---

## ✨ Toàn Bộ Chức Năng Của Flow Launcher v1.1.1

### 1. Màn Hình Chính & Điều Hướng Một Tay
- **Android Home Launcher thực thụ**: Hỗ trợ `ACTION_MAIN`, `CATEGORY_HOME`, `CATEGORY_DEFAULT`, `LauncherApps` API, tách biệt Personal & Work Profile, đặt làm mặc định qua `RoleManager.ROLE_HOME` (Android 10–15) và `ACTION_HOME_SETTINGS` (Android 8–9).
- **Màn hình chính thuần biểu tượng**: Đồng hồ tối giản (Digital Minimal, Digital Bold, Analog, 12h/24h, tùy chọn hiện giây), thanh dock kính mờ thuần icon, tùy chọn ẩn/hiện chữ dưới app và chữ ký bản quyền tinh gọn `© Annguyen011 · Flow`.
- **Smart Home Screen (100% Ngoại tuyến)**: Tự học thói quen mở app theo 4 khung giờ (Sáng · Ngày · Tối · Đêm) và đề xuất ứng dụng phù hợp ngay trên màn hình chính mà không cần Internet hay cloud AI.
- **Cụm Chip Thông Số Phần Cứng (Modular Telemetry)**: Tách riêng thành các chip kính mờ gọn gàng kèm biểu tượng (**RAM · Bộ nhớ trống · Nhiệt độ pin · Wi-Fi/4G**), chỉ đọc trên `Dispatchers.IO` khi đang mở màn hình (0% hao pin khi tắt màn hình).
- **Thẻ Phát Nhạc & Media Trực Tiếp (Live Now Playing)**: Tự động xuất hiện tức thì khi phát nhạc/video từ Spotify, YouTube, Zing MP3, TikTok... với ảnh bìa album 96×96, sóng equalizer 3 cột, nút Play/Pause/Trước/Sau, thanh tiến trình và chạm để mở thẳng app đang phát.
- **Thanh Ứng Dụng Đang Chạy Bên Trái + Thẻ Xếp Lớp (Layered Recents Deck)**: Chạm 1 phát vào thanh kính mờ bên trái để mở danh sách ứng dụng gần đây dạng thẻ xếp lớp, vuốt ngang trái/phải siêu mượt để gỡ bỏ, ghim ứng dụng hoặc mở Đa nhiệm hệ thống.
- **Thanh Kéo Chữ A–Z Siêu Mượt (0 Recomposition)**: Sử dụng `RecyclerView` gốc + `scrollProgressState` đọc trực tiếp trong `graphicsLayer` giúp thanh trượt & chữ cái sáng đồng bộ theo thời gian thực khi cuộn danh sách ứng dụng, hỗ trợ gom nhóm tiếng Việt có dấu (`Cài đặt` → `C`, `Đồng hồ` → `D`), thuận tay trái/phải và 4 kiểu hiển thị (*Danh sách · Lưu đồ Flowchart · Sơ đồ Diagram · Lưới Grid*).

### 2. Tìm Kiếm Toàn Năng (Universal Search 2.0)
- **Tìm ứng dụng tiếng Việt không dấu & viết tắt** (`cai dat`, `fb`, `yt`, `zl`) kèm fuzzy search sai chính tả — đạt tốc độ **< 100 ms** trên danh sách 500 ứng dụng.
- **Máy tính nhanh (Quick Calculator)**: Tính toán trực tiếp ngay ô tìm kiếm (ví dụ `125000 * 3 + 50000` → `= 425,000`).
- **Tìm Danh bạ (tùy chọn `READ_CONTACTS`)**: Có nút **Gọi** và **Nhắn tin** ngay trong kết quả tìm kiếm.
- **Tìm App Shortcuts & Cài đặt hệ thống**: Nhảy thẳng tới Wi-Fi, Bluetooth, Pin, Màn hình, Âm thanh, Bộ nhớ, Bảo mật, Nhà phát triển... theo cả tiếng Việt & tiếng Anh.

### 3. Cá Nhân Hóa Chuyên Sâu
- **65+ Biểu Tượng Vector Lawnicons (Apache 2.0)**: Tích hợp sẵn cho 241+ package phổ biến tại Việt Nam & toàn cầu (`Zalo`, `Momo`, `Shopee`, `Grab`, `Facebook`, `YouTube`, `Notion`, `ChatGPT`, app hệ thống OPPO/Android...).
- **Smart Icon Engine**: 4 phong cách đồng nhất (**Glass · Monochrome · Outline · Material You**) + hỗ trợ Icon Pack bên thứ ba (`appfilter.xml`).
- **Theme Studio**: Tự phối màu nền/thẻ/nhấn/chữ với khung xem trước trực tiếp, **Xuất / Nhập file `.json`** qua Storage Access Framework và **Chia sẻ** trực tiếp.
- **Focus Mode Nâng Cao (Học tập · Làm việc · Giải trí · Ngủ)**: Mỗi chế độ có **danh sách ứng dụng, bộ widget và theme riêng**, lọc nhất quán trên Home, All Apps, Search, Đề xuất, Recents và Thư mục.
- **Widget Thực Tế & Widget Stacks**: `AppWidgetHost` lưu trạng thái bằng `SavedStateHandle`, hỗ trợ vuốt chuyển widget trong cùng một stack, thay đổi chiều cao, cùng widget Lịch & Thời tiết (Open-Meteo ngoại tuyến có cache).

### 4. Bảo Mật, Quyền Riêng Tư & Két Ứng Dụng Ẩn
- **Két Ứng Dụng Ẩn Bí Mật (Stealth Vault)**:
  - Không có nút công khai trong Cài đặt — mở bí mật bằng **7 chạm nhanh** vào dòng phiên bản `Flow Launcher v1.1.1` ở cuối *Cài đặt → Hệ thống & Sao lưu*.
  - Bảo vệ bằng **mã PIN 4–6 số mã hóa SHA-256 có salt** (không bao giờ lưu dạng chữ thường hay xuất vào Backup JSON).
  - **Tự động khóa ngay lập tức** khi vuốt về Home hoặc tắt màn hình (`ON_PAUSE`).
  - **Mở không lưu vết**: Không ghi vào Gần đây, không hiện trong Tìm kiếm, Đề xuất hay Thư mục.
  - **Tự ẩn & dọn sạch thông báo** của ứng dụng ẩn (khi bật Quyền thông báo) + nút **Khiên 1 chạm** mở nhanh trang Quyền Tệp / Buộc dừng chính thức của Android.
- **Bảo vệ Thông báo & OTP mặc định bật**: Tự che nội dung OTP/2FA và nội dung nhạy cảm khi khóa màn hình, hỗ trợ trả lời trực tiếp (`RemoteInput`), không ghi log, không gửi dữ liệu ra Internet.
- **Sao lưu & Khôi phục An Toàn (Room DB v2 `MIGRATION_1_2`)**: Giới hạn stream 1.5 MB, xem trước nội dung backup, chọn **Ghi đè / Gộp**, tự tạo bản sao lưu an toàn trước khi khôi phục và rollback giao dịch nếu gặp lỗi.
- **Tối ưu đặc biệt cho OPPO CPH2083 (Android 9) & itel P55s (90Hz)**: Hình nền `RGB_565` tiết kiệm 50% RAM GPU, tự chọn tần số quét 90Hz/120Hz (Android 11+), hỗ trợ tràn viền tai thỏ/đục lỗ và hướng dẫn chống tắt nền cho OPPO / itel / Xiaomi / Samsung / Vivo.

---

## 📊 Thông Số Đo Thực Tế (v1.1.2)

| Chỉ số | Kết quả đo thực tế | Ghi chú |
|--------|--------------------|---------|
| Signed Release APK (R8 + shrinkResources) | **2.4 MB** | `FlowLauncher-v1.1.2-release-signed.apk` (APK Signature v2 + v3) |
| Signed Release AAB (`bundleRelease`) | **5.2 MB** | `FlowLauncher-v1.1.2-release.aab` |
| Unit Tests (`./gradlew test`) | **21 / 21 PASSED** | Chạy trên cả Debug & Release |
| Strict Android Lint (`./gradlew lint`) | **0 lỗi** | `abortOnError = true`, `checkReleaseBuilds = true` |
| Tìm kiếm 500 ứng dụng tiếng Việt | **< 100 ms** | Chuẩn hóa tiếng Việt 1-pass không cấp phát Regex |
| RAM thực tế (OPPO CPH2083, Signed Release APK) | **Java Heap 4.3 MB · Total PSS 63 MB** | Nâng cấp đè `v1.1.1 → v1.1.2` thành công · 0 crash |

---

## ⬇️ Tải Về & Cài Đặt

Tải trực tiếp tại **[GitHub Releases v1.1.2](https://github.com/Annguyen011/flow-launcher/releases/tag/v1.1.2)**:
- **`FlowLauncher-v1.1.2-release-signed.apk` (2.4 MB)** — Khuyên dùng. Đã ký **APK Signature Scheme v2 + v3** trùng khớp chữ ký `v1.0.0` / `v1.1.1` (`SHA-256: f14d0ad0...599bf6`), cài mới hoặc **cập nhật đè trực tiếp không mất dữ liệu**.
- **`FlowLauncher-v1.1.2-debug.apk` (19 MB)** — Bản Debug cho kiểm thử ADB.
- **`FlowLauncher-v1.1.2-release.aab` (5.2 MB)** — Gói Android App Bundle đã ký.
- **`SHA256SUMS.txt`** — Mã kiểm tra toàn vẹn tệp.

---

## 🛠️ Hướng Dẫn Build Trên Fedora Linux & Cài Qua ADB

```bash
export JAVA_HOME=~/Android/jdk-17
export ANDROID_HOME=~/Android/Sdk
export PATH="$ANDROID_HOME/platform-tools:$PATH"

# Build, Test & Lint
./gradlew test lint assembleRelease bundleRelease

# Cài trực tiếp lên điện thoại qua USB Debugging
adb install -r app/build/outputs/apk/release/app-release.apk
adb shell am start -n com.flow.launcher/.MainActivity
```

### Cấu Hình Ký Release (Không Commit Keystore Lên Git)
Thiết lập biến môi trường `FLOW_KEYSTORE_PATH`, `FLOW_KEYSTORE_PASSWORD`, `FLOW_KEY_ALIAS`, `FLOW_KEY_PASSWORD` hoặc tạo file `keystore.properties` (đã nằm trong `.gitignore`):
```properties
storeFile=/path/to/flow-release.jks
storePassword=***
keyAlias=flow-release
keyPassword=***
```

---

## 📚 Tài Liệu Kỹ Thuật
- [AUDIT_REPORT.md](AUDIT_REPORT.md) · [ARCHITECTURE.md](ARCHITECTURE.md) · [FEATURES.md](FEATURES.md)
- [PERFORMANCE_REPORT.md](PERFORMANCE_REPORT.md) · [TEST_REPORT.md](TEST_REPORT.md)
- [SECURITY.md](SECURITY.md) · [PRIVACY.md](PRIVACY.md) · [ROADMAP.md](ROADMAP.md) · [CHANGELOG.md](CHANGELOG.md)

## Ghi Nhận & Bản Quyền
- Tác giả: **© Annguyen011** ([github.com/Annguyen011/flow-launcher](https://github.com/Annguyen011/flow-launcher))
- Bộ icon vector monochrome tích hợp từ [Lawnicons](https://github.com/LawnchairLauncher/lawnicons) (**Apache License 2.0**).
- Dữ liệu thời tiết tùy chọn từ [Open-Meteo.com](https://open-meteo.com/).
