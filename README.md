<div align="center">

<img src="assets/header.svg" alt="SKT Flow" width="100%"/>

<img src="assets/typing.svg" alt="Features" width="700"/>

<br/>

`Android` &nbsp;•&nbsp; `Kotlin` &nbsp;•&nbsp; `Jetpack Compose` &nbsp;•&nbsp; `Media3` &nbsp;•&nbsp; `Firebase`

<br/>

### [⬇️ **DOWNLOAD APK**](https://github.com/sumitkumartiwari19-sudo/SKT-Flow/releases/latest) &nbsp;&nbsp;|&nbsp;&nbsp; [🐞 **REPORT BUG**](https://github.com/sumitkumartiwari19-sudo/SKT-Flow/issues)

</div>

---

## 🌟 About

**SKT Flow** is a free, ad-light music streaming app for Android that brings a **YouTube Music-style experience** to your pocket — without the clutter.

It is built from scratch with **Jetpack Compose**, so every screen, drag gesture and transition feels fluid. Your library follows you everywhere through **Google Sign-In and Firestore cloud sync**, lyrics scroll along with the song **word by word**, and the whole app can be restyled with **glass themes and Material You colors** to match your mood.

> 🎧 *Open the app, your music is already waiting — Home loads instantly from cache.*

---

## 📱 Screenshots

<div align="center">

<table>
  <tr>
    <td align="center"><img src="screenshots/home.png" width="210"/><br/><b>🏠 Home</b></td>
    <td align="center"><img src="screenshots/search.png" width="210"/><br/><b>🔍 Search</b></td>
    <td align="center"><img src="screenshots/player.png" width="210"/><br/><b>▶️ Player</b></td>
  </tr>
  <tr>
    <td align="center"><img src="screenshots/lyric.png" width="210"/><br/><b>📝 Lyrics</b></td>
    <td align="center"><img src="screenshots/more.png" width="210"/><br/><b>➕ More</b></td>
    <td align="center"><img src="screenshots/setting.png" width="210"/><br/><b>⚙️ Settings</b></td>
  </tr>
</table>

</div>

---

## ✨ Features

### 🎶 Listening
| | |
|---|---|
| **Smart Home** | Quick Picks, Trending, Featured Playlists, New Releases and Speed Dial — cached for an instant first screen |
| **Powerful Search** | Find songs, artists and albums with music-focused filters |
| **Fluid Player** | Mini-to-expanded drag transition, auto-next, Up Next queue and Related tab |
| **Offline Downloads** | Save your favourite songs and play them without internet |

### 📝 Lyrics
| | |
|---|---|
| **Synced Lyrics** | Line-by-line and word-by-word highlighting where available |
| **Multi-provider lookup** | Lyrics are fetched automatically from several sources — no setup needed |
| **Lyrics tools** | Copy, translate, transliterate and refresh right from the player |

### ☁️ Your Library, Everywhere
| | |
|---|---|
| **Google Sign-In** | One tap login |
| **Cloud Sync** | Likes, playlists and recently played stay in sync across devices |
| **Home Screen Widgets** | Light, dark and frosted widgets that follow the player in real time |

### 🎨 Personalization
| | |
|---|---|
| **Themes** | Light / dark with Material You dynamic colors |
| **Glass Styles** | Switch between three glass looks from Settings |
| **Swipe Animations** | Choose how the mini player reacts to your gestures |

---

## 🧱 Architecture

```mermaid
flowchart LR
    UI["🎨 Jetpack Compose UI"] --> VM["🧠 ViewModels (MVVM)"]
    VM --> REPO["📦 Repositories"]
    REPO --> EXT["🌐 NewPipe Extractor"]
    REPO --> DB["💾 Room / DataStore"]
    REPO --> FB["☁️ Firebase Auth + Firestore"]
    VM --> PLAYER["▶️ Media3 / ExoPlayer"]
    PLAYER --> WID["🧩 Widgets"]
```

---

## 🛠️ Tech Stack

<div align="center">

| Layer | Technology |
|:---:|:---:|
| Language | Kotlin |
| UI | Jetpack Compose |
| Playback | Media3 / ExoPlayer |
| Streaming | NewPipe Extractor |
| Backend | Firebase Auth & Firestore |
| Local | Room · DataStore |
| DI | Hilt |
| Pattern | MVVM |

</div>

---

## 🚀 Getting Started

<details>
<summary><b>📥 Install the app</b></summary>

1. Open the [Releases](https://github.com/sumitkumartiwari19-sudo/SKT-Flow/releases/latest) page
2. Download the latest `.apk`
3. Allow *Install from unknown sources* if asked
4. Sign in with Google and enjoy 🎶

</details>

<details>
<summary><b>🏗️ Build from source</b></summary>

```bash
git clone https://github.com/sumitkumartiwari19-sudo/SKT-Flow.git
cd SKT-Flow
./gradlew assembleDebug
```

Add your own `google-services.json` (Firebase) before building.

</details>

---

## 👨‍💻 Developer

<div align="center">

**Sumit Kumar Tiwari**
*Android Developer · Frontend Designer · Motion Graphics Editor*

[📧 Email](mailto:mr.sumitkumartiwari19@gmail.com) &nbsp;•&nbsp; [📷 Instagram](https://instagram.com/sumitkumartiwari19) &nbsp;•&nbsp; [🐙 GitHub](https://github.com/sumitkumartiwari19-sudo)

⭐ **If you like this app, don't forget to star the repo!** ⭐

</div>

<img src="assets/footer.svg" alt="footer" width="100%"/>
