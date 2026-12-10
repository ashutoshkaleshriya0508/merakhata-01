# Mera Khata (MyKhata) — Project Documentation & Architecture

## 1. Project Overview

**Mera Khata** (`com.book.mykhata`) is an offline-first native Android personal ledger application designed to manage financial transactions between individuals.

The application works like a traditional paper-based Khata (account book), allowing users to maintain separate accounts for different people, record money given and received, and track outstanding balances. The main objective is to make personal financial record-keeping simple, organized, and transparent.

---

## 2. Project Objectives

- Digitize traditional Khata bookkeeping.
- Maintain separate financial records for every person.
- Track money to receive and money to pay.
- Automatically calculate individual and overall balances.
- Display transaction history in a chat-style interface.
- Store financial data locally using Room Database.
- Provide a simple and user-friendly interface.

---

## 3. Main Features

### 3.1 Home Dashboard (`MainActivity` + `PersonListFragment`)

The home screen provides an overview of the user's financial records:

- Display overall net balance, total money to receive, and total money to pay (`layout_balance.xml`).
- Display all saved persons (`PersonAdapter`).
- Search persons by name.
- Filter persons by financial status (`ALL`, `RECEIVE`, `PAY`, `SETTLED`).
- Add new persons via the **+ Add Person** button (`btnAddPerson`).

#### Balance Calculation

```text
Net Balance = Total To Receive - Total To Pay
```

- **Positive balance:** More money is expected to be received.
- **Negative balance:** More money needs to be paid.
- **Zero balance:** All accounts are settled.

### 3.2 Person Management (`AddPersonBottomSheet`)

Users can add people to their Khata using existing phone contacts or manual entry:

- Requests `Manifest.permission.READ_CONTACTS` and queries `ContactsContract.CommonDataKinds.Phone.CONTENT_URI`.
- Search contacts by name or phone number (`ContactAdapter`).
- Select an existing contact to prefill details or add a person manually.
- Edit the person's name and phone number before saving.
- Prevent duplicate phone numbers (`isPhoneNumberExists`).
- Store person information locally in Room, independent of the phone's contact book.

### 3.3 Person-Wise Chat Screen (`PersonChatActivity`)

Every person has a dedicated transaction screen displaying their financial history:

- Person's initial avatar, name, and phone number.
- Individual outstanding balance and status (`To Receive`, `To Pay`, `Settled`).
- Chronological transaction history (`ORDER BY transactionDate ASC`) rendered in a chat-style `RecyclerView` (`ChatTransactionAdapter`).
- Transaction notes, dates, and times.
- **To Receive** (`btnToReceive`) and **To Pay** (`btnToPay`) action buttons.

| `TransactionEntity.type` | Meaning | Chat Bubble Alignment | Display Color |
| --- | --- | --- | --- |
| `GIVEN` | To Receive | `Gravity.START` (left) | Light Green (`bg_chat_receive`) |
| `RECEIVED` | To Pay | `Gravity.END` (right) | Light Red (`bg_chat_pay`) |

### 3.4 Transaction Management (`AddTransactionBottomSheet`)

Both **To Receive** and **To Pay** open `AddTransactionBottomSheet` with the transaction type preselected:

- **To Receive (`GIVEN`):** Used when the user gives money to another person (e.g., giving ₹1,000 to Rahul increases To Receive and Net Balance by ₹1,000).
- **To Pay (`RECEIVED`):** Used when another person gives money to the user (e.g., receiving ₹500 from Rahul increases To Pay by ₹500 and decreases Net Balance by ₹500).
- **Form Fields:** Amount (`BigDecimal` parsed to `amountPaise`), optional note, and transaction type.

### 3.5 Automatic Balance Calculation & Currency Precision

All monetary values are stored in **paise** (`Long`, `amountPaise`, where `₹100.00 = 10000L`) to avoid floating-point precision issues. Input parsing uses `BigDecimal` rounded with `RoundingMode.HALF_UP`, and display formatting uses `en-IN` / `DecimalFormat("₹#,##,##0.00")`.

**Example:**

