# SMS Call Blocker

A blocker of unwanted incoming calls and SMS. For anyone who is tired of daily fraudulent calls, or of SMS offering crap you absolutely don't need.

## Features

- Block incoming calls: hidden, unknown, or blacklisted by you;
- Block SMS: from unknown senders, advertisers or sellers, or blacklisted by you;
- Manage incoming calls and SMS: blacklist, whitelist, delete;
- A simple check of an unknown caller's number;
- 100% standalone: no accounts anywhere, none of your personal data is sent or shared.

## Why this project

We all get unwanted, annoying phone calls. Every day SMS with 'unique deals', 'great sales' or 'join smth' keep falling on us.
Once, for no reason I could figure out, I came under a phone attack from debt collectors, even though I have never taken out a single loan in my life. I realized that the only way to stop it was to block everything unrelated to me.
I found an app in the Play Store and started using it. I even bought the paid version, a cheap one-time purchase.

Then its author abandoned the app, so one day I thought: 'Hmm. I'm an Android dev with 15 years of experience. Why can't I write an app for myself?' That's how this project appeared.

Based on my experience, it was built with Java, XML Views UI, RxJava 2 (I'm a big fan of the Rx philosophy), and the best practices I have learned over the years. At work, I'm part of a 10+ year-old Android project, also based on Java, so this choice of frameworks was natural for me.
But when, in 2026, Google said that their Material Expressive components library 1.14 (XML Views) would be the last release, it was a loud alarm bell: we need to plan the migration to Kotlin and Jetpack Compose. So I started a step-by-step migration in this pet project as well.

I'm happy that Kotlin and Java, XML Views and Compose can interoperate and coexist, so the migration isn't a one-moment explosion of the whole project.
I'm also happy that the existing philosophy of ViewModels with their states, UDF and business-logic flows is kept.

## Architecture

All of the app's existing business logic is based on RxJava.
Why?

A presentation by Jake Wharton was once a revelation for me.
He said that on Android everything — system events, network, I/O, even the user's UI interactions — is in fact asynchronous.
I've had my fill of callback hell in my developer life, so when I got the RxJava ideas, I found that reactive, functional-style flows let you
write top-level business logic as 'do this, and that, and that, repeat x, on error do that', no matter how complex and/or asynchronous the tasks or steps under the hood are.

During the migration to Kotlin, I'm trying to carry the functional RxJava philosophy over to Kotlin with Flows.

So:
- Java + XML + RxJava: 5 screens (SMS list and SMS details, rules, settings, about). MVVM with UDF: a single, serial UI events flow per screen (`Relay` + `concatMapCompletable`).
- Kotlin + Compose + Flow: 3 screens. Call log and statistics are fully in Kotlin, MVI-style: an immutable `UiState` in a `StateFlow`, user actions as a sealed `Action` type processed one by one by a single collector, one-off messages and navigation through separate `Channel`s. The event log has a Compose UI on top of the existing Java/RxJava ViewModel.
- Java–Kotlin bridge: Compose screens live inside the existing fragments (`ComposeView`); coroutines call the existing RxJava repositories via `kotlinx-coroutines-rx2` (`await()`).
- Common: Room, Hilt (Dagger) for both Java and Kotlin code (KSP), a single `:app` module.

## Tech stack

Kotlin, Java, Jetpack Compose (Material 3), Coroutines/Flow, RxJava 2, Hilt (KSP), Room, Navigation (fragments). minSdk 29, targetSdk 36.

## Build

Open the project in a recent Android Studio, or build from the command line:

```
./gradlew assembleDebug
```

Required permissions:
- Contacts: optional, but recommended — that's how the app can tell whether an incoming call is from someone you know.
- Phone calls, Phone state, Answer calls, Read SMS, Receive SMS: well, it's a call blocker app. It can't automagically do its job without these permissions.

No Internet permission! The app doesn't send anything anywhere.

## Tests

- Unit tests (JUnit, ~70 tests) cover the pure logic where bugs hide easily: phone number matching, list filters, time ranges for statistics and deletion, URL safety in SMS links, blocked SMS notification lines.
- Compose UI tests cover the call log screen: menu actions, error state with Reload, group deletion.
- ViewModel tests for the Kotlin screens are next on the list.

```
./gradlew testDebugUnitTest          # unit tests
./gradlew connectedDebugAndroidTest  # UI tests, on an emulator
```

UI tests reinstall the app, which wipes its data — run them on an emulator, not on your everyday phone.

## Working with an AI assistant

The app was written at the beginning of 2026, along with the rise of AI.
My first experiments — sometimes impressive, sometimes disappointing — started a year earlier with MS Copilot and ChatGPT.
Then came far more serious use, including at work: GitHub Copilot and, finally, Claude Code.

However, the project was written by me, based on my own architecture decisions and experience.
It's not the result of a few-hour prompt that generated the project from scratch.
While building the UI, I was learning in parallel how to use the just-released, last Google Material components library for XML Views,
because I wanted to learn it on my pet project and then transfer the knowledge to projects at work.

Now AI is used in this project to work through the migration to Kotlin + Compose and gain that experience,
and to sketch, implement and review small improvements and bug fixes.

## License

MIT — see [LICENSE](LICENSE).
