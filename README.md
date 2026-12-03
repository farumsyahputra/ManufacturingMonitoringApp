# Manufacturing Monitoring App (Stock Android UI)

Aplikasi Android Studio (Kotlin + Jetpack Compose Material 3 + Retrofit) terintegrasi dengan REST API Python + SQLite untuk studi kasus **Monitoring Proses Produksi Manufaktur** (10 Line Produksi, 100 Mesin).

## Fitur Lengkap Sesuai Praktikum 1–6

1. **Dashboard Monitoring**: Ringkasan Total Line (10), Total Mesin (100), Produksi Hari Ini vs Target, Achievement %, Reject Rate %, Line Normal vs Bermasalah, Problem Aktif, serta pintasan langsung ke detail mesin setiap line.
2. **Monitoring Line (Line 01–Line 10)**: Target, Aktual OK, Gap otomatis, Achievement %, Progress Bar, jumlah mesin bermasalah, dan status warna (`ACHIEVED`, `ON PROGRESS`, `BEHIND TARGET`).
3. **Monitoring Mesin (10 Mesin per Line)**: Status `RUNNING`, `STOP`, `PROBLEM`, `MAINTENANCE` dengan kode warna berbeda, rekap jumlah per status, output per mesin, detail problem aktif, serta pintasan cepat Input Produksi & Lapor Problem.
4. **Input Produksi Mobile**: Pilihan Line, Mesin atau All Line, Tanggal, Jam, Shift 1–3, Jumlah OK & Reject dengan pratinjau perhitungan otomatis (Total Output, Reject Rate, Achievement), Operator, dan Catatan.
5. **Input & Penanganan Problem Mesin**: Pilihan Line & Mesin, Kategori (`Electrical`, `Mechanical`, `Sensor`, `Quality`, `Other`), Dampak (`Stop Produksi`, `Reduced Speed`, `Minor`), Deskripsi, Pelapor, lampiran Foto opsional (Kamera/Galeri), filter status/line, serta update status teknisi (`OPEN` -> `IN PROGRESS` -> `RESOLVED`).
6. **Riwayat & REST API SQLite**: Histori produksi dan problem dengan filter Tanggal, Line, Mesin, dan Shift, lengkap dengan CRUD (Edit/Hapus berkonfirmasi) serta **Menu Pemilih REST API** (preset Wi-Fi Lokal, ADB Reverse Wireless/USB, Emulator AVD, dan server custom tersimpan + cek kesehatan `/api/health`).

## Cara Menjalankan

### 1. Jalankan Server Backend (Python 3.10+ & SQLite)
Buka PowerShell / Command Prompt di folder proyek ini, lalu jalankan:
```powershell
python .\backend\server.py
```
* Database SQLite otomatis dibuat di `backend/data/manufacturing.sqlite3` lengkap dengan data awal 10 Line, 100 Mesin, output produksi awal, dan 5 contoh problem.
* Cek koneksi melalui browser atau PowerShell: `curl.exe http://127.0.0.1:8765/api/health`

### 2. Buka dan Jalankan di Android Studio
1. Buka folder `ManufacturingMonitoringApp` di Android Studio.
2. Pilih server REST API langsung dari menu **Pilih Server REST API** (ikon server di pojok kanan atas aplikasi atau ketuk badge status di Dashboard):
   - **Wi-Fi Lokal (HP Fisik)**: `http://<IP-WiFi-Laptop>:8765/` (HP & laptop di Wi-Fi yang sama)
   - **ADB Reverse (Wireless / USB Debugging)**: `http://127.0.0.1:8765/` — jalankan `adb reverse tcp:8765 tcp:8765` agar koneksi melewati ADB tanpa terpengaruh perubahan IP atau Windows Firewall
   - **Emulator Android (AVD)**: `http://10.0.2.2:8765/`
   - **Custom REST API**: Tambah, tes, dan simpan alamat REST API lain sesuai kebutuhan.

### 3. Build APK Debug (Opsional via PowerShell)
```powershell
.\gradlew.bat :app:assembleDebug
```
Hasil APK tersimpan di `app/build/outputs/apk/debug/app-debug.apk`.