| Transaction | Amount |
| --- | ---: |
| Given to Rahul (`GIVEN`) | ₹5,000 |
| Received from Rahul (`RECEIVED`) | ₹2,000 |
| Given to Rahul (`GIVEN`) | ₹1,000 |

**Result:**

| Balance Type | Amount |
| --- | ---: |
| To Receive | ₹6,000 |
| To Pay | ₹2,000 |
| Net Balance | ₹4,000 |

---

## 4. Technology Stack & Project Information

| Property / Technology | Details / Purpose |
| --- | --- |
| Project Name | Mera Khata (`MyKhata`) |
| Application Type | Native Android Application |
| Package Name | `com.book.mykhata` |
| Programming Language | Kotlin (Java 11 target) |
| Build & SDK | AGP `9.3.3`, `compileSdk = 37`, `targetSdk = 37`, `minSdk = 24` |
| UI Technology | XML Layouts, ViewBinding, Material 3 (`Theme.Material3.DayNight.NoActionBar`), `RecyclerView` |
| Database | Room (`2.8.5` with KSP) / SQLite (`mera_khata_database`, `version = 1`) |
| Architecture | MVVM with layered Clean Architecture (`data`, `domain`, `presentation`) |
| Dependency Injection | Hilt (`2.61`) via `MeraKhataApp` and `DatabaseModule` |
| Async & Reactive State | Kotlin Coroutines, `Flow` / `StateFlow` (`repeatOnLifecycle(Lifecycle.State.STARTED)`) |

---

## 5. Application Architecture

The project follows MVVM architecture with a layered structure inspired by Clean Architecture:

```mermaid
flowchart TD
    UI["Presentation Layer\n(Activities, Fragments, BottomSheets, Adapters)"] --> VM["ViewModels\n(PersonViewModel, TransactionViewModel)"]
    VM --> UC["Domain Layer\n(UseCases)"]
    UC --> REPO["Repositories\n(PersonRepository, TransactionRepository)"]
    REPO --> DAO["Room DAOs\n(PersonDao, TransactionDao)"]
    DAO --> DB[("MeraKhataDatabase\n(SQLite)")]
```

### 5.1 Presentation Layer
- **Activities:** `MainActivity`, `PersonChatActivity`
- **Fragments:** `PersonListFragment`
- **Bottom Sheets:** `AddPersonBottomSheet`, `AddTransactionBottomSheet`
- **Adapters:** `PersonAdapter`, `ContactAdapter`, `ChatTransactionAdapter`
- **ViewModels:** `PersonViewModel`, `TransactionViewModel`

### 5.2 Domain Layer
- **Person Use Cases:** `AddPersonUseCase`, `GetAllPersonsUseCase`, `GetPersonByIdUseCase`, `UpdatePersonUseCase`, `DeletePersonUseCase`, `IsPhoneNumberExistsUseCase`
- **Transaction Use Cases:** `AddTransactionUseCase` (validates `personId`, `amountPaise > 0`, and `type`), `GetTransactionsByPersonUseCase`, `GetTransactionByIdUseCase`, `UpdateTransactionUseCase`, `DeleteTransactionUseCase`, `GetPersonBalanceUseCase` (`PersonBalance`), `GetAllTransactionsUseCase`

### 5.3 Data Layer
- **Entities:** `PersonEntity`, `TransactionEntity`
- **DAOs:** `PersonDao`, `TransactionDao`
- **Database & DI:** `MeraKhataDatabase`, `DatabaseModule` (Hilt `@Singleton`), `DatabaseProvider` (unused manual provider)
- **Repositories:** `PersonRepository`, `TransactionRepository`

---

## 6. Database Design

Both tables use soft deletion (`isDeleted: Boolean = false` + `updatedAt` timestamp), and all active queries filter `WHERE isDeleted = 0`.

### 6.1 Persons Table (`persons` — `PersonEntity`)

