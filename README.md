# foreal.dsgn Mentoring Booking System (JavaFX Desktop App)

Java OOP desktop application using **JavaFX** for **foreal.dsgn** 1-on-1 mentoring scheduling, ready to run directly or package into a standalone `.exe` installer/launcher with `jpackage`.

## Features

- **Native JavaFX Desktop UI:** Pure-white 2-tone design (`#1246A2` & `#BDE64E`) with bundled **Bricolage Grotesque** and **Manrope** fonts and vector `foreallogo.svg` branding.
- **No In-App Payment Gateway:** Payments and transfer receipts are verified externally via WhatsApp by an Admin.
- **Role-Based Access (`Admin` & `Mentee`):** Built with Encapsulation, Inheritance (`Account` -> `Admin`, `Mentee`), and Polymorphism (`Account` methods and `BookingValidationRule` implementations).
- **Multiple Classes:** Admins can create, pause, activate, or delete mentoring classes (e.g., *Figma UI/UX Design*, *Brand Identity & Typography*).
- **Step-by-Step Topic Progression:** Admins manage an ordered topic roadmap per class. Mentees pick any available date on the calendar, and topics are automatically assigned sequentially (`Step 1`, `Step 2`, ...).
- **Course- & Month-Specific Tokens + Daily Limit:** Admins grant tokens for a specific `classId` and `YYYY-MM` month to signed-in Mentees after WhatsApp verification. Other courses and months remain locked until granted, and each Mentee can book at most 1 session per day.

## Prerequisites

- Java Development Kit (JDK) 21 or newer (with `jpackage` included)
- Internet access on first run so Maven Wrapper (`./mvnw` / `mvnw.cmd`) fetches JavaFX dependencies automatically

## Run the JavaFX Application

From the project root directory:

### macOS / Linux

```bash
./mvnw javafx:run
```

### Windows (CMD / PowerShell)

```bat
mvnw.cmd javafx:run
```

## Package as Standalone Executable (`.exe` / `.app`)

1. Build the JAR and collect runtime JavaFX dependencies into `target/jpackage-input`:

### Windows (creates `.exe`)

Requires Windows with JDK 21+ (and WiX Toolset v3+ if creating an `.exe` installer, or use `--type app-image` for a portable `.exe` folder without WiX):

```bat
mvnw.cmd clean package
jpackage --type app-image ^
  --name "foreal.dsgn Mentoring" ^
  --input target\jpackage-input ^
  --main-jar foreal-mentoring-1.0.0.jar ^
  --main-class com.foreal.mentoring.Main ^
  --java-options "--enable-native-access=ALL-UNNAMED" ^
  --dest dist
```

The portable Windows executable is created at `dist\foreal.dsgn Mentoring\foreal.dsgn Mentoring.exe`.

To build a Windows installer `.exe` (requires WiX Toolset):

```bat
jpackage --type exe ^
  --name "foreal.dsgn Mentoring" ^
  --input target\jpackage-input ^
  --main-jar foreal-mentoring-1.0.0.jar ^
  --main-class com.foreal.mentoring.Main ^
  --java-options "--enable-native-access=ALL-UNNAMED" ^
  --win-shortcut ^
  --win-menu ^
  --dest dist
```

### macOS (creates `.app` / `.dmg`)

```bash
./mvnw clean package
jpackage --type app-image \
  --name "foreal.dsgn Mentoring" \
  --input target/jpackage-input \
  --main-jar foreal-mentoring-1.0.0.jar \
  --main-class com.foreal.mentoring.Main \
  --java-options "--enable-native-access=ALL-UNNAMED" \
  --dest dist
```

## Seeded Accounts

On startup, the application opens on the **Login Page**. Use these default credentials (or sign in as Admin to create additional accounts):

- **Admin:** username `admin.foreal` / password `admin123`
- **Default User (Mentee):** username `filo` / password `filo123`
- **Class:** `Figma Fundamental` with 4 ordered topic steps and 4 scheduled slots in January.
# forealdsgn-schedule
