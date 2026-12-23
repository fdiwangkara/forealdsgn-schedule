# Dokumentasi Lengkap Sistem & Arsitektur — foreal.dsgn Mentoring

Dokumen ini menjelaskan secara menyeluruh arsitektur sistem, pembagian file, desain OOP (*Encapsulation*, *Inheritance*, *Polymorphism*), aturan validasi, alur autentikasi & manajemen akun, alur booking kalender, sistem token berbasis kelas dan bulan, serta cara build menjadi file executable `.exe` menggunakan **JavaFX** dan `jpackage`.

---

## 1. Gambaran Umum & Tujuan Sistem

**foreal.dsgn Mentoring** adalah aplikasi desktop berbasis **Java OOP + JavaFX** untuk mengatur jadwal sesi mentoring desain 1-on-1. Sistem ini dirancang dengan aturan bisnis khusus:

1. **Tanpa Payment Gateway Internal:** Pembayaran paket mentoring dan pengiriman bukti transfer dilakukan secara eksternal melalui **WhatsApp** kepada Admin.
2. **Dua Peran Utama (`Admin` & `Mentee`):**
   - **Admin:** Membuat dan mengelola kelas mentoring, mengatur urutan topik kurikulum (*step-by-step*), membuka/menutup slot tanggal dan jam mentor, menambahkan akun Mentee/Admin baru, serta memberikan saldo token ke akun Mentee yang sudah login setelah memverifikasi bukti transfer WhatsApp.
   - **User (Mentee):** Melihat kelas dan tanggal yang tersedia pada kalender, melihat progres topik *step-by-step*, melakukan booking menggunakan **1 token**, dan membatalkan booking (token dikembalikan ke kelas & bulan terkait).
3. **Penguncian Token Spesifik Kelas & Bulan:** Token yang diberikan Admin terikat pada **1 kelas tertentu** dan **1 bulan tertentu** (`CourseMonthKey(classId, YearMonth)`). Jika Mentee hanya membeli token untuk kelas *Figma UI/UX Design* bulan Desember, Mentee tidak dapat memakai token tersebut untuk kelas lain atau bulan lain.
4. **Validasi Batas Harian:** 1 Mentee maksimal hanya dapat melakukan booking **1 sesi per hari** dalam bulan terkait.
5. **Autentikasi Nyata:** Aplikasi dibuka dengan **Login Page** (username & password). Tidak ada registrasi publik di halaman login—hanya **Admin** yang dapat menambahkan akun baru dari dalam dashboard Admin. Ketika Admin atau Mentee melakukan *Sign Out* lewat menu Account Settings, aplikasi kembali ke halaman Login.

---

## 2. Arsitektur Berlapis (Layered Architecture)

Aplikasi ini dipisahkan menjadi 4 lapisan utama agar logika OOP tidak bercampur dengan kode tampilan UI:

```text
+-------------------------------------------------------------------+
|  1. Presentation Layer (JavaFX UI)                                |
|     - Main.java (Launcher non-Application untuk JAR / jpackage)   |
|     - fx/ForealMentoringApp.java (Login Page, Sidebar, Calendar,  |
|       Modals, Toast, Account Settings)                            |
|     - fx/ForealLogoView.java (Render vektor foreallogo.svg)       |
|     - resources/styles/app.css + resources/fonts/*.ttf            |
+-------------------------------------------------------------------+
                                  |
                                  v
+-------------------------------------------------------------------+
|  2. Service Layer (Business Orchestration)                        |
|     - service/MentoringService.java                               |
|       Autentikasi, CRUD Kelas/Slot/Topik, Grant Token WA,         |
|       Eksekusi Rule Validasi, Booking & Refund                    |
+-------------------------------------------------------------------+
                                  |
                  +---------------+---------------+
                  v                               v
+-----------------------------------+   +---------------------------+
|  3. Validation Layer (Polymorphic)|   |  4. Domain Model & Errors |
|     - BookingValidationRule       |   |     - Account (abstract)  |
|     - MenteeLoggedInRule          |   |     - Admin, Mentee       |
|     - SlotAvailableRule           |   |     - CourseMonthKey      |
|     - SufficientTokenRule         |   |     - MentoringClass      |
|     - OneSessionPerDayCurrent...  |   |     - MentoringTopic      |
|                                   |   |     - MentoringSlot       |
|                                   |   |     - Booking             |
|                                   |   |     - TokenGrantRecord    |
|                                   |   |     - exception/*         |
+-----------------------------------+   +---------------------------+
```

