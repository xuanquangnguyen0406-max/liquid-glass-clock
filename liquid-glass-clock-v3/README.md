# Liquid Glass Clock

Live wallpaper Android viết bằng Kotlin: đồng hồ số lớn trên tấm **kính mờ (frosted / liquid glass)**, đổi số có animation trượt + mờ dần. Lấy cảm hứng thiết kế từ xu hướng đồng hồ ColorOS (như FluxClock) nhưng **toàn bộ code, font và ảnh đều tự viết/tự vẽ** — không sao chép tài nguyên từ bất kỳ repo hay theme nào.

Thiết kế cho máy phổ thông (ví dụ vivo Y29, Dimensity 6300, màn IPS): nhẹ, tiết kiệm pin, **không cần root, không cần quyền đặc biệt, không giả định AOD**.

## Tính năng

- Chữ số lớn (font hệ thống `sans-serif-black`), tấm kính bo góc lớn.
- Kính mờ giả lập đúng kỹ thuật: ảnh nền được blur sẵn (stack blur trên ảnh thu nhỏ) + lớp phủ trắng bán trong suốt + nhuốm màu chủ đạo + highlight gradient + viền sáng mảnh.
- Đổi số mượt: số cũ trượt lên mờ dần, số mới trượt từ dưới lên (~340 ms, easing cubic).
- Tùy chỉnh trong app:
  - Ảnh nền riêng (chọn qua trình chọn file hệ thống — SAF, không cần quyền đọc bộ nhớ) hoặc nền gradient mặc định tự vẽ.
  - 7 màu chủ đạo (nhuộm kính + dấu hai chấm).
  - Vị trí đồng hồ: Trên / Giữa / Dưới.
  - Độ mờ kính 0–100%.
  - Định dạng 12/24 giờ, bật/tắt ngày tháng.
- Parallax nhẹ khi vuốt giữa các màn hình chính.
- Tiết kiệm pin: chỉ vẽ ~30 fps trong lúc đổi số (mỗi phút một lần), thời gian còn lại vẽ đúng 1 khung/phút; không vẽ gì khi wallpaper bị che; blur tính sẵn trên thread riêng và cache.

## Giới hạn đã biết (đúng thực tế thiết bị)

- Wallpaper này hiển thị ở **màn hình chính**. Đồng hồ trên **màn hình khóa OriginOS** là thành phần hệ thống; app ngoài không thay/ẩn được nếu không root. Một số launcher cho phép đặt live wallpaper lên cả màn khóa (tùy chọn "Áp dụng cho màn hình khóa" khi đặt hình nền) — nếu máy bạn có tùy chọn đó thì đồng hồ kính mờ sẽ hiện thêm ở màn khóa, nhưng **không che được đồng hồ hệ thống**.
- Không dùng exploit/root tạm, không dùng AOD (máy không có), không đụng settings hệ thống.

## Build APK bằng GitHub Actions (không cần Android Studio)

Repo đã kèm workflow `.github/workflows/build.yml`. Các bước:

1. Tạo repo mới trên GitHub (nút **New repository**, đặt tên tùy ý, ví dụ `liquid-glass-clock`).
2. Đưa mã nguồn lên repo, chọn 1 trong 2 cách:
   - **Kéo thả trên web**: mở repo → **Add file → Upload files** → kéo cả thư mục dự án (giữ nguyên cấu trúc, gồm cả thư mục ẩn `.github`) → Commit. Lưu ý: một số trình duyệt bỏ qua thư mục ẩn khi kéo thả; nếu vậy hãy tạo file `.github/workflows/build.yml` bằng web editor (Add file → Create new file, gõ đúng đường dẫn) và dán nội dung từ repo này.
   - **Bằng git** (nếu có git trên máy):
     ```bash
     cd liquid-glass-clock
     git init && git add -A && git commit -m "Liquid Glass Clock v1.0"
     git branch -M main
     git remote add origin https://github.com/<tên-bạn>/liquid-glass-clock.git
     git push -u origin main
     ```
3. Mỗi lần push lên `main`/`master` (hoặc bấm **Actions → Build APK → Run workflow**), GitHub tự build.
4. Chờ ~3–6 phút, mở tab **Actions** → chọn lần chạy mới nhất → mục **Artifacts** → tải `LiquidGlassClock-APKs.zip`.
5. Giải nén, chép `app-release.apk` (hoặc `app-debug.apk`) vào điện thoại và cài (cho phép "cài từ nguồn không xác định"). Cả hai bản đều ký bằng debug key nên cài trực tiếp được, không cần keystore riêng.

Workflow dùng JDK 17 + Gradle 8.7 (cài tự động bởi `gradle/actions/setup-gradle`), AGP 8.5.2, Kotlin 1.9.24, compileSdk 34, minSdk 26 — repo không cần commit Gradle wrapper.

### Build trên máy có sẵn Gradle (tùy chọn)

```bash
gradle assembleDebug   # cần Gradle 8.7+ và JDK 17, Android SDK 34
```

## Cài đặt và sử dụng trên máy

1. Cài APK, mở app **Liquid Glass Clock**.
2. Chọn ảnh nền / màu / vị trí / độ mờ theo ý muốn.
3. Bấm **"Đặt làm hình nền động"** → màn xem trước của hệ thống hiện ra → xác nhận đặt.
4. Sau này muốn chỉnh: mở lại app, hoặc giữ ngón tay trên màn hình chính → Hình nền → chọn lại Liquid Glass Clock → Cài đặt.

Mẹo cho màn IPS LCD: nền tối giúp chữ số trắng nổi hơn và đỡ chói; độ mờ kính 50–70% thường cho cảm giác "kính" rõ nhất.

## Hướng thử nghiệm song song (không thuộc code này)

- **Rift (GPL-3.0)**: cài thử để trả lời 2 câu hỏi trên Y29: (a) màn khóa OriginOS có nhận live wallpaper của app ngoài không; (b) đồng hồ của Rift có che được đồng hồ mặc định không. Nếu cả hai đều "có" mới đáng cân nhắc fork (nhớ nghĩa vụ công khai mã nguồn theo GPL-3.0 khi phát hành bản sửa).
- **Shizuku**: trước khi đầu tư, tự đối chiếu `settings list system`, `settings list secure`, `settings list global` trước/sau khi chỉnh đồng hồ khóa trong cài đặt để tìm khóa cấu hình liên quan. Chưa có bằng chứng thì chưa code.

## Giấy phép

MIT — xem `LICENSE`. Code viết mới hoàn toàn; chỉ tham khảo ý tưởng thiết kế, không dùng code/tài nguyên của FluxClock, Rift hay theme `.itz` nào.
