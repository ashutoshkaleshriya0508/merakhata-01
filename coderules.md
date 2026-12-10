# MyKhata — Engineering & Coding Rules (`coderules.md`)

These rules define the engineering standards, architectural boundaries, and codebase-specific guardrails for **MyKhata** (`com.book.mykhata`). Every PR and new feature must adhere to them.

---

## 1. Architecture & Dependency Boundaries

1. **Strict 3-Layer Clean Architecture (`data` → `domain` → `presentation`):**
   - `presentation` (Activities, Fragments, BottomSheets, Adapters, ViewModels) must **never** import or call `Room`, `DAO`s, or `Repository` classes directly.
   - UI components interact exclusively with `ViewModel`s; `ViewModel`s interact exclusively with `UseCase`s; `UseCase`s interact with `Repository` classes; `Repository` classes interact with `DAO`s.
2. **Single-Responsibility Use Cases:**
   - Every domain operation lives in its own class under `domain/usecase/<feature>/` using `@Inject constructor(...)` and `operator fun invoke(...)`.
   - Domain invariants (e.g., `name.isNotBlank()`, `amountPaise > 0`, valid transaction type) must be enforced inside UseCases via `require(...)`, while user-input validation with UI feedback (`editText.error`) happens in the presentation layer before calling the ViewModel.
3. **Hilt-Only Dependency Injection:**
   - All singletons and DAOs must be provided via Hilt modules (`di/DatabaseModule.kt`).
   - Do **not** create or call manual singleton providers (e.g., `DatabaseProvider.kt` is deprecated/unused and should be removed rather than referenced).
4. **No Dead or Template Artifacts:**
   - Keep packages clean: remove unused imports (e.g., unused `androidx.room.Delete` in `PersonDao`), placeholder strings (`hello_blank_fragment`), and unused template assets (`Assets/index.html`) when no longer needed.

---

## 2. Financial & Domain Data Rules

1. **Zero Floating-Point Money Storage or Math:**
   - Never use `Float` or `Double` to store, sum, or subtract monetary values.
   - Always store amounts in **paise** as `Long` (`amountPaise`, where `₹100.00 = 10000L`).
2. **Safe Decimal Input Parsing:**
   - Parse user input strings using `BigDecimal` with explicit scale and rounding inside a `try/catch` block:
     ```kotlin
     BigDecimal(amountText)
         .setScale(2, RoundingMode.HALF_UP)
         .multiply(BigDecimal(100))
         .longValueExact()
     ```
   - Reject `null`, non-numeric, or `<= 0L` values before creating `TransactionEntity`.
3. **Single Source of Truth for Transaction Types:**
   - `"GIVEN"` = **To Receive** (user gave money; positive impact on net balance).
   - `"RECEIVED"` = **To Pay** (user received money; negative impact on net balance).
   - Avoid duplicating raw `"GIVEN"` / `"RECEIVED"` string literals across UI, ViewModels, UseCases, and DAOs—centralize them in a `TransactionType` enum/object.
4. **Standardized Net Balance Formula:**
   - Always compute balance consistently as:
     ```text
     netBalancePaise = totalGivenPaise - totalReceivedPaise
     ```
   - If `PersonEntity.openingBalance` is activated in the UI, incorporate it uniformly in `GetPersonBalanceUseCase`, `PersonListFragment`, and `MainActivity`.
5. **Centralized Currency & Date Formatting:**
   - Consolidate formatting (`MainActivity` uses `NumberFormat`, `PersonListFragment` / `PersonChatActivity` use `DecimalFormat`, `ChatTransactionAdapter` uses `String.format`) into a single shared formatter utility using `Locale("en", "IN")` so currency symbols, grouping (`₹#,##,##0.00`), and negative signs render identically across all screens.

---

## 3. Room Database & Persistence Rules

1. **UUIDs, Timestamps & Soft Deletes:**
   - Use `UUID.randomUUID().toString()` for primary keys (`id: String`).
   - Include `createdAt: Long`, `updatedAt: Long`, and `isDeleted: Boolean = false` on all persisted entities.
   - Never hard-delete user ledger rows (`DELETE FROM ...`); use soft deletes (`isDeleted = 1, updatedAt = :updatedAt`).
2. **Mandatory `isDeleted = 0` Filtering:**
   - Every `SELECT` query and aggregation (`SUM`, `EXISTS`, `COUNT`) in every DAO **must** filter `WHERE isDeleted = 0` (including `getPersonById` and `getTransactionById` unless intentionally querying archived/deleted records).
3. **Referential Integrity & Indexing:**
   - Keep `ForeignKey.RESTRICT` on `transactions.personId -> persons.id` and maintain `@Index` annotations on foreign keys (`personId`) and frequently sorted/filtered columns (`transactionDate`).
4. **Schema Migrations:**
   - `exportSchema = true` must stay enabled on `MeraKhataDatabase`.
   - Any entity or index change requires incrementing the database `version` and writing an explicit `Migration(oldVersion, newVersion)` tested with `androidx.room:room-testing`. Never enable `fallbackToDestructiveMigration()` in production builds.
5. **Aggregate in SQL, Not on the UI Thread:**
   - Prefer SQL aggregations (`TransactionDao.getTotalGivenByPerson`, `getTotalReceivedByPerson`, or a dedicated summary query) over collecting full `allTransactions` lists and filtering/summing on the main thread as data scales.

---

## 4. Coroutines, Flow & Lifecycle Rules

1. **Lifecycle-Aware Collection:**
   - In **Activities**: collect flows inside `lifecycleScope.launch { repeatOnLifecycle(Lifecycle.State.STARTED) { ... } }`.
   - In **Fragments & BottomSheets**: always use `viewLifecycleOwner.lifecycleScope.launch { viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) { ... } }` — never use the Fragment's own `lifecycleScope` for view updates.
2. **ViewModel State Exposure:**
   - Convert repository `Flow`s to `StateFlow` using:
     ```kotlin
     .stateIn(
         scope = viewModelScope,
         started = SharingStarted.WhileSubscribed(5000),
         initialValue = ...
     )
     ```
   - Do **not** call `.stateIn(viewModelScope, ...)` inside parameterized functions invoked repeatedly (like `getTransactionsByPerson(personId)` / `getPersonBalance(personId)`), as each call allocates a new `StateFlow` in `viewModelScope`. Expose the cold `Flow` directly or drive it via a `MutableStateFlow(personId)` + `flatMapLatest`.
3. **Never Block the Main Thread:**
   - Move `ContentResolver` queries (such as `AddPersonBottomSheet.loadContacts()`) and any heavy filtering/mapping off `Dispatchers.Main` onto `Dispatchers.IO` / `Dispatchers.Default` using `withContext(...)`.
4. **Cancel-Safe & View-Safe Async Work:**
   - Guard UI updates after `suspend` calls in Fragments/BottomSheets by launching on `viewLifecycleOwner.lifecycleScope` and checking binding availability.

---

## 5. UI, ViewBinding & RecyclerView Rules

1. **ViewBinding Hygiene:**
   - In every `Fragment` and `BottomSheetDialogFragment`, declare `private var _binding: ...? = null`, access via `private val binding get() = _binding!!`, and clear `_binding = null` in `onDestroyView()`.
2. **DiffUtil `ListAdapter` Only:**
   - All `RecyclerView` adapters (`PersonAdapter`, `ContactAdapter`, `ChatTransactionAdapter`) must extend `ListAdapter` with a proper `DiffUtil.ItemCallback` comparing stable IDs in `areItemsTheSame` and value equality in `areContentsTheSame`.
   - Never call `notifyDataSetChanged()`.
3. **RecyclerView Sizing:**
   - Only call `setHasFixedSize(true)` when the `RecyclerView`'s own outer width/height does not depend on adapter item count (e.g., `0dp` with `layout_weight="1"`). Remove it from wrapping lists inside bottom sheets or dynamic containers.