---

## 3. Penjelasan Detail Setiap File

### A. Lapisan UI & Aset Visual

1. **`src/main/java/com/foreal/mentoring/Main.java`**
   - Berisi `public static void main(String[] args)` yang memanggil `ForealMentoringApp.launchApp(args)`.
   - Alasan pemisahan `Main` dari kelas turunan `javafx.application.Application`: pada Java 11+, menjalankan kelas `Application` langsung dari classpath JAR tanpa `--module-path` akan memicu error *JavaFX runtime components are missing*. Dengan launcher terpisah `Main`, aplikasi dapat dijalankan dengan `java -cp ...` maupun dibungkus oleh `jpackage` menjadi `.exe`.

2. **`src/main/java/com/foreal/mentoring/fx/ForealMentoringApp.java`**
   - Menginisialisasi font lokal, memanggil `seedInitialData()`, membangun `BorderPane` (`appShell`) dengan sidebar kiri, area kerja (`ScrollPane`), `loginLayer` (halaman login), `modalOverlay` (modal dialog kustom tanpa window popup OS yang kaku), dan `toastLabel`.
   - **Data Seed Default (`seedInitialData()`):**
     - Admin default: `admin.foreal` / password `admin123` (`Admin foreal.dsgn`).
     - User (Mentee) default: `filo` / password `filo123` (`Filo`).
     - 2 kelas awal: *Figma UI/UX Design* (3 step topik) dan *Brand Identity & Typography* (3 step topik), lengkap dengan beberapa slot tanggal di bulan berjalan dan bulan berikutnya.
   - **Halaman Login (`renderLoginPage()`):**
     - Ditampilkan saat `currentUserId == null` atau user belum login.
     - Memuat logo vektor, input `Username` & `PasswordField`, tombol `Sign In` (mendukung tombol `Enter`), dan pesan error inline jika username/password salah.
   - **Sidebar & Account Settings (`buildSidebar()`, `openAccountSettingsModal()`):**
     - Menampilkan logo `foreallogo.svg` tanpa teks di sampingnya, menu navigasi sesuai role (`Admin` vs `Mentee`), dan kartu profil user di kiri bawah.
     - Mengklik kartu user membuka modal **Account Settings** berisi detail profil, form **Change Password**, dan tombol **Sign Out** yang mengembalikan aplikasi ke halaman Login.
   - **Tampilan Mentee:**
     - `renderMenteeScheduleView()` & `buildCalendarCard()`: Pemilih kelas (*pill tabs*), kalender 7 kolom (Min–Sab) dengan tombol geser bulan, penanda titik `#BDE64E` untuk tanggal yang dibuka mentor, dan kartu jam tersedia di sebelah kanan. Jika kuota token untuk kelas & bulan tersebut `0`, seluruh tanggal bulan itu dikunci dan muncul ajakan konfirmasi via WhatsApp (`openWhatsAppModal()`).
     - `renderMenteeBookingsView()`: Menampilkan progress roadmap per kelas yang sudah memiliki akses token atau riwayat booking (`Step 1 · Booked`, `Step 2 · Next`, dst.) beserta daftar booking dan tombol `Cancel`.
   - **Tampilan Admin:**
     - `renderAdminClassesView()`: Kartu seluruh kelas beserta tombol `+ Add Class`, `Pause Class` / `Activate Class`, dan `Delete`.
     - `renderAdminScheduleView()`: KPI (`Available Dates`, `Booked Sessions`, `Paused Slots`), tombol `+ Add Date Slot`, tabel jadwal, aksi `Pause`/`Open`/`Delete`.
     - `renderAdminTopicsView()`: Tab pilih kelas, tabel langkah kurikulum (`Step 1`, `Step 2`, ...), tombol `Up`, `Down`, `Delete`, dan `+ Add Topic Step`.
     - `renderAdminMenteesView()`: Tombol `+ Add Account` (`openAddAccountModal()` untuk membuat akun `MENTEE` atau `ADMIN` baru), tabel Mentee beserta badge saldo token per kelas & bulan, tombol `Grant Tokens` (`openGrantTokensModal()`), dan tabel `Token Grant History` yang mencatat bukti verifikasi WA.

