# Myelin

**Disco ergo sum** (I learn, therefore I am)

Myelin is an Android study app that helps students plan, time and track their study. It's named after myelin, the coating that grows around nerve fibres as a skill is practised, and the app grows a little neuron as you study.

Built with Kotlin and Jetpack Compose for a mobile development module.

## Features

- **Accounts:** sign up and log in with email and password. Each user's data is private to them.
- **Myelin brain visual:** an animated neuron that grows a piece of myelin at each of 7 levels (Neuron to Genius), with a signal that speeds up as you level up. Tap it to preview every level.
- **Home:** quote of the day, your level and day streak, time studied, and a weekly goal bar for your current plan, or a plan recommended from your study habits.
- **Study plans:** 5 ready-made plans, or create your own with chips, a slider and tappable days.
- **Study timer:** stopwatch or Pomodoro mode (using your plan's session length) with breaks, plus a sound and confetti when you finish.
- **Focus checks:** the light sensor checks your lighting, and the microphone measures noise in decibels.
- **Progress:** study time for the last 24 hours, 7 days and all time, with a list of past sessions.
- **Badges:** 8 badges with Latin names and English meanings, such as *Cogito* for your first session and *Noctua* for studying after 10pm.
- **Dark and light mode**, saved per user.

## Built with

| Resource | Used for |
| --- | --- |
| Kotlin, Jetpack Compose, Material 3 | The whole app |
| MVVM (ViewModel, StateFlow) and coroutines | App data and background work |
| Firebase Authentication | Sign up, log in and log out |
| Cloud Firestore | Saving each user's sessions, plans, badges and settings |
| [ZenQuotes API](https://zenquotes.io) with Retrofit and Gson | Quote of the day |
| [Konfetti](https://github.com/DanielMartinus/Konfetti) | Confetti |
| Light sensor and microphone | Focus checks |

## How to run it

1. Clone the repo:
   ```
   git clone https://github.com/ZacRing/Myelin_Study_App.git
   ```
2. Open the folder in **Android Studio** and let Gradle sync.
3. Run it on an emulator or phone with **Android 15 (API 35) or newer**.
4. Sign up with any email and password to start.

## Using your own Firebase project (optional)

The app is connected to my Firebase project through `app/google-services.json`. To use your own instead:

1. Create a project in the [Firebase console](https://console.firebase.google.com) and add an Android app with the package name `com.example.myelin`.
2. Download its `google-services.json` and replace the one in the `app` folder.
3. Turn on **Authentication → Sign-in method → Email/Password**.
4. Create a **Firestore** database and publish these rules:
   ```
   rules_version = '2';
   service cloud.firestore {
     match /databases/{database}/documents {
       match /users/{userId}/{document=**} {
         allow read, write: if request.auth != null && request.auth.uid == userId;
       }
     }
   }
   ```

## Credits

- Quotes from [ZenQuotes](https://zenquotes.io)
- Celebration sound from [Pixabay](https://pixabay.com)
- Confetti by the [Konfetti](https://github.com/DanielMartinus/Konfetti) library

## Author

Isaac Ring