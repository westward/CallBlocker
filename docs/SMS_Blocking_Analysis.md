# SMS Blocking — Root Cause Analysis & Improvement Ideas

## 1. Why SMS Aren't Actually Being Blocked

### 1.1 Primary Bug — `abortBroadcast()` Called Asynchronously (Code Defect)

**This is the main reason SMS pass through even though the log says "SMS blocked from …".**

`SmsReceiver.onReceive()` builds an RxJava chain and calls `.subscribe()`.  
`RxUtils.applySingleSchedulers()` expands to:

```java
.subscribeOn(Schedulers.io())
.observeOn(AndroidSchedulers.mainThread())
```

This means:
1. `.subscribe()` schedules work on an IO thread and returns **immediately**.
2. `onReceive()` returns to the Android framework.
3. Android's broadcast dispatcher sees that `onReceive()` finished and delivers the
   broadcast to every lower-priority receiver (Samsung Messages, the system, etc.).
4. Only *after all that* does the IO thread complete, post back to the main looper,
   and call `abortBroadcast()` inside `doOnSuccess`.

At step 4, `abortBroadcast()` is a **complete no-op** — the broadcast chain has already
ended.  The log message is printed, the DB row is stored as `isBlocked = true`, but the
SMS was never actually suppressed.

**Fix applied:** Use `goAsync()` to hold the broadcast result open, run the chain
exclusively on `Schedulers.io()` (no `observeOn(mainThread)`), call
`pendingResult.abortBroadcast()` before `pendingResult.finish()`:

```java
final PendingResult pendingResult = goAsync();

blacklistRepository.isNumberBlocked(smsInfo.sender)
    ...
    .subscribeOn(Schedulers.io())          // IO only — no observeOn(mainThread)
    .doOnSuccess(blocked -> {
        if (blocked) {
            pendingResult.abortBroadcast(); // abort BEFORE finish()
        }
    })
    .doFinally(pendingResult::finish)      // always release the record
    .subscribe();
```

`PendingResult.abortBroadcast()` works even from a background thread, because the
framework only consults the abort flag when `finish()` is called, not when
`onReceive()` returns.

> **Note:** `goAsync()` gives roughly 10 seconds on modern Android (AOSP) /
> ~60 seconds on some older OEM builds. The IO chain (DB lookup + insert) completes
> in milliseconds so this budget is not a concern.

---

### 1.2 Secondary Issue — Samsung One UI Bypasses the Standard Broadcast Mechanism

Even with the code fix, some Samsung devices (M51 and similar) may still deliver SMS
to Samsung Messages regardless of `abortBroadcast()`.

**Why it happens:**

| Layer | What happens |
|-------|--------------|
| Modem / RIL | Raw PDUs arrive from the baseband |
| `com.samsung.android.messaging` (privileged) | Samsung's Messages app is a *privileged system app* and can be registered at the `PRIVILEGED_SMS` level, below the public broadcast. Some One UI builds deliver the SMS directly to the default SMS app at the RIL/framework level before any broadcast fires. |
| `SMS_RECEIVED` broadcast | Third-party apps (including this blocker) receive the broadcast here. `abortBroadcast()` only stops receivers *below* ours in this layer. |

In short: the Samsung app may have already received and stored the message before our
`BroadcastReceiver` even wakes up.

**Workarounds (see Section 2 for details):**

- Make this app the **default SMS application** — the system then routes delivery
  through the default app's `SmsDeliverReceiver`, and third-party apps only get
  the `SMS_RECEIVED` broadcast (which the default app does *not*).
- Use `SmsManager` / `VisualVoicemailSmsFilter` APIs on API 26+ to intercept at
  a deeper layer.

---

### 1.3 Tertiary Issue — `isAlphanumeric()` Always Matches Pure Digits

```java
// Current code:
return settings.getBoolean(BLOCK_ALPHA_SENDERS) && StringUtils.isAlphanumeric(entity.phoneNumber);
```

`StringUtils.isAlphanumeric("12345")` returns **true** — digits are alphanumeric.
This means "Block alphanumeric senders" accidentally blocks **every number**, not
just short-codes like "Amazon" or "PayPal".

**Fix:**

```java
// Only match senders that contain at least one letter (true alphanumeric short-codes):
return settings.getBoolean(BLOCK_ALPHA_SENDERS)
    && !entity.phoneNumber.isEmpty()
    && !entity.phoneNumber.chars().allMatch(Character::isDigit)  // has non-digit chars
    && StringUtils.isAlphanumeric(entity.phoneNumber);           // only letters/digits (no '+', '-')
```

Or more readably:

```java
private static boolean isAlphaSender(String number) {
    return number != null
        && !number.isEmpty()
        && number.chars().anyMatch(Character::isLetter);
}
```

---

## 2. Improvement Ideas

### Idea A — Become the Default SMS App (Most Effective)

When this app is set as the **default SMS app**, Android routes incoming SMS through
`SmsDeliverReceiver` instead of broadcasting `SMS_RECEIVED` to all apps.
Samsung Messages and other apps then receive *no* notification at all unless the default
app forwards the message.