3. **`src/main/java/com/foreal/mentoring/fx/ForealLogoView.java`**
   - Menggambar ulang path SVG dari `foreallogo.svg` ke node JavaFX `Group` menggunakan `SVGPath` dan `LinearGradient` (`#1246A2` ke `#BDE64E`), lalu melakukan scaling proporsional sesuai `targetSize`.

4. **`src/main/resources/styles/app.css` & `src/main/resources/fonts/*.ttf`**
   - Mengunci desain 2-tone (`#1246A2` biru kobalt dan `#BDE64E` hijau limau) di atas latar `#FFFFFF` dan permukaan `#F6F8FB` tanpa drop shadow.
   - Memuat 7 file font statis **Bricolage Grotesque** dan **Manrope** agar tipografi identik di mesin pengguna akhir walaupun offline.

---

### B. Lapisan Domain Model (`src/main/java/com/foreal/mentoring/model/`)

1. **`Account.java` (`abstract class`)**
   - Field `private`: `id`, `username`, `password`, `fullName`, `email`, `loggedIn`.
   - Menyediakan validasi `requireNonBlank()` agar tidak ada data akun kosong, `verifyPassword(String)`, `setPassword(String)`, `login()`, `logout()`, `equals()` & `hashCode()` berbasis `id`.
   - Mendeklarasikan metode abstrak `getRole()`, `getPermissions()`, dan `getDashboardSummary()` untuk diimplementasikan secara polimorfik oleh subclass.

2. **`Admin.java` (`extends Account`)**
   - Menambahkan field `division` dan permission set: `MANAGE_SLOTS`, `GRANT_MONTHLY_TOKENS`, `VIEW_ALL_SLOTS`, `VIEW_ALL_BOOKINGS`.

3. **`Mentee.java` (`extends Account`)**
   - Menambahkan field `whatsappNumber` dan `Map<CourseMonthKey, Integer> courseMonthlyTokens` (`TreeMap` agar terurut kronologis per bulan dan kelas).
   - Metode pengelolaan token yang terenkapsulasi:
     - `grantMonthlyTokens(String classId, int amount, YearMonth month)`: menambah kuota token khusus untuk pasangan `(classId, month)`.
     - `hasAvailableTokenFor(String classId, YearMonth month)`: mengecek apakah saldo >= 1 untuk kelas & bulan tersebut.
     - `consumeOneToken(String classId, YearMonth targetMonth)`: mengurangi 1 token dan menghapus entri jika sisa `0`.
     - `refundOneToken(String classId, YearMonth targetMonth)`: mengembalikan 1 token saat booking dibatalkan.
     - `getTokenBalance()`: menghitung total seluruh token aktif milik Mentee.

4. **`CourseMonthKey.java` (`record`)**
   - Menyimpan pasangan immutable `(String classId, YearMonth month)` dan mengimplementasikan `Comparable<CourseMonthKey>`. Menjamin tidak ada pencampuran token antar kelas maupun antar bulan.