| Column | Type | Description |
| --- | --- | --- |
| `id` | `String` (PK) | Unique person ID (default `UUID.randomUUID().toString()`) |
| `name` | `String` | Person's name (required, non-blank) |
| `phone` | `String?` | Optional phone number (duplicate-checked on add) |
| `notes` | `String?` | Optional notes |
| `openingBalance` | `Long` | Opening balance (default `0L`) |
| `createdAt` | `Long` | Creation timestamp (epoch ms) |
| `updatedAt` | `Long` | Last update timestamp (epoch ms) |
| `isDeleted` | `Boolean` | Soft-delete status |

### 6.2 Transactions Table (`transactions` — `TransactionEntity`)

| Column | Type | Description |
| --- | --- | --- |
| `id` | `String` (PK) | Unique transaction ID (default `UUID.randomUUID().toString()`) |
| `personId` | `String` (Indexed, FK) | References `persons(id)` (`ON DELETE RESTRICT`) |
| `amountPaise` | `Long` | Transaction amount in paise (`> 0`) |
| `type` | `String` | `"GIVEN"` or `"RECEIVED"` |
| `note` | `String?` | Optional transaction note |
| `transactionDate` | `Long` (Indexed) | Transaction timestamp (epoch ms) |
| `createdAt` | `Long` | Creation timestamp (epoch ms) |
| `updatedAt` | `Long` | Last update timestamp (epoch ms) |
| `isDeleted` | `Boolean` | Soft-delete status |

---

## 7. Application Flow

1. User launches Mera Khata (`MainActivity`).
2. Home dashboard displays overall financial totals (`To Receive`, `To Pay`, `Net Balance`).
3. `PersonListFragment` displays the searchable, filterable person list.
4. User taps **+ Add Person** to open `AddPersonBottomSheet` and adds a person via phone contacts or manual entry.
5. User selects a person from the list to open `PersonChatActivity` (`EXTRA_PERSON_ID`).
6. User views the person's individual balance and chat-style transaction history.
7. User taps **To Receive** (`GIVEN`) or **To Pay** (`RECEIVED`), opening `AddTransactionBottomSheet`.
8. User enters the amount and optional note, then saves the transaction to Room Database.
9. Individual and overall balances update reactively via Kotlin `Flow` / `StateFlow`.

---

## 8. Project Structure

```text
app/src/main/java/com/book/mykhata/
├── MeraKhataApp.kt                         # @HiltAndroidApp Application entry point
├── MainActivity.kt                         # Root screen: overall balances + PersonListFragment + Add Person CTA
├── di/
│   └── DatabaseModule.kt                   # Hilt module providing MeraKhataDatabase, PersonDao, TransactionDao
├── data/
│   ├── local/
│   │   ├── MeraKhataDatabase.kt            # Room database definition
│   │   ├── DatabaseProvider.kt             # Unused manual singleton DB provider
│   │   ├── dao/
│   │   │   ├── PersonDao.kt
│   │   │   └── TransactionDao.kt
│   │   └── entity/
│   │       ├── PersonEntity.kt
│   │       └── TransactionEntity.kt
│   ├── remote/                             # Reserved for future remote sync
│   └── repository/
│       ├── PersonRepository.kt
│       └── TransactionRepository.kt
├── domain/
│   └── usecase/
│       ├── person/
│       │   ├── AddPersonUseCase.kt
│       │   ├── DeletePersonUseCase.kt
│       │   ├── GetAllPersonsUseCase.kt
│       │   ├── GetPersonByIdUseCase.kt
│       │   ├── IsPhoneNumberExistsUseCase.kt
│       │   └── UpdatePersonUseCase.kt
│       └── transaction/
│           ├── AddTransactionUseCase.kt
│           ├── DeleteTransactionUseCase.kt
│           ├── GetAllTransactionsUseCase.kt
│           ├── GetPersonBalanceUseCase.kt
│           ├── GetTransactionByIdUseCase.kt
│           ├── GetTransactionsByPersonUseCase.kt
│           └── UpdateTransactionUseCase.kt
└── presentation/
    ├── viewmodel/
    │   ├── PersonViewModel.kt
    │   └── TransactionViewModel.kt
    └── ui/
        ├── activity/
        │   └── PersonChatActivity.kt
        ├── adapters/
        │   ├── PersonAdapter.kt
        │   ├── ContactAdapter.kt
        │   └── ChatTransactionAdapter.kt
        ├── bottomsheet/
        │   ├── AddPersonBottomSheet.kt
        │   └── AddTransactionBottomSheet.kt
        └── fragments/
            └── PersonListFragment.kt
```

---

## 9. UI Design System (`app/src/main/res/values/colors.xml`)

The application uses a soft, minimal color palette with light green and light red accents to distinguish financial states:

| Color Resource | Hex Code | Purpose |
| --- | --- | --- |
| `primary` | `#DCE7F9` | Primary surfaces, accents, selected filter |
| `primary_dark` | `#C9D9F2` | Darker primary variant |
| `secondary` / `primary_background` | `#E8EEFA` | Secondary surfaces & initial badge background |
| `btn_add_person_background` | `#DCE8FA` | `+ Add Person` button tint |
| `background` | `#F5F7FB` | Screen & bottom sheet background |
| `card_background` | `#FFFFFF` | Card surfaces |
| `divider` | `#E9EDF3` | Dividers & borders |
| `receive` | `#2E7D32` | To Receive text/accent |
| `receive_background` | `#E8F5E9` | To Receive card/bubble background |
| `pay` | `#C65D5D` | To Pay text/accent |
| `pay_background` | `#FCE8E8` | To Pay card/bubble background |
| `text_primary` | `#374151` | Main text |
| `text_secondary` | `#8A94A6` | Supporting text |
| `text_hint` | `#B0B8C5` | Input hints |
| `text_white` | `#FFFFFF` | Light text on colored surfaces |

---

## 10. Current Development Status

| Feature | Status |
| --- | --- |
| Room Database Setup | Complete |
| Person Entity and DAO | Complete |
| Transaction Entity and DAO | Complete |
| Repository Layer | Complete |
| Use Case Layer | Complete |
| Hilt Dependency Injection | Complete |
| Person ViewModel | Complete |
| Transaction ViewModel | Complete |
| Home Dashboard UI | Implemented |
| Person List | Implemented |
| Search and Filters | Implemented |
| Add Person Bottom Sheet | Implemented |
| Phone Contact Integration | Implemented |
| Duplicate Phone Check | Implemented |
| Person Chat Screen | Implemented |
| Chat-Style Transaction History | Implemented |
| To Receive / To Pay Actions | Implemented |
| Add Transaction Bottom Sheet | Implemented |
| Individual Balance Calculation | Implemented |
| Home Total Balance Integration | Implemented (`balanceLayout` bindings fixed in `MainActivity`; runtime verification recommended) |

---

## 11. Future Enhancements & Cleanup Notes

### Planned Features
1. Edit and delete transactions (UI wiring for existing `UpdateTransactionUseCase` / `DeleteTransactionUseCase` and person edit/delete use cases).
2. Custom transaction date selection.
3. Opening balance support (`PersonEntity.openingBalance`) in balance calculations.
4. Payment reminders and notifications.
5. PDF account statement generation & sharing via WhatsApp.
6. Database backup and restore.
7. Cloud synchronization / multi-device account sync (`data/remote/`).
8. PIN lock and biometric authentication.
9. Advanced date-wise and person-wise reports with dashboard charts.
10. Income and expense management.

### Technical Cleanup Notes
- **Unused `DatabaseProvider`:** `DatabaseModule` already provides `MeraKhataDatabase` as a Hilt `@Singleton`; `DatabaseProvider.kt` is redundant if not used outside Hilt.
- **Testing:** `app/src/test` and `app/src/androidTest` currently contain template stubs (`junit`, `espresso-core`, and `androidx.room:room-testing` are already configured in `libs.versions.toml`).
- **Placeholder Assets:** `app/src/main/Assets/index.html` remains in assets alongside the native XML UI.

---

## 12. Conclusion

Mera Khata is a person-wise digital ledger application developed using Kotlin, XML, Room Database, Hilt, MVVM, and Clean Architecture principles. It provides a simple, lightweight, and reliable solution for everyday personal financial record-keeping with automatic balance calculations and a chat-style transaction timeline.