**What it requires:**
- Declare `SmsDeliverReceiver` (for delivered SMS) and `SmsReceiver` (WAP push, etc.)
- Implement `SmsDeliverReceiver.onReceive()` — blocked SMS are simply not stored.
- Provide a minimal messaging UI so users can still read their SMS inside the app, or
  forward allowed messages to Samsung Messages via the `ACTION_SENDTO` intent.

**Pros:** Absolute blocking power, no Samsung bypass.  
**Cons:** Requires a functional SMS UI — more work.

---

### Idea B — Use `TelecomManager` / `CallScreeningService` for Future Calls Consistency

Already implemented for calls (`CallScreening`). Extend the same pattern to SMS via
`CarrierMessagingService` (API 22+):

```xml
<service android:name=".system.SmsCarrierService"
    android:permission="android.permission.BIND_CARRIER_MESSAGING_SERVICE">
    <intent-filter>
        <action android:name="android.service.carrier.CarrierMessagingService"/>
    </intent-filter>
</service>
```

`CarrierMessagingService.onReceiveTextSms()` is invoked **before** `SMS_RECEIVED` is
broadcast and can return `RECEIVE_OPTIONS_DROP` to silently drop the message system-wide
(even before Samsung Messages sees it).  
**Limitation:** The carrier app must be associated with the SIM, or the device must
grant it via `RoleManager.ROLE_SMS`.

---

### Idea C — In-Memory Blacklist Cache to Eliminate DB Latency

Even with the `goAsync()` fix, every SMS triggers a DB roundtrip before the block
decision is made. A small in-memory cache (e.g. a thread-safe `LruCache` or a
`Set<String>` snapshot updated on DB changes via `Room`'s `Flow`/`LiveData`) would:

- Make the blocking decision in < 1 ms.
- Remove the risk of the 10-second `goAsync()` budget being stressed under load.

```java
// In ReceiverEntryPoint / a new @Singleton:
@Singleton
public class BlacklistCache {
    private volatile Set<String> blockedNumbers = Collections.emptySet();

    // Call on DB change (Room Flow observer in Application):
    public void update(List<BlacklistEntity> list) {
        blockedNumbers = list.stream()
            .filter(e -> e.blockSms)
            .map(e -> e.phoneNumber)
            .collect(Collectors.toUnmodifiableSet());
    }

    public boolean isBlocked(String normalizedNumber) {
        return blockedNumbers.contains(normalizedNumber);
    }
}
```

With a cache, the `onReceive()` path becomes **synchronous** and no `goAsync()` is
even needed for the blocking decision (though `goAsync()` is still needed for the
async DB insert).

---

### Idea D — Regex / Pattern Matching in Blacklist

Current blacklist matches by exact normalized phone number. Add support for:

| Pattern type | Example | Matches |
|---|---|---|
| Prefix wildcard | `+380*` | Any Ukrainian number |
| Regex | `^\d{4}$` | Any 4-digit short code |
| Contains keyword | `SPAM` (sender) | Body text contains "SPAM" |

Store a `matchType` enum column in `BlacklistEntity` and evaluate in `shouldBlockSms`.

---

### Idea E — Keyword Filtering in SMS Body

Add a separate `KeywordBlacklist` table with words/regex patterns. In `shouldBlockSms`:

```java
if (settings.getBoolean(BLOCK_KEYWORDS)) {
    for (String pattern : keywordRepository.getCachedPatterns()) {
        if (smsInfo.body.toLowerCase().contains(pattern)) return true;
    }
}
```

This catches spam that comes from constantly rotating short-codes (OTP farms, phishing).

---

### Idea F — Spam Score / Heuristics

Add a lightweight scoring engine that checks several signals and blocks if the score
exceeds a threshold:

| Signal | Score |
|---|---|
| Alphanumeric sender | +2 |
| Not in contacts | +1 |
| Body contains URL | +2 |
| Body contains prize/lottery keywords | +3 |
| Message received between 00:00–07:00 | +1 |

This reduces false positives compared to binary flags.

---

### Idea G — Export Blocked SMS Log

Allow users to export the blocked SMS list as a CSV / JSON file via the existing
`FileProvider` declaration. Useful for auditing and reporting spam numbers.

---

## Summary Table

| Issue | Severity | Fixed? |
|---|---|---|
| `abortBroadcast()` called after `onReceive()` returns | 🔴 Critical | ✅ Fixed (goAsync) |
| Samsung One UI bypasses broadcast mechanism | 🟠 High | ⚠️ Workaround: become default SMS app |
| `isAlphanumeric` blocks all numeric senders | 🟡 Medium | ❌ Needs fix |
| No in-memory cache → DB latency on every SMS | 🟡 Medium | 💡 Idea C |
| No body/keyword filtering | 🟢 Low | 💡 Idea E |
| No pattern/wildcard matching | 🟢 Low | 💡 Idea D |