5. **`MentoringClass.java`**
   - Menyimpan `id`, `name`, `description`, `defaultMentor`, dan flag `active`.

6. **`MentoringTopic.java`**
   - Menyimpan `id`, `classId`, `stepOrder` (mulai dari 1), `title`, dan `description`.

7. **`MentoringSlot.java`**
   - Menyimpan `id`, `classId`, `date`, `startTime`, `endTime`, `mentorName`, `topic`, `status` (`SlotStatus`), dan `bookedByMenteeId`.
   - Memvalidasi `endTime.isAfter(startTime)` dan melarang perubahan detail jika slot sudah berstatus `BOOKED`.

8. **`Booking.java`**
   - Menyimpan snapshot transaksi booking: `id`, `menteeId`, `slotId`, `classId`, `className`, `sessionDate`, `startTime`, `endTime`, `mentorName`, `topic`, `stepOrder`, `tokensUsed` (selalu `1`), `status` (`CONFIRMED` / `CANCELLED`), dan `createdAt`.

9. **`TokenGrantRecord.java`**
   - Menyimpan jejak audit pemberian token oleh Admin: `id`, `adminId`, `menteeId`, `classId`, `className`, `amount`, `targetMonth`, `whatsappProofNote`, dan `grantedAt`.

10. **`Role.java`, `SlotStatus.java`, `BookingStatus.java`**
    - Enum domain untuk menjaga nilai status tetap valid di compile-time.

---

### C. Lapisan Validasi & Exception

1. **`BookingValidationRule.java` (Interface)**
   - Kontrak tunggal: `void validate(Mentee mentee, MentoringSlot slot, List<Booking> existingBookings, YearMonth currentMonth)`.
2. **Implementasi Rule:**
   - `MenteeLoggedInRule`: melempar `UnauthorizedActionException` jika Mentee belum login.
   - `SlotAvailableRule`: melempar `BookingValidationException` jika status slot bukan `AVAILABLE`.
   - `SufficientTokenRule`: mengambil `YearMonth.from(slot.getDate())` dan mengecek `mentee.hasAvailableTokenFor(slot.getClassId(), slotMonth)`.
   - `OneSessionPerDayCurrentMonthRule`: mengecek `existingBookings` apakah Mentee sudah memiliki booking `CONFIRMED` di tanggal `slot.getDate()` pada bulan tersebut; jika sudah ada, melempar `BookingValidationException`.
3. **Hierarki Exception (`exception/`):**
   - `MentoringException` (abstract base) -> `UnauthorizedActionException` (akses/auth ditolak), `BookingValidationException` (aturan bisnis gagal), `ResourceNotFoundException` (entitas tidak ditemukan).

---

### D. Lapisan Service (`MentoringService.java`)

`MentoringService` mengoordinasikan seluruh operasi dengan `synchronized` untuk menjaga konsistensi state:

- **Autentikasi & Akun:** `authenticate(username, password)`, `createAdminAccount(...)`, `createMenteeAccount(...)`, `registerAdmin(...)`, `registerMentee(...)`, `login(...)`, `logout(...)`.
- **Kelas & Topik:** `createClass(...)`, `updateClass(...)`, `deleteClass(...)` (ditolak jika masih ada slot `BOOKED`), `addTopic(...)`, `updateTopic(..., direction)` (`UP`/`DOWN` untuk menukar `stepOrder`), `deleteTopic(...)` (otomatis me-reindex `stepOrder` 1..N).
- **Slot Jadwal:** `createSlot(...)`, `updateSlot(...)`, `deleteSlot(...)`, `getAllSlots(...)`, `getAvailableSlots(menteeId, classId)`.
- **Pemberian Token:** `grantMonthlyTokens(adminId, menteeId, classId, amount, targetMonth, whatsappProofNote)` — memverifikasi Admin login, target adalah `Mentee`, Mentee sudah berstatus `loggedIn`, `classId` valid, `amount > 0`, dan catatan bukti WA tidak kosong.
- **Transaksi Booking (`bookSlot`):**
  1. Memeriksa izin `BOOK_SESSION` dan status aktif kelas.
  2. Menjalankan seluruh `BookingValidationRule` secara polimorfik.
  3. Menghitung jumlah booking `CONFIRMED` milik Mentee pada kelas tersebut (`countConfirmedBookings(menteeId, classId)`) untuk menentukan topik berikutnya (`Step 1`, lalu `Step 2`, dst.). Jika seluruh topik kelas sudah diambil, booking ditolak.
  4. Mengurangi 1 token pada `(classId, slotMonth)`, menandai slot sebagai `BOOKED`, dan menyimpan `Booking`.
