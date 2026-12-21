<div align="center">

# MHome

### Màn hình chính không quảng cáo cho Google TV và Android TV

**Giữ nét đẹp của Google TV, bỏ hết quảng cáo. MHome là launcher chỉ 1,5 MB, hiện các kênh và hàng Tiếp tục xem mà app của bạn đã phát hành sẵn, thêm Xem tiếp YouTube cục bộ không cần đăng nhập hay API key, và chỉ tốn 52–54 MB RAM trong khi màn hình chính gốc tốn 136–167 MB.**

[![English](https://img.shields.io/badge/English-Read%20in%20English-4285F4)](README.md)
[![Release](https://img.shields.io/github/v/release/TongDucThanhNam/MHome?include_prereleases&color=7B8CFF)](https://github.com/TongDucThanhNam/MHome/releases)
[![License](https://img.shields.io/badge/license-Apache--2.0-4CAF50)](LICENSE)
[![Android TV](https://img.shields.io/badge/Android%20TV-8.0%2B%20(API%2026)-00ACC1)](#chạy-trên-thiết-bị-nào)
[![APK](https://img.shields.io/badge/APK-1.5%20MB-7B8CFF)](https://github.com/TongDucThanhNam/MHome/releases)
[![RAM](https://img.shields.io/badge/RAM-52%E2%80%9354%20MB-7B8CFF)](#benchmark)

[Vì sao nên dùng](#vì-sao-nên-dùng-mhome) · [MHome hiện gì](#mhome-hiện-gì) · [Chạy trên thiết bị nào](#chạy-trên-thiết-bị-nào) · [Bắt đầu nhanh](#bắt-đầu-nhanh) · [Tính năng](#tính-năng) · [Benchmark](#benchmark) · [Câu hỏi thường gặp](#câu-hỏi-thường-gặp) · [Tài liệu](#tài-liệu)

<img src="docs/assets/screenshot-home.webp" alt="MHome làm màn hình chính: thanh trên cùng với tìm kiếm, hai tab, nguồn vào và cài đặt; hero của một video xem trong app YouTube chính thức, kèm thời gian còn lại và nút xem tiếp; phía trên là phần đầu của hàng Tiếp tục xem" width="880">

<sub>MHome làm màn hình chính mặc định trên máy ảo Android TV. Video được phát trong app YouTube chính thức và được MHome ghi nhận cục bộ, nên thẻ biết còn bao nhiêu và mở lại đúng giây.</sub>

</div>

## Vì sao nên dùng MHome?

- **Màn hình chính gốc có chương trình riêng, MHome thì không.** Launcher của Google TV nhét phim thuê và app đối tác vào các hàng chính; gỡ app cũng không hết, vì chính launcher phục vụ chúng. MHome không quảng cáo, không hàng tài trợ, không analytics.
- **Hiện đúng những gì app của bạn đã phát hành.** App Android TV phát hành kênh và mục Tiếp tục xem qua API TvProvider chuẩn. Màn hình chính gốc của Google TV bỏ qua dữ liệu đó với các app ngoài chương trình đối tác. MHome đọc nó, nên app nào làm đúng chuẩn có ngay hàng của mình, không cần tích hợp hay plugin ([ADR 0001](docs/decisions/0001-standard-tvprovider-over-plugin.md)).
- **Xem tiếp YouTube, không cần đăng nhập.** YouTube cho Android TV không phát hành mục Tiếp tục xem nào, nên MHome nghe media session của app YouTube ngay trên TV và biến video đang xem dở thành thẻ tiếp tục đúng giây trong app chính thức, giữ nguyên Premium. Không đăng nhập Google, không API key; mỗi video chỉ có một lần tra ẩn danh ([ADR 0004](docs/decisions/0004-youtube-media-session-watch-next.md)).
- **Nhẹ RAM.** 52–54 MB khi màn hình chính đang hiện, so với 136–167 MB cho hai tiến trình của launcher gốc trên cùng một TV. Các hàng cuộn với trung vị 16,8 ms mỗi frame (59,5 fps) trên TV 2 GB, trong khi bản MHome đầu tiên theo bố cục stock chỉ đạt 32 fps ([benchmark](#benchmark)).
- **Sắp xếp theo ý bạn.** Di chuyển app, di chuyển hoặc ẩn hàng, gán một phím remote cho bất kỳ app nào, chuyển nguồn vào HDMI/AV ngay trên thanh trên cùng.
- **Đảo ngược được.** Cho nút Home mở MHome chỉ cần một lệnh ADB, và đưa màn hình gốc trở lại cũng vậy.

## MHome hiện gì?

| Trên TV của bạn | MHome hiện thế nào |
| --- | --- |
| Kênh mà một app phát hành lên TvProvider (preview program) | Mỗi kênh một hàng, các mục giữ thứ tự app đã xếp. Thẻ lấy hình dáng từ ảnh: 16:9, poster hoặc vuông |
| Tiếp tục xem (các hàng Watch Next) | Hàng "Tiếp tục xem" có thanh tiến độ và thời gian còn lại, mới nhất đứng đầu |
| YouTube cho Android TV | Lấy trạng thái phát từ media session: thẻ Tiếp tục xem mở lại trong app chính thức, kèm lối tắt "Lịch sử YouTube" và "Kênh đã đăng ký" |
| App có mục mở trên TV | "Ứng dụng của bạn": icon tròn hoặc banner TV, theo thứ tự bạn sắp |
| Nguồn vào HDMI và AV | Nút "Nguồn vào" trên thanh trên cùng |
| Bất kỳ phím nào trên remote | Mở bất kỳ app nào từ mọi nơi, sau khi gán trong "Gán nút điều khiển" |

App không phát hành gì thì không có hàng. MHome không tự thêm nội dung và không lấy danh mục từ đâu.

## Chạy trên thiết bị nào

| Thiết bị | Hệ điều hành | Trạng thái | Ghi chú |
| --- | --- | --- | --- |
| Xiaomi MiTV-MZTU0 (Google TV) | Android 14 (API 34) | ✅ Đã kiểm chứng | Dùng hằng ngày; takeover Home sống sót sau khi khởi động lại; 59,5 fps; 52–54 MB PSS |
| Máy ảo Android TV (x86_64) | Android 16 (API 36) | ✅ Đã kiểm chứng | Bản release chạy không crash; takeover Home bằng lệnh cho Android TV bên dưới |
| Sony, TCL, Chromecast with Google TV, Onn, Nvidia Shield, Mi Box | Android TV 8.0+ | 🧪 Chưa thử ở đây | Cùng đường dẫn mã; hãy báo lại với model của bạn |

Tối thiểu là Android 8.0 (API 26), phiên bản đầu tiên có kênh xem trước. Chuỗi giao diện của `v0.1.1-beta` hiện là tiếng Việt; đa ngôn ngữ đang trong kế hoạch.

## Bắt đầu nhanh

### Cài đặt bằng AI agent

Dán đoạn này vào Claude Code, Codex, Cursor hoặc bất kỳ coding agent nào trên máy tính cùng mạng với TV. Nó làm luôn bước 1 và 2 bên dưới, và hỏi trước khi làm bước 3:

```text
Cài MHome lên TV Android của tôi qua ADB. Nếu tôi chưa đưa địa chỉ IP của TV thì hỏi tôi; nếu máy
thiếu `adb` hoặc TV chưa bật debugging thì dừng lại và báo tôi.
1. Chạy `adb connect <IP>:5555`, rồi `adb shell getprop ro.build.version.release`, và xác nhận
   thiết bị trả lời là Android TV hoặc Google TV chạy Android 8.0 trở lên.
2. Tải https://github.com/TongDucThanhNam/MHome/releases/download/v0.1.1-beta/MHome-v0.1.1-beta.apk
   và kiểm tra SHA-256 của tệp là
   05b3b33cd5d561a4d3be32bbc2d8ff223e9e2a5cf7a80fbb6a38f1a98b816585. Nếu khác thì dừng lại và báo tôi.
3. Cài bằng `adb install -r MHome-v0.1.1-beta.apk`. Nếu lỗi INSTALL_FAILED_UPDATE_INCOMPATIBLE
   thì trên TV đang có bản ký bằng khóa khác: báo tôi trước khi gỡ nó ra.
4. Cấp những quyền MHome cần cho các hàng nội dung và cho Tiếp tục xem YouTube:
   `adb shell pm grant com.eragear.mhome android.permission.READ_TV_LISTINGS`
   `adb shell cmd notification allow_listener com.eragear.mhome/com.eragear.mhome.data.youtube.YouTubeSessionService`
5. Mở bằng `adb shell am start -n com.eragear.mhome/.HomeActivity` và gửi tôi ảnh chụp màn hình
   (`adb exec-out screencap -p > mhome.png`).
6. Hỏi tôi có muốn MHome giữ nút Home không. Chỉ khi tôi đồng ý: làm theo
   https://github.com/TongDucThanhNam/MHome/blob/main/README.vi.md#3-cho-nút-home-mở-mhome,
   đọc cho tôi các lệnh hoàn tác cho TV của tôi trước, rồi chạy khối lệnh đúng loại TV và kiểm
   tra nút Home đã mở MHome. Không tắt gói nào ngoài những gói được liệt kê ở đó.
Nếu tôi không đồng ý ở bước 6, không đổi ứng dụng mà nút Home mở và không tắt bất kỳ ứng dụng
hệ thống nào.
```

Đoạn này cài một ứng dụng và cấp cho nó hai quyền. Không có gì khác trên TV thay đổi cho tới khi bạn đồng ý ở bước 6: việc đổi nút Home gồm hai lệnh, mỗi lệnh có một lệnh hoàn tác.

### 1. Cài đặt

Tải APK tại **[GitHub Releases](https://github.com/TongDucThanhNam/MHome/releases)** rồi cài qua ADB, hoặc bằng trình quản lý tệp bất kỳ trên TV:

```bash
adb connect <TV_IP>:5555
adb install -r MHome-v0.1.1-beta.apk
```

#### Hoặc cài ngay trên TV bằng Downloader

Không cần máy tính: ứng dụng [Downloader](https://www.aftvnews.com/downloader/) trên TV tự tải APK về.

1. Cài **Downloader** từ kho ứng dụng của TV, rồi cho phép *Cài đặt → Ứng dụng → Quyền và hạn chế (hoặc Ứng dụng) → Downloader → Cài ứng dụng không xác định*.
2. Trong Downloader, nhập mã số **4625644** (liên kết ngắn [aftv.news/4625644](http://aftv.news/4625644), tạo bằng [trình rút gọn](https://go.aftvnews.com/) chính chủ của Downloader; URL đã gửi sẽ bị hiển thị công khai). Nó luôn trỏ tới APK của bản phát hành mới nhất:

   ```
   github.com/TongDucThanhNam/MHome/releases/latest/download/MHome-latest.apk
   ```

3. Downloader tải xong sẽ hỏi cài đặt — xác nhận là MHome lên TV. Sau đó cấp quyền theo bước 2 bên dưới.

### 2. Cấp quyền

MHome xin quyền `READ_TV_LISTINGS` khi mở lần đầu; đó là quyền duy nhất cần cho kênh và Tiếp tục xem. Các tính năng tùy chọn bật bằng ADB, hoặc từ Cài đặt của TV:

```bash
# Xem tiếp YouTube cục bộ: đọc media session của app YouTube
adb shell cmd notification allow_listener com.eragear.mhome/com.eragear.mhome.data.youtube.YouTubeSessionService

# Gán nút điều khiển: AccessibilityService chỉ lọc phím, không đọc màn hình
adb shell settings put secure enabled_accessibility_services com.eragear.mhome/com.eragear.mhome.data.buttons.RemoteButtonService
adb shell settings put secure accessibility_enabled 1

# Tùy chọn: biên dịch trước (AOT) để cuộn mượt nhất
adb shell cmd package compile -m speed -f com.eragear.mhome
```

Để gán một phím: xuống cuối MHome → **Gán nút điều khiển** → **+ Ghi nhận nút từ điều khiển**, bấm phím trên remote, rồi chọn app.

### 3. Cho nút Home mở MHome

MHome khai báo intent `HOME` chuẩn của Android, nhưng Google TV và Android TV ẩn mục chọn launcher trong Cài đặt và giữ màn hình chính của họ ở ưu tiên cao nhất (đã kiểm chứng trên Android 14 Google TV và Android 16 Android TV). Gán vai trò Home qua ADB báo thành công mà không thay đổi gì. Cách có tác dụng là tắt launcher gốc.

<details open>
<summary><strong>Trên Google TV</strong> (Xiaomi, Chromecast with Google TV, Sony, TCL, Onn)</summary>

```bash
adb shell pm disable-user --user 0 com.google.android.apps.tv.launcherx
adb shell pm disable-user --user 0 com.android.tungsten.setupwraith
```

Lệnh thứ hai giữ cho màn hình cài đặt của Google TV không chiếm nút Home.

</details>

<details>
<summary><strong>Trên Android TV</strong> (Nvidia Shield, Mi Box, Sony và TCL đời cũ)</summary>

```bash
adb shell pm disable-user --user 0 com.google.android.tvlauncher
```

</details>

**Hoàn tác bất kỳ lúc nào:**

```bash
# Google TV
adb shell pm enable com.google.android.apps.tv.launcherx
adb shell pm enable com.android.tungsten.setupwraith

# Android TV
adb shell pm enable com.google.android.tvlauncher
```

> **Đã gặp trên Xiaomi Google TV sau bước này:**
> 1. **Wi-Fi bị quên đúng một lần.** Kết nối lại trong *Cài đặt TV → Mạng & Internet*; từ đó giữ nguyên sau mọi lần khởi động.
> 2. **Các nút app trên remote có thể im lặng.** Một số TV chuyển phím YouTube và Netflix qua launcher gốc. Gán lại trong MHome → **Gán nút điều khiển**.

## Tính năng

| Tính năng | Ở đâu | Ghi chú |
| --- | --- | --- |
| Kênh từ app | Màn hình chính | Mỗi kênh một hàng; app không phát hành thì không thêm gì |
| Tiếp tục xem | Hàng "Tiếp tục xem" | Thanh tiến độ và thời gian còn lại, từ mọi app phát hành Watch Next |
| Xem tiếp YouTube cục bộ | Hàng "Tiếp tục xem" | Cần cấp quyền notification listener; mở lại trong app YouTube chính thức, giữ nguyên Premium |
| Lịch sử và Kênh đã đăng ký YouTube | Hàng "Tiếp tục xem" | Mỗi thứ một cú bấm, cho video bắt đầu trên điện thoại hoặc máy tính |
| Sắp xếp lại app | Giữ OK trên một app → *Di chuyển*, hoặc ô "Sắp xếp lại" | Thứ tự giữ nguyên sau khi khởi động lại |
| Sắp xếp và ẩn hàng | Giữ OK trên một thẻ, hoặc "Tùy chỉnh danh sách" ở cuối — bảng liệt kê mọi hàng kèm nút ▲▼ để đổi chỗ, OK để ẩn hoặc hiện | Hàng đã ẩn vẫn có trong bảng; mỗi thay đổi được lưu ngay |
| Gán nút điều khiển | "Gán nút điều khiển" ở cuối | Học phím trực tiếp từ remote; mở bất kỳ app nào từ mọi nơi |
| Nguồn vào HDMI và AV | "Nguồn vào" trên thanh trên cùng | Chuyển sang nguồn vào qua HDMI/AV |
| Tìm kiếm và cài đặt | Thanh trên cùng | Lớp tìm kiếm của hệ thống và Cài đặt TV |
| Tối ưu cho TV 2 GB | | Hàng di chuyển bằng GPU với 0,06 ms layout mỗi frame, ảnh giải mã đúng kích thước hiển thị bằng `RGB_565`, và màn hình đứng yên không vẽ frame nào |

## Benchmark

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/assets/benchmark-dark-vi.svg">
  <img src="docs/assets/benchmark-light-vi.svg" alt="RAM của Google TV gốc và của MHome trên cùng một Xiaomi Google TV. Google TV gốc, launcherx cộng coreservices: lần đo 1, 136 MB; lần đo 2, 167 MB. MHome: bản phát hành đầu, lần đo 1, 63 đến 73 MB; bản hiện tại, lần đo 2, 52 đến 54 MB." width="880">
</picture>

Hai launcher được đo trên cùng một Xiaomi Google TV (Android 14, 1,8 GB RAM khả dụng) ngày 2026-12-13, với bản release và launcher đang hiện trên màn hình: `adb shell dumpsys meminfo` cho RAM, `dumpsys gfxinfo` cho thời gian frame. RAM là con số so sánh trực tiếp duy nhất: chưa đo thời gian frame của launcher gốc, nên ở đây không có so sánh fps. Số đo của MHome là khoảng, và thanh dừng ở mức trên của khoảng.

| Thước đo | Google TV gốc (`launcherx` + `:coreservices`) | **MHome** |
| :--- | ---: | ---: |
| **RAM (`TOTAL PSS`), màn hình chính đang hiện** | 145 MB + 22 MB = **167 MB** | **52–54 MB** (Native 22 MB, Dalvik 10 MB) |
| RAM, một lần đo khác trong ngày | 110 MB + 26 MB = 136 MB | 63–73 MB (bản phát hành đầu) |
| **Khoảng cách frame khi cuộn (trung vị)** | chưa đo | **16,8 ms (59,5 fps)** |
| **Thời gian frame, p50 / p90** | chưa đo | **28 / 48 ms** (GPU p50: **6 ms**) |
| **Frame giật** | chưa đo | **16,8 %** |
| **Measure + layout mỗi frame** | chưa đo | **0,06 ms** |
| **Frame khi đứng yên (3 giây)** | chưa đo | **0** |
| **Dung lượng APK** | — | **1,5 MB** |

Độ mượt của MHome đi tới đó trong ba lượt cùng một ngày: 32 fps, rồi 46, rồi 59,5, với công việc layout mỗi frame giảm từ 13 ms xuống 0,06 ms. Các lệnh đo, lịch sử từng bản và những gì còn mở nằm trong [`docs/workflows/build-and-device.md`](docs/workflows/build-and-device.md).

## Câu hỏi thường gặp

<details>
<summary><strong>Các hàng lấy nội dung từ đâu?</strong></summary>

Chỉ từ app đã cài, qua chuẩn của Android TV: app phát hành một kênh kèm preview program, hoặc một mục Tiếp tục xem, và MHome đọc bằng quyền `READ_TV_LISTINGS`. MHome không có danh mục riêng, không scrape và không plugin cho từng app. App không phát hành gì thì không có hàng.

</details>

<details>
<summary><strong>MHome có gửi gì đi đâu không?</strong></summary>

Không analytics, không báo crash, không tài khoản. Chỉ hai loại yêu cầu rời khỏi TV: ảnh mà các app phát hành làm art, và nếu bạn bật Xem tiếp YouTube, một yêu cầu ẩn danh cho mỗi video đã ghi nhận tới trang tìm kiếm công khai của YouTube, để tìm ID video. Yêu cầu đó không mang cookie, không đăng nhập, không API key. Khi chưa cấp quyền notification listener, phần ghi nhận YouTube đứng yên, và chỉ có ảnh được tải.

</details>

<details>
<summary><strong>Vì sao YouTube được đối xử đặc biệt?</strong></summary>

YouTube cho Android TV phát hành kênh nhưng không có mục Tiếp tục xem nào (kiểm tra ngày 2026-12-13, phiên bản 5.30.340), còn hàng Tiếp tục xem của Google chỉ nhận app trong chương trình chỉ định trước. Vì vậy MHome nghe media session của app YouTube trên TV, nhớ bạn dừng ở đâu, và mở video đúng giây đó trong app chính thức. Nó chỉ thấy video xem trên TV đó; video bắt đầu trên điện thoại hoặc máy tính cách một cú bấm qua "Lịch sử YouTube".

Một số TV không có hàng YouTube nào: bản 8.03.302 chỉ phát hành trên thiết bị có tính năng Google TV `com.google.android.feature.AMATI_EXPERIENCE` (máy ảo Android TV không có, kiểm tra 2026-12-21). Ở đó, hàng Tiếp tục xem của MHome là hàng YouTube duy nhất.

</details>

<details>
<summary><strong>Vì sao một app không có hàng?</strong></summary>

Nhiều khả năng vì app đó không phát hành gì qua API chuẩn. Nhiều app lớn bỏ qua kênh trên Google TV vì họ dùng chương trình Engage của Google, mà launcher bên thứ ba không đọc được. App cũng có thể đánh dấu hàng ẩn với app khác; MHome tôn trọng điều đó.

</details>

<details>
<summary><strong>Vì sao cần ADB để đổi màn hình chính?</strong></summary>

Google TV và Android TV ẩn mục chọn launcher trong Cài đặt. MHome vẫn mở được từ danh sách app của launcher gốc mà không cần ADB, nhưng nút Home sẽ tiếp tục mở màn hình gốc cho tới khi launcher gốc bị tắt bằng lệnh duy nhất ở trên.

</details>

<details>
<summary><strong>Khi Google bỏ API Watch Next thì sao?</strong></summary>

Google kết thúc hỗ trợ API Watch Next cũ vào nửa sau năm 2027. App nào ngừng phát hành sẽ mất thẻ Tiếp tục xem; MHome sẽ không tự chế một giao thức riêng để thay thế ([ADR 0001](docs/decisions/0001-standard-tvprovider-over-plugin.md)).

</details>

<details>
<summary><strong>Vì sao giao diện bằng tiếng Việt?</strong></summary>

Bản phát hành đầu tiên dùng chuỗi tiếng Việt. Đa ngôn ngữ đang trong kế hoạch; trước đó, bố cục là bố cục của Google TV gốc nên dễ tìm đường.

</details>

## Tài liệu

| Tài liệu | Nội dung |
| --- | --- |
| [`AGENTS.md`](AGENTS.md) | Bản đồ của repo: quy tắc, lệnh, nơi mọi thứ nằm |
| [Tầm nhìn](docs/product/vision.md) và [lộ trình](docs/product/roadmap.md) | Vì sao MHome tồn tại, dành cho ai, không làm gì, các mốc |
| [TvProvider](docs/platform/tvprovider.md) | Cách đọc kênh và Tiếp tục xem: quyền, quy tắc hàng, deep link, một TV thật đã phát hành gì |
| [Takeover Home](docs/platform/home-takeover.md) | Trở thành màn hình chính mặc định, nút Home, phục hồi |
| [Ngôn ngữ thiết kế](docs/design/design-language.md) | Kích thước, màu, focus, chuyển động, các trạng thái header |
| [Build và thiết bị](docs/workflows/build-and-device.md) | Build, cài, gỡ lỗi, đo RAM và độ mượt |
| [Kiến trúc](docs/architecture/overview.md) | Các lớp và cách trạng thái chảy tới UI |
| [Các quyết định](docs/decisions/) | ADR 0001–0004: API chuẩn, Coil, bố cục stock, media session YouTube |
| [`demo/index.html`](demo/index.html) | Prototype HTML của giao diện cũ; quy tắc hàng phản chiếu `TvRows.kt` |

## Đóng góp

Báo lỗi sẽ hữu ích nhất khi nêu rõ model TV, phiên bản Android và điều bạn mong đợi: [mở một issue](https://github.com/TongDucThanhNam/MHome/issues/new). Rất hoan nghênh pull request. `AGENTS.md` là bản đồ, và mọi quy tắc trong đó đều có tài liệu phía sau.

Để build, cần JDK 17 và Android SDK có `compileSdk 36`:

```bash
./gradlew :app:testDebugUnitTest   # 44 unit test JVM cho phần logic thuần
./gradlew :app:assembleRelease     # APK release đã tối ưu
```

Xây bằng Kotlin, Jetpack Compose, `androidx.tv` material và [Coil](https://coil-kt.github.io/coil/) cho ảnh.

Nếu MHome hữu ích với bạn, một ⭐ trên GitHub giúp người khác tìm thấy nó.

## 💜 Ủng hộ tác giả

MHome hoàn toàn miễn phí, mã nguồn mở và không quảng cáo. Nếu thấy hữu ích và muốn ủng hộ mình, bạn có thể đăng ký **GLM Coding Plan** qua link giới thiệu bên dưới:

> 🚀 **You’ve been invited to join the GLM Coding Plan!** Enjoy full support for Claude Code, Cline, and 20+ top coding tools — starting at just $18/month. Subscribe now and grab the limited-time deal!
>
> 👉 **Join now:** https://z.ai/subscribe?ic=SGJGEJJ8DX

## Giấy phép

Apache-2.0. Xem [LICENSE](LICENSE). Phông chữ đi kèm, Google Sans, phát hành theo SIL Open Font License 1.1 ([văn bản giấy phép](app/src/main/assets/licenses/GoogleSans-OFL.txt)).

MHome là dự án độc lập, không liên kết với Google. Google TV, Android TV và YouTube là nhãn hiệu của Google LLC.
