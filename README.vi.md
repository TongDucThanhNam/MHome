<div align="center">


# MHome

**Launcher không quảng cáo, siêu nhẹ cho Google TV & Android TV.**  
Giữ trọn giao diện tinh gọn của Google TV — loại bỏ hoàn toàn quảng cáo, mục thuê phim và rác hệ thống.

[![English](https://img.shields.io/badge/English-Read%20in%20English-4285F4?style=for-the-badge)](README.md)
[![Release](https://img.shields.io/github/v/release/TongDucThanhNam/MHome?include_prereleases&style=for-the-badge&color=7B8CFF)](https://github.com/TongDucThanhNam/MHome/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-4CAF50?style=for-the-badge)](LICENSE)
[![Android TV](https://img.shields.io/badge/Android%20TV-8.0%2B%20(API%2026)-00ACC1?style=for-the-badge)](#t%C6%B0%C6%A1ng-th%C3%ADch-thi%E1%BA%BFt-b%E1%BB%8B)

[Tính năng](#-tính-năng-nổi-bật) •
[Hiệu năng](#-hiệu-năng-đo-thực-tế) •
[Cài đặt](#-cài-đặt--cấu-hình) •
[Tương thích](#-tương-thích-thiết-bị) •
[Tự build](#-tự-build-từ-mã-nguồn) •
[Ủng hộ](#-ủng-hộ-tác-giả)

</div>

---

## ✨ Tính năng nổi bật

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>🚫 0 Quảng Cáo. 0 Rác Hệ Thống.</h3>
      Không hàng tài trợ, không mục thuê phim, không theo dõi. File APK chỉ <b>1,5 MB</b>, ăn <b>~54 MB RAM</b> và cuộn <b>~60 fps</b> trên TV RAM 2 GB.
    </td>
    <td width="50%" valign="top">
      <h3>📺 Chuẩn Kênh & Tiếp Tục Xem Android TV</h3>
      Đọc trực tiếp kênh và Watch Next theo chuẩn <code>TvProvider</code> — hiển thị nội dung từ các app TV của bạn mà Google TV gốc cố tình ẩn đi.
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>▶️ Xem tiếp YouTube cục bộ (0 Login, 0 API Key)</h3>
      Nghe thụ động <code>MediaSession</code> của YouTube TV ngay trên máy, bấm vào phát tiếp đúng giây đang xem dở bằng <b>app YouTube gốc</b> (ăn đủ Premium), kèm lối tắt 1 bấm vào <b>Lịch sử</b> & <b>Kênh đã đăng ký</b>.
    </td>
    <td width="50%" valign="top">
      <h3>🎮 Gán Nút Điều Khiển Tích Hợp Sẵn</h3>
      Đổi nút Netflix, Prime Video, YouTube hoặc bất kỳ phím thừa nào trên remote sang mở ứng dụng bạn muốn từ mọi màn hình — hỗ trợ ghi nhận trực tiếp phím bấm trên remote.
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>🧩 Tùy Biến Toàn Diện</h3>
      Sắp xếp ứng dụng, sắp xếp/ẩn hiện từng hàng nội dung, và chuyển nhanh ngõ vào HDMI/AV ngay trên thanh đầu trang.
    </td>
    <td width="50%" valign="top">
      <h3>⚡ Tối Ưu Cho TV Cấu Hình Thấp</h3>
      Cuộn hàng thuần GPU (<code>0,06 ms</code> layout/frame), khử FBO thừa, giải mã ảnh <code>RGB_565</code> đúng kích thước hiển thị và <b>0 frame khi đứng yên</b>.
    </td>
  </tr>
</table>

---

## ⚡ Hiệu năng đo thực tế

Đo trực tiếp trên **Xiaomi Google TV (`MiTV-MZTU0`, Android 14, RAM khả dụng 1,8 GB)**, bản Release + biên dịch AOT:

| Thước đo | Google TV gốc (`launcherx`) | **MHome** |
| :--- | ---: | ---: |
| **RAM (`TOTAL PSS`)** | ~124–167 MB (`launcherx` + `:coreservices`) | **52–60 MB** *(nhẹ hơn 3×)* |
| **Tốc độ cuộn D-pad (median)** | — | **~59,5 fps** (`16,8 ms`) |
| **Measure + Layout / frame** | — | **0,06 ms** |
| **GPU frame time (p50)** | — | **6 ms** |
| **Frame khi đứng yên (3s)** | — | **0 frame** |
| **Dung lượng APK** | — | **1,5 MB** |

---

## 📦 Cài đặt & Cấu hình

### 1. Tải & Cài APK
Tải bản mới nhất tại **[GitHub Releases](https://github.com/TongDucThanhNam/MHome/releases)** rồi cài qua ADB, LocalSend hoặc trình quản lý tệp trên TV:

```bash
adb connect <TV_IP>:5555
adb install -r MHome-v0.1.0-beta.apk
```

### 2. Cấp quyền
MHome sẽ tự hỏi quyền `READ_TV_LISTINGS` khi mở lần đầu. Các tính năng nâng cao (Xem tiếp YouTube & Gán nút điều khiển) bật nhanh qua ADB hoặc Cài đặt TV:

<details>
<summary><b>Bấm để xem lệnh cấp quyền</b></summary>

```bash
# Bắt buộc để đọc kênh & Tiếp tục xem:
adb shell pm grant com.eragear.mhome android.permission.READ_TV_LISTINGS

# Tùy chọn — Xem tiếp YouTube cục bộ (MediaSession):
adb shell cmd notification allow_listener com.eragear.mhome/com.eragear.mhome.data.youtube.YouTubeSessionService

# Tùy chọn — Gán nút điều khiển (AccessibilityService chỉ lọc phím, không quét UI):
adb shell settings put secure enabled_accessibility_services com.eragear.mhome/com.eragear.mhome.data.buttons.RemoteButtonService
adb shell settings put secure accessibility_enabled 1

# Tùy chọn — Biên dịch AOT native để đạt độ mượt tối đa:
adb shell cmd package compile -m speed -f com.eragear.mhome
```

> Để gán nút Netflix / Prime Video / YouTube: cuộn xuống cuối màn hình MHome → **Gán nút điều khiển** → **+ Ghi nhận nút từ điều khiển**, bấm nút trên remote và chọn ứng dụng muốn mở.

</details>

### 3. Đặt MHome làm Launcher mặc định (Nút Home)

MHome khai báo chuẩn `CATEGORY_HOME` của Android. Tuy nhiên, cả **Google TV** lẫn **Android TV** đều ẩn mục chọn Launcher mặc định và khóa launcher gốc ở `priority=2` (đã kiểm chứng trên cả Android 14 Google TV và Android 16 Android TV).

Để nút **Home** về thẳng MHome (không nháy màn hình, giải phóng ~124 MB RAM), tắt launcher gốc qua ADB (từ máy tính hoặc chạy trực tiếp trên TV bằng app **ADB TV**):

<details>
<summary><b>Trên Google TV</b> (Xiaomi Google TV, Chromecast with Google TV, Sony / TCL / Onn Google TV)</summary>

```bash
adb shell pm disable-user --user 0 com.google.android.apps.tv.launcherx
adb shell pm disable-user --user 0 com.google.android.tungsten.setupwraith
```

**Hoàn tác bất kỳ lúc nào (khôi phục Google TV gốc):**
```bash
adb shell pm enable com.google.android.apps.tv.launcherx
adb shell pm enable com.google.android.tungsten.setupwraith
```

> **Lưu ý thực tế (đã kiểm chứng trên Xiaomi Google TV Android 14):**
> 1. **Quên Wi-Fi 1 lần duy nhất:** Tắt `setupwraith` có thể làm TV quên mạng Wi-Fi đã nhập lúc cài TV lần đầu. Chỉ cần kết nối lại 1 lần trong **Cài đặt TV → Mạng & Internet**, sau đó khởi động lại sẽ giữ ổn định vĩnh viễn.
> 2. **Nút ứng dụng trên remote (vd nút YouTube):** Một số hãng (như Xiaomi) chuyển tiếp phím nóng qua `launcherx`. Nếu nút YouTube ngừng mở app sau khi tắt `launcherx`, chỉ cần vào **Gán nút điều khiển** → **+ Ghi nhận nút từ điều khiển** → bấm nút YouTube → chọn lại app **YouTube**.

</details>

<details>
<summary><b>Trên Android TV</b> (Nvidia Shield, Mi Box, Sony / TCL Android TV đời cũ)</summary>

```bash
adb shell pm disable-user --user 0 com.google.android.tvlauncher
```

**Hoàn tác bất kỳ lúc nào:**
```bash
adb shell pm enable com.google.android.tvlauncher
```

</details>

---

## 📱 Tương thích thiết bị

| Thiết bị | Hệ điều hành | Trạng thái | Ghi chú |
| :--- | :--- | :---: | :--- |
| **Xiaomi MiTV-MZTU0 (Google TV)** | Android 14 (API 34) | ✅ Đã kiểm chứng | Dùng hằng ngày, sống sót sau reboot, ~59,5 fps, ~54 MB PSS |
| **Android TV Emulator (x86_64)** | Android 16 (API 36) | ✅ Đã kiểm chứng | Bản Release chạy sạch (0 crash, 56,7 MB PSS, tự hạ cấp êm) |
| **Sony / TCL / Chromecast / Onn / Shield** | Android TV 8.0+ | 🧪 Beta cộng đồng | Dùng **+ Ghi nhận nút từ điều khiển** để học đúng mã phím remote |

---

## 🛠️ Tự build từ mã nguồn

Yêu cầu JDK 17 và Android SDK (`compileSdk 36`):

```bash
./gradlew :app:testDebugUnitTest   # Chạy 42 JVM unit tests
./gradlew :app:assembleRelease     # Build APK Release đã tối ưu R8
```

- Hướng dẫn đóng góp: [`AGENTS.md`](AGENTS.md)
- Tài liệu kỹ thuật: [`docs/architecture/overview.md`](docs/architecture/overview.md) · [`docs/platform/tvprovider.md`](docs/platform/tvprovider.md) · [`docs/platform/home-takeover.md`](docs/platform/home-takeover.md) · [`docs/decisions/`](docs/decisions/)

---

## 💜 Ủng hộ tác giả

MHome hoàn toàn miễn phí, mã nguồn mở và không quảng cáo. Nếu thấy hữu ích và muốn ủng hộ mình, bạn có thể đăng ký **GLM Coding Plan** qua link giới thiệu bên dưới:

> 🚀 **You’ve been invited to join the GLM Coding Plan!** Enjoy full support for Claude Code, Cline, and 20+ top coding tools — starting at just $18/month. Subscribe now and grab the limited-time deal!  
> 👉 **Join now:** https://z.ai/subscribe?ic=SGJGEJJ8DX

---

## 📄 Giấy phép

Phát hành theo giấy phép **[Apache License 2.0](LICENSE)**.  
Phông chữ đi kèm: Google Sans (SIL Open Font License 1.1, xem [`app/src/main/assets/licenses/GoogleSans-OFL.txt`](app/src/main/assets/licenses/GoogleSans-OFL.txt)).