- **Pembatalan (`cancelBooking`):**
  1. Memastikan booking milik Mentee tersebut dan belum `CANCELLED`.
  2. Mengubah status booking menjadi `CANCELLED`, melepaskan slot kembali ke `AVAILABLE`, dan mengembalikan 1 token ke `(classId, YearMonth.from(sessionDate))`.

---

## 4. Penerapan Konsep OOP Lengkap

1. **Encapsulation:** Seluruh atribut domain bersifat `private` dengan validasi di constructor/setter. Saldo token hanya bisa dimodifikasi melalui metode domain (`grantMonthlyTokens`, `consumeOneToken`, `refundOneToken`), bukan diubah bebas dari UI.
2. **Inheritance:** `Admin` dan `Mentee` mewarisi `Account`; `UnauthorizedActionException`, `BookingValidationException`, dan `ResourceNotFoundException` mewarisi `MentoringException`.
3. **Polymorphism:**
   - Pemanggilan `account.getRole()`, `account.getPermissions()`, dan `account.getDashboardSummary()` menghasilkan perilaku berbeda sesuai objek aktual (`Admin` atau `Mentee`).
   - `MentoringService.bookSlot()` mengiterasi `List<BookingValidationRule>` dan memanggil `rule.validate(...)` tanpa perlu mengetahui kelas validasi konkretnya.

---

## 5. Ringkasan Alur Kerja Pengguna

### Alur 1: Login & Penambahan Akun
1. Saat aplikasi dibuka, user melihat **Login Page**.
2. User dapat login sebagai **Admin** (`admin.foreal` / `admin123`) atau **Mentee default** (`filo` / `filo123`).
3. Jika ingin menambah Mentee/Admin baru, **Admin** masuk ke menu **Mentees & Tokens** lalu menekan **`+ Add Account`**.
4. Setelah selesai, user atau Admin dapat menekan kartu profil di kiri bawah -> **Sign Out** untuk kembali ke halaman Login.

### Alur 2: Pembelian Token Eksternal & Verifikasi WA
1. Mentee menekan **Top Up via WhatsApp** di sidebar untuk menyalin format pesan konfirmasi transfer ke Admin.
2. Mentee melakukan transfer bank dan mengirim bukti ke WhatsApp Admin (di luar aplikasi).
3. Admin login, membuka **Mentees & Tokens**, menekan **Grant Tokens** pada baris Mentee terkait, memilih **Class / Course**, **Target Month**, **Token Amount**, dan mengisi **WhatsApp verification note**.

### Alur 3: Booking Kalender & Topik Bertahap
1. Mentee login dan membuka **Book Schedule**.
2. Mentee memilih kelas di bar atas. Kalender bulan yang belum memiliki token untuk kelas tersebut otomatis terkunci.
3. Pada bulan yang memiliki token, Mentee mengklik tanggal bertitik hijau limau (`#BDE64E`), memilih jam yang dibuka mentor, dan mengonfirmasi booking.
4. Sistem otomatis memotong 1 token kelas+bulan tersebut dan memberikan topik langkah berikutnya (`Step 1`, lalu `Step 2` di booking berikutnya).
5. Progres tiap kelas dapat dipantau di **My Bookings**.