4. **Bottom Sheet & Keyboard Handling:**
   - Apply `bg_bottom_sheet` and `SOFT_INPUT_ADJUST_RESIZE` consistently for input-heavy bottom sheets, and avoid hardcoded pixel heights where `wrap_content` or responsive `maxHeight` works across screen sizes.

---

## 6. XML Resources, Styling & Accessibility Rules

1. **No Hardcoded Strings:**
   - All visible labels, button text, hints, `Toast` messages, and validation errors must live in `res/values/strings.xml` (`@string/...` in XML, `getString(R.string....)` in Kotlin) — never hardcode strings like `"Mera Khata"` or `"+ Add Person"` in layouts.
2. **No Hardcoded Colors or Dimensions:**
   - All colors in layouts and drawables (e.g., `bg_balance_card.xml`) must reference `@color/...` from `res/values/colors.xml`.
   - All paddings, margins, radii, icon sizes, and text sizes must reference `@dimen/...` from `res/values/dimens.xml` instead of raw `dp`/`sp` literals (such as `40dp` / `44dp` in `activity_person_chat.xml`).
3. **Color Contrast & Theme Consistency:**
   - Maintain WCAG AA contrast (`>= 4.5:1` for normal text, `>= 3:1` for large/bold text) on every component. Avoid light text on pastel surfaces (e.g., `@color/text_white` on `#DCE8FA` / `#DCE7F9`, or `#DCE7F9` text on `#E8EEFA` in `tvPersonInitial` / `item_person.xml` / `item_contact.xml`). Use dark foreground colors (`@color/text_primary` or a darker brand shade) on light pastel backgrounds.
   - Explicitly define `values-night/colors.xml` or force Light Mode (`AppCompatDelegate.MODE_NIGHT_NO`) until dark-mode colors are fully designed, since `Theme.Material3.DayNight.NoActionBar` is active.
4. **Accessibility:**
   - Every `ImageButton` and `ImageView` must define a meaningful localized `android:contentDescription` (or `@null` for purely decorative icons).
   - Interactive touch targets (buttons, filter chips, back icons) should be at least `48dp` tall/wide or have adequate touch padding.
5. **Clean XML:**
   - Remove redundant `xmlns:android` declarations on nested views (e.g., inner `LinearLayout` in `fragment_transactions.xml`).

---

## 7. Contacts, Permissions & Input Normalization Rules

1. **Graceful Permission Handling:**
   - Request `Manifest.permission.READ_CONTACTS` using `ActivityResultContracts.RequestPermission`.
   - When permission is denied, never block the user—display a clear message and keep manual person creation accessible.
2. **Phone Number Normalization:**
   - Normalize phone numbers (strip spaces, hyphens, parentheses, and handle `+91` / leading `0` consistently) before calling `isPhoneNumberExists(phone)` and before persisting `PersonEntity.phone`, preventing duplicate entries like `"+91 98765 43210"` vs `"9876543210"`.
3. **Scoped Exception Handling:**
   - Catch specific exceptions (`SecurityException`, `NumberFormatException`, `ArithmeticException`, `SQLiteException`) rather than broad `Exception`, and show actionable user feedback without exposing internal details.

---

## 8. Code Style, Testing & Build Rules

1. **Kotlin Formatting:**
   - Follow `kotlin.code.style=official` (4-space indentation, concise expression bodies where appropriate, sorted/clean imports, no unused code).
2. **Testing Requirements:**
   - **Unit Tests (`app/src/test`):** Required for all UseCases (especially validation and balance calculations), ViewModels (using coroutine test dispatchers), and amount/date/phone formatters.
   - **Instrumented / Room Tests (`app/src/androidTest`):** Required for DAO queries (`isDeleted = 0`, sorting, `SUM` aggregations), `ForeignKey.RESTRICT` constraints, and database migrations using `androidx.room:room-testing`.
3. **Build & Release Hygiene:**
   - Keep dependencies centralized in `gradle/libs.versions.toml` (no hardcoded version strings in `app/build.gradle.kts`).
   - Before release builds (`optimization.enable = true`), add explicit R8/ProGuard keep rules in `app/src/main/keepRules/rules.keep` for any reflection/JS-interface or serialization models.
