# SmartBank — Bank Management App

![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)
![Language](https://img.shields.io/badge/Language-Kotlin%202.5.0-7F52FF?logo=kotlin&logoColor=white)
![Min SDK](https://img.shields.io/badge/Min%20SDK-24%20(Android%207.0)-02569B)
![Gradle](https://img.shields.io/badge/Gradle-9.9.3-02303A?logo=gradle&logoColor=white)

SmartBank is an Android mobile banking application built in Kotlin with local SQLite storage, Firebase cloud synchronization, and a Cloudflare Worker backend API. It supports account authentication, real-time balance tracking, atomic peer-to-peer transfers, transaction filtering, loan and savings certificate calculators, virtual bank card management, push notifications, and an interactive bank assistant.

This README helps contributors, reviewers, and evaluators set up the repository locally, explore the system design, run the test suite, and access the live deployment.

---

## Core features

The following table summarizes the application modules and their primary components:

| Module | Capabilities | Key entry points |
| :--- | :--- | :--- |
| **Authentication & accounts** | Account registration, salted password hashing, session persistence, and Firebase Authentication | `LoginActivity`, `SignUpActivity`, `FirebaseAuthActivity`, `PasswordHasher`, `Session` |
| **Cloud sync & backend API** | Cloud Firestore account/transaction sync, Firestore security rules, and Cloudflare Worker REST API | `SmartBankApp`, `BankCloudRepository`, `cloudflare-worker/index.js`, `firestore.rules` |
| **Dashboard & balance** | Live balance overview, 6-month balance trend chart, sidebar navigation, and show/hide balance toggle | `DashboardActivity`, `ChartView`, `BalanceActivity`, `BalanceFragment` |
| **Transfers & history** | Atomic transfers by email or phone with password confirmation, payment details sharing, demo deposits, and filtered history (`All`, `Received`, `Sent`, `Deposits`) | `SendMoneyActivity`, `ReceiveMoneyActivity`, `TransactionsActivity`, `BankDb` |
| **Financial calculators** | Loan amortization calculator (monthly installment, total payment, total interest) and savings certificates ROI simulator | `LoanCalculatorActivity`, `LoanCalculator`, `CertificatesActivity`, `CertificateCalculator` |
| **Cards, notifications & assistant** | Virtual/debit bank cards interface, Firebase Cloud Messaging notifications, and interactive bank assistant | `DemoCardsActivity`, `SmartBankNotifications`, `SmartBankMessagingService`, `BankAssistantActivity` |

---

## Screenshots

The following screens show the SmartBank Android interface across authentication, dashboard overview, balance controls, transfers, and financial calculators:

| Sign-in | Firebase Auth (OTP) | Dashboard |
| :---: | :---: | :---: |
| <img src="docs/screenshots/login-screen.png" alt="SmartBank sign-in screen with email, password, remember me checkbox, and sign-up link" width="240" /> | <img src="docs/screenshots/firebase-auth-screen.png" alt="SmartBank Firebase authentication screen with email, phone OTP verification, and password inputs" width="240" /> | <img src="docs/screenshots/dashboard-screen.png" alt="SmartBank dashboard displaying total balance, quick transfer actions, certificates, active loans, and CBE interest rates" width="240" /> |

| Balance & Quick Actions | Send Money | Loan Calculator |
| :---: | :---: | :---: |
| <img src="docs/screenshots/balance-screen.png" alt="SmartBank balance screen showing account balance with show/hide toggle and quick actions grid" width="240" /> | <img src="docs/screenshots/send-money-screen.png" alt="SmartBank send money screen with available balance, recipient email or mobile field, amount, and note input" width="240" /> | <img src="docs/screenshots/loan-calculator-screen.png" alt="SmartBank loan calculator screen with loan amount, annual interest rate, and duration fields" width="240" /> |

---

## System design & UML diagrams

The following UML diagrams document the SmartBank actors, domain model, and core operational flows.

### Use case diagram

![SmartBank UML Use Case Diagram showing customer interactions across authentication, balance overview, transfers, calculators, cards, notifications, and the bank assistant](docs/diagrams/use-case-diagram.jpg)

### Class diagram

![SmartBank UML Class Diagram illustrating the data models, local SQLite database, cloud repository, calculators, and activity relationships](docs/diagrams/class-diagram.jpg)

### Sequence diagram — Send money

![SmartBank UML Sequence Diagram detailing the end-to-end send money transfer workflow with validation, password verification, balance updates, and transaction recording](docs/diagrams/sequence-send-money.jpg)

### Sequence diagram — Bank assistant

![SmartBank UML Sequence Diagram illustrating the interactive bank assistant request and response flow between the user, assistant activity, and backend service](docs/diagrams/sequence-bank-assistant.jpg)

---

## Architecture & project layout

SmartBank separates UI activities, domain calculators, local SQLite persistence, Firebase cloud synchronization, and the Cloudflare Worker backend into focused modules:

```mermaid
flowchart TD
    UI["UI Layer (Activities & Fragments)"] --> Domain["Domain Layer (LoanCalculator, CertificateCalculator)"]
    UI --> Data["Data Layer (BankDb SQLite, BankCloudRepository, Session, Models)"]
    UI --> Notif["Notifications (SmartBankNotifications, FCM)"]
    Data --> Cloud["Cloud Backend (Firebase Auth, Firestore Rules, Cloudflare Worker API)"]
    Data --> Util["Utilities (Money, Validator, PasswordHasher)"]
    Domain --> Util
```

### Project layout

The repository uses the following directory structure:

```text
Bank-Management-App/
├── app/
│   ├── build.gradle.kts
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/example/smartbank/
│       │   │   ├── SmartBankApp.kt        # Application entry point & cloud initialization
│       │   │   ├── data/                  # BankDb (SQLite), BankCloudRepository, Models, Session
│       │   │   ├── domain/                # LoanCalculator, CertificateCalculator
│       │   │   ├── notifications/         # Push notification helper & FCM service
│       │   │   ├── ui/                    # Auth, Dashboard, Balance, Transactions, Cards, Loan, Certificates, Assistant
│       │   │   └── util/                  # Money formatting, PasswordHasher, Validator, UI helpers
│       │   └── res/                       # Layouts, drawables, colors, themes, strings
│       └── test/
│           └── java/com/example/smartbank/
│               ├── data/                  # TxTest
│               ├── domain/                # LoanCalculatorTest, CertificateCalculatorTest
│               └── util/                  # MoneyTest, PasswordHasherTest, ValidatorTest
├── cloudflare-worker/
│   └── index.js                           # Cloudflare Worker backend API
├── docs/
│   ├── diagrams/                          # UML use case, class, and sequence diagrams
│   └── screenshots/                       # Application UI screenshots
├── gradle/
│   ├── libs.versions.toml
│   └── wrapper/
├── build.gradle.kts
├── firebase.json                          # Firebase project configuration
├── firestore.rules                        # Cloud Firestore security rules
└── settings.gradle.kts
```

---

## Tech stack

SmartBank builds on the following verified toolchain and libraries:

- **Language:** Kotlin `2.5.0` (JVM target 11)
- **Android Gradle Plugin:** `9.5.3` with Gradle Wrapper `9.9.3`
- **SDK targets:** `minSdk 24`, `compileSdk 37`, `targetSdk 37`
- **UI & AndroidX:** Jetpack Compose BoM `2026.02.01` (Material 3), Material Components `1.14.0`, AppCompat `1.8.0`, ConstraintLayout `2.2.2`, DrawerLayout `1.2.0`, Core KTX `1.19.1`, Lifecycle Runtime KTX `2.11.1`, Activity KTX / Compose `1.13.0`
- **Cloud & backend:** Firebase BoM `35.3.0` (Firebase Auth, Cloud Firestore, Firebase Cloud Messaging, App Check), Firestore security rules (`firestore.rules`), and Cloudflare Worker REST API (`cloudflare-worker/index.js`)
- **Local persistence:** Android SQLite (`SQLiteOpenHelper` in `BankDb`) with amounts stored in integer piasters, synchronized via `BankCloudRepository`
- **Testing:** JUnit 4 (`4.13.2`), AndroidX JUnit (`1.3.0`), Espresso (`3.7.0`)

---

## Prerequisites

Install the following tools before building the project:

- **JDK 17 or JDK 21** (verify with `java -version`)
- **Android Studio** (or the Android SDK command-line tools with `ANDROID_HOME` configured)
- **Git**

---

## Local setup & build

1. Clone the repository:

   ```bash
   git clone https://github.com/Modymodm/Bank-Management-App.git
   cd Bank-Management-App
   ```

2. Open the project in **Android Studio** and select **Sync Project with Gradle Files**, or build the debug APK from the command line:

   ```bash
   bash ./gradlew :app:assembleDebug
   ```

   Gradle outputs the debug APK at `app/build/outputs/apk/debug/app-debug.apk`.

3. Install and run the app on an Android emulator or physical device (API 24 or higher) from Android Studio, or install the APK with `adb`:

   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```

4. Confirm that the **SmartBank** sign-in screen opens. To explore all features locally, tap **Sign Up** to create a test account, open **Receive Money** to add demo funds, and test transfers, calculators, cards, and transaction filters.

---

## Run tests

To execute the local unit test suite covering financial calculations, validation, password hashing, and transaction models, run the following command:

```bash
bash ./gradlew :app:testDebugUnitTest
```

Confirm that Gradle reports `BUILD SUCCESSFUL` and generates HTML test reports under `app/build/reports/tests/testDebugUnitTest/index.html`.

---

## Live deployment

- **Cloudflare Worker Backend API:** [https://smartbank-api.tata1132007.workers.dev](https://smartbank-api.tata1132007.workers.dev)
- **Project Board & Backlog:** [SmartBank — Phase 1 & Phase 2](https://github.com/users/Modymodm/projects/1/views/2)
- **Milestones:** [Repository Milestones](https://github.com/Modymodm/Bank-Management-App/milestones)
- **Releases:** [GitHub Releases](https://github.com/Modymodm/Bank-Management-App/releases)

---

## Development workflow

Contributors follow a feature-first Git workflow:

1. Create a dedicated branch from `main` for each feature or fix.
2. Keep commits focused, descriptive, and scoped to logical changes.
3. Run `bash ./gradlew :app:testDebugUnitTest` before opening a Pull Request.
4. Open a Pull Request into `main` linked to the corresponding GitHub Issue and wait for review before merging.
