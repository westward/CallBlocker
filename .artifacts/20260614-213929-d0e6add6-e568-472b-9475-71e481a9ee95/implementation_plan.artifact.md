# Unified Rules System Implementation Plan

This plan outlines the transition from a simple `blacklist` table to a more comprehensive `rules` table that supports both Blacklist and Whitelist functionality. It also includes refactoring the UI to a unified "Rules" screen with tabs.

## User Review Required

- **Data Migration**: Existing blacklisted numbers will be automatically migrated to the new `rules` table with the `type` set to Blacklist.
- **UI Change**: The "Blacklist" navigation item will now point to a "Rules" screen containing two tabs: Blacklist and Whitelist.
- **Whitelist Priority**: The system will be updated to check the Whitelist first. If a number is whitelisted, it will be allowed regardless of other settings.

## Proposed Changes

### 1. Model & Persistence

#### [RuleEntity.java](file:///C:/WORK/Westward/SMSCallBlocker2/app/src/main/java/ua/cv/westward/blocker/model/entity/RuleEntity.java) [NEW]

- Define `RuleEntity` with fields: `id`, `type`, `phoneNumber`, `addedAt`, `blockCalls`, `blockSms`, `autoDelete`, `note`.
- Constants: `TYPE_BLACKLIST = 0`, `TYPE_WHITELIST = 1`.

#### [RuleDao.java](file:///C:/WORK/Westward/SMSCallBlocker2/app/src/main/java/ua/cv/westward/blocker/persistence/dao/RuleDao.java) [NEW]

- Provide methods: `insert`, `update`, `delete`, `getAllByType(int type)`, `findByNumber(String number)`, `countByType(int type)`.

#### [RuleRepository.java](file:///C:/WORK/Westward/SMSCallBlocker2/app/src/main/java/ua/cv/westward/blocker/persistence/repository/RuleRepository.java) [NEW]

- Centralize logic for managing rules.
- Method `checkRule(String number)` to retrieve a rule for a specific number.

#### [AppDatabase.java](file:///C:/WORK/Westward/SMSCallBlocker2/app/src/main/java/ua/cv/westward/blocker/persistence/AppDatabase.java)

- Add `RuleEntity` to the database.
- Bump version to 5.
- Implement manual migration `MIGRATION_4_5` to migrate data from `blacklist` to `rules` and drop the old table.

---

### 2. Business Logic Update

#### [SmsReceiver.java](file:///C:/WORK/Westward/SMSCallBlocker2/app/src/main/java/ua/cv/westward/blocker/system/SmsReceiver.java), [CallScreening.java](file:///C:/WORK/Westward/SMSCallBlocker2/app/src/main/java/ua/cv/westward/blocker/system/CallScreening.java), [CallReceiver.java](file:///C:/WORK/Westward/SMSCallBlocker2/app/src/main/java/ua/cv/westward/blocker/system/CallReceiver.java), [NotificationListener.java](file:///C:/WORK/Westward/SMSCallBlocker2/app/src/main/java/ua/cv/westward/blocker/system/NotificationListener.java)

- Replace `BlacklistRepository` with `RuleRepository`.
- Implement whitelist check: if `rule.type == TYPE_WHITELIST`, allow immediately.
- Update `ReceiverEntryPoint.java` to provide `RuleRepository`.

---

### 3. UI Refactoring

#### [RulesFragment.java](file:///C:/WORK/Westward/SMSCallBlocker2/app/src/main/java/ua/cv/westward/blocker/ui/rules/RulesFragment.java) [NEW]

- Host `TabLayout` and `ViewPager2` for Blacklist/Whitelist tabs.

#### [RulesListFragment.java](file:///C:/WORK/Westward/SMSCallBlocker2/app/src/main/java/ua/cv/westward/blocker/ui/rules/RulesListFragment.java) [NEW]

- Reusable fragment for displaying the list of rules (filtered by type).

#### [RulesViewModel.java](file:///C:/WORK/Westward/SMSCallBlocker2/app/src/main/java/ua/cv/westward/blocker/ui/rules/RulesViewModel.java) [NEW]

- Manage data and actions for both lists.

#### Layouts

- Rename and update `blacklist_fragment.xml` to `rules_fragment.xml`.
- Create `rules_list_fragment.xml`.
- Update `blacklist_edit.xml` to a more generic `rule_edit.xml`.

---

### 4. Integration & Cleanup

- Update `CallLogViewModel`, `SmsDetailViewModel`, `SmsListViewModel`, `StatsViewModel` to use `RuleRepository`.
- Delete old `Blacklist` related classes and resources.

## Verification Plan

### Automated Tests
- Since this is a major architectural change, I will verify by building and running the app.
- I will check the Room migration by inspecting the database schema after deployment.

### Manual Verification
- **Migration**: Verify that existing blacklisted numbers are still present after the update.
- **Whitelist**: Add a number to Whitelist and verify it's not blocked even if "Block unknown" is ON.
- **Blacklist**: Verify that blacklisted numbers are still blocked.
- **UI**: Ensure the new "Rules" screen works correctly with tabs and FAB.
- **Duplicate Prevention**: Verify that a number cannot be added to Whitelist if it's already in Blacklist (and vice-versa) via the unique index constraint.
