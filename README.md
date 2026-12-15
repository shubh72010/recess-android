# EduMart — cafeteria and uniform store

An offline-first Android prototype for a school: parents order and pay (simulated) for their
child's lunch or uniform, students show a single-use collection code, and staff run the menu,
the uniform sizes and the counter.

Everything runs on the device. No Firebase, no Supabase, no network permission, no API keys.

| Sign in | Staff dashboard | Order with collection code |
|---|---|---|
| ![Sign in](docs/screenshots/01-sign-in.png) | ![Staff dashboard](docs/screenshots/03-staff-dashboard.png) | ![Order detail](docs/screenshots/05-order-token.png) |

## Download

One-tap install from the [EduMart website](https://shubh72010.github.io/recess-android/) (always
points at the latest release), or grab the APK from
[Releases](https://github.com/shubh72010/recess-android/releases/latest).

```bash
adb install -r EduMart-1.2.0.apk
```

Requires Android 7.0 (API 24) or newer. The APK is signed with a project self-signed key, so it
installs over `adb`/sideload but is not on the Play Store. The app is fully offline: clearing app
data reseeds the demo accounts, menu and orders.

## Repository audit

The project started from an empty directory, so the toolchain was matched to a verified working
Android setup on the development machine rather than picking newest versions blind:

| Piece | Version | Why |
|---|---|---|
| Gradle | 9.5.0 | already cached locally |
| AGP | 9.2.1 | same as the other working projects on this machine |
| Kotlin | 2.2.10 | AGP 9 built-in Kotlin |
| Compose BOM | 2026.02.01 | verified locally |
| compileSdk / targetSdk | 37.1 / 36 | Compose + lifecycle 2.11 require API 37 |
| Room + KSP | 2.7.1 / 2.2.10-2.0.2 | offline persistence |
| Navigation Compose | 2.9.8 | single-activity navigation |

No Hilt, no Retrofit, no Coil: one module, manual DI (`AppContainer`), Room for storage,
Navigation Compose for screens.

## Architecture

```
domain/      pure rules — Cart, OrderWorkflow, OrderService, CollectionTokens, payment provider
data/db      Room entities, DAOs, converters
data/repo    repository interfaces + Room implementations (backend-ready seam)
data/seed    seed accounts, menu, orders in several states
ui/          Compose screens, per-role navigation, ViewModels, design system
```

- **Money** is stored in paise (`Int`). `formatPaise` is the only formatter.
- **Sizes** are per-item (`food_items.sizes`, comma-separated in Room) and chosen on the item
  screen. The cart key is `(foodItemId, size)`, so the same shirt in 32 and 34 stays two lines,
  and `order_items.size` freezes the choice into history. `OrderService` rejects a missing or
  unknown size before charging.
- **Prices are never taken from the client.** `OrderService.placeOrder` re-reads the catalogue,
  recomputes totals, writes name/price snapshots into `order_items`, then charges.
- **Payment** goes through `PaymentProvider`. `MockPaymentProvider` is offline, explicitly
  simulated (`paymentMethod = MOCK_SIMULATED`, `SIM-` reference) and declines when asked to.
  Replace it with a school-authorised gateway; nothing else changes.
- **Status changes** are centralised in `OrderWorkflow`. Staff walk
  `PLACED → ACCEPTED → PREPARING → READY`; parents can cancel only `PLACED` (or
  `PENDING_PAYMENT`); students never change status. Hand-over is *not* a status button:
  it is `OrderService.collect(token, staffId)`, which requires staff, a `READY` order and an
  unused token, and updates with a conditional SQL statement so a token cannot be reused.
- **Duplicate orders** are blocked by `clientRequestId` (one per checkout attempt, unique index);
  conditional transition updates stop concurrent double-status-changes.
- **Order creation** is transactional in Room (`insertOrderWithItems`). Payment happens before
  the write, so a declined payment leaves no order.
- **Authorization** is local: parent→child links are checked on placement and in every listed
  query (student orders by studentId, parent orders by parentId, staff queue by role). This is a
  local prototype, so these checks are app-level, not server-level.

## Roles and screens

- **Student** — home (ready-order banner, open orders), menu, item detail, order list and detail
  with the collection code, profile. Cannot order.
- **Parent** — menu and uniform store with quick add, item detail with size chips, cart, checkout
  (child selector, note, simulated payment), confirmation with collection code, order history and
  detail.
- **Staff** — dashboard (today's counts, ready queue, management links), kitchen board with token
  verification, order detail with legal status actions, menu management (add, edit, price,
  availability), availability board, reports (status breakdown, top sellers), profile.

Bottom navigation is role-specific; pushed screens keep a back button. Shared screens: menu,
item detail, order list, order detail, profile, confirmation.

## Seed data

4 categories (Patties, Snacks, Beverages, Uniforms), 13 items (two sold out), 3 students,
3 parents (one linked child each), 2 staff accounts, and 6 orders across `PLACED`, `PREPARING`,
`READY`, `COLLECTED` (×2), `CANCELLED`. The five uniform items come in sizes 24–40. Prices are
fictional demo values.

Version 1.1.0 ships a Room migration from the 1.0.0 database: Burgers and Chinese are removed,
the uniform category and its items are added, and existing orders keep their name/price snapshots.

Sign in as:

| Role | Account |
|---|---|
| Parent | Meera Sharma (linked to Aarav), Rohan Patel (Diya), Ananya Nair (Kabir) |
| Student | Aarav Sharma, Diya Patel, Kabir Nair |
| Staff | Suman Kulkarni (manager), Rajesh Iyer (counter) |

The seeded `READY` order for Diya Patel has code **RC-7T3HN** — useful for trying verification.
Room seeds once; clear app data (`adb shell pm clear com.recess.app`) to reseed.

## Build and run

```bash
./gradlew :app:assembleDebug          # debug APK
./gradlew :app:testDebugUnitTest      # 26 unit tests
./gradlew :app:lintDebug              # lint
./gradlew :app:assembleRelease        # signed release APK (see below)
adb install -r app/build/outputs/apk/release/app-release.apk
```

JDK 21 is pinned in `gradle.properties` (`/usr/lib/jvm/java-21-openjdk`); the Android SDK is
located through `ANDROID_HOME`.

### Release signing

Release signing reads an untracked `keystore.properties` at the repo root, so no key material is
committed:

```properties
storeFile=/absolute/path/to/release.jks
storePassword=…
keyAlias=recess
keyPassword=…
```

Without that file the release variant still assembles, but stays unsigned.

## Tests

JVM tests cover the business rules that matter (26 total):

- cart maths, quantity caps, line caps, merge and removal, and per-size cart lines
- catalogue repricing, snapshots, sold-out and unknown-item rejection
- uniform sizes: required for sized items, validated against the catalogue, frozen on the line
- payment decline creates nothing; retried checkout returns the same order
- parent cancellation window, cross-parent cancellation refusal
- status path enforcement for staff, parent and student
- collection codes: ready-only, staff-only, single use, normalisation and format
- money formatting

```bash
./gradlew :app:testDebugUnitTest
```

## Deliberately out of scope

- No real payment gateway, no cloud sync, no push notifications (local only).
- Collection uses a typed code, not a QR image. A QR renderer would mean another dependency.
- No remote error handling: Room is local, so screens handle empty/loading states and
  operational errors (sold out, declined payment, illegal transitions) rather than network errors.
- Auth is a prototype account picker, not a password or server-enforced identity system.
- Staff can edit price, description and availability, but not the uniform size range of an item
  (sizes are seeded with the catalogue).
- Release builds keep R8 disabled to avoid shipping an unverified shrinker config; the APK is
  therefore larger than a production build would be.
