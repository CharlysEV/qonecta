# Qonecta+ · User manual

**Languages:** [Español](MANUAL.md) · [Português](MANUAL.pt.md) · **English** · [Italiano](MANUAL.it.md) · [Deutsch](MANUAL.de.md)

Driver's manual for Qonecta+ version **0.3**, by **[CharlysEV](https://github.com/CharlysEV)**, from [HeadQLink](https://github.com/ryazrm/headqlink) by **ryazrm**
([CharlysEV/qonecta](https://github.com/CharlysEV/qonecta)).
Qonecta+ is the new name of HeadQLink since version 0.2.52 (the same app; it installs over the old one and keeps your settings).
Button and menu names are shown in "quotes", exactly as the app shows them in English.

> [!WARNING]
> Do all the setup **with the car parked**. Don't handle the phone while driving, and don't watch videos, TV, web pages
> or games on the car's screen unless the car is stopped.

**Quick summary**

1. Install the APK from [GitHub Releases](https://github.com/CharlysEV/qonecta/releases).
2. Open Qonecta+ and follow the 3-step wizard until the "Requirements check" says "All set".
3. In the car: turn on the phone's hotspot, open the mirroring app on the car's screen and tap "Connect".
4. When Android Auto appears, lock the phone and put it away.

## Contents

1. [What it is and what you need](#1-what-it-is-and-what-you-need)
2. [Installation](#2-installation)
3. [First start](#3-first-start)
4. [Using it in the car](#4-using-it-in-the-car)
5. [Useful settings](#5-useful-settings)
6. [Heat and battery](#6-heat-and-battery)
- [FAQ](#faq)
7. [Troubleshooting](#7-troubleshooting)
8. [Exporting the log to ask for help](#8-exporting-the-log-to-ask-for-help)
9. [Security, privacy and legal notice](#9-security-privacy-and-legal-notice)

---

## 1. What it is and what you need

Qonecta+ brings **Android Auto** to the **Leapmotor C10** screen through the mirroring connection the car already has
(the one used by its QDLink/SSPLink app). No dongle or cable is needed: the phone and the car talk over Wi-Fi, and the
phone can stay **locked with the screen off**. No root required.

There are two modes:

| Mode | What you see in the car |
|---|---|
| "Auto" (recommended) | Android Auto in full screen: maps, music and messages. It is the lightest on the phone and the link. |
| "Auto extended" | The same, plus its own panel on the left with more car and trip information (route, driving, trips, gauges, efficiency) and more features (photos, videos, web, TV, radio, games). |

**What you need**

| | |
|---|---|
| Car | Leapmotor C10 with its mirroring (phone projection) app on the screen. It also works on a **T03** with plain Android Auto (confirmed by a user). |
| Phone | Android with **Android Auto** installed. **Android 10 or later** is recommended; choosing the app language needs Android 13. |
| Tested on | Samsung Galaxy **S25 Ultra** with **Android 16** and Android Auto 17.7 and 17.9. Other phones may work but haven't been tested. |
| Android Auto 17.4 or later | You need to turn on Android Auto's **developer mode** once and Qonecta+'s **accessibility** service. The app guides you (section 3). Older versions don't need either. |
| Internet (optional) | Only for "Auto extended" features such as routes, weather or radio. |

> [!NOTE]
> **Testing status.** Qonecta+ is a personal, experimental project. On a real trip with a C10, an S25 Ultra and the
> "Phone hotspot" connection, Android Auto ran in two sessions of about 16 minutes each. The phone got too hot in that
> test, so this version adds the "Car" picture profile, turning the phone screen off and heat adaptation (section 6).
> The Wi-Fi Direct connection with the QDAuto engine hasn't been tested in the car yet.

---

## 2. Installation

Qonecta+ isn't on Google Play: you install it from an APK file.

### Install

1. On the phone, open [github.com/CharlysEV/qonecta/releases](https://github.com/CharlysEV/qonecta/releases).
2. In the latest release, expand **Assets** and tap the `.apk` file (something like `com.headqlink.app_0.2….apk`).
3. Open the downloaded file (from the notification, or from your file manager's Downloads folder).
4. Android will say it can't install unknown apps from that source. Tap **Settings**, turn on **Allow from this
   source** and go back.
5. Tap **Install**.

<!-- screenshot: Android "install unknown apps" prompt -->

> [!TIP]
> **Play Protect warning.** Because the app doesn't come from Google Play, Play Protect may warn that it's unknown or
> block it. If you trust this project, tap **More details › Install anyway**.
>
> **Samsung:** if **Auto Blocker** is on (Settings › Security and privacy), it won't let you install APKs. Turn it off
> to install and turn it back on afterwards if you like.

### Update

1. Download the new APK from the same Releases page.
2. Install it over the one you have: your settings are kept.
3. Open Qonecta+ and look at the "Requirements check": **Android often turns accessibility off when an app is
   updated**, and you'll need to turn it back on.

> [!IMPORTANT]
> You can only update with an APK **signed with the same key**, that is, from this fork's Releases. If Android says the
> app wasn't installed or conflicts with another one, you have a version with a different signature (for example the
> original HeadQLink by ryazrm, which uses the same app ID, or one you built yourself). Uninstall it first; you'll lose
> its settings.

### Uninstall

1. If you won't use it again: in Android Auto's settings you can leave developer mode (⋮ menu).
2. Android Settings › Apps › Qonecta+ › **Uninstall**.
3. Exported logs stay in Downloads/Qonecta+: delete them by hand if you don't want them.

---

## 3. First start

The first time you open Qonecta+, a 3-step wizard appears. Do it with the car parked; ideally inside the car with the
mirroring app open on its screen.

### Step 1 of 3: welcome

The "Your phone, on the C10's screen" screen, with what you need "Before you start". Tap "Start".

### Step 2 of 3: mode and connection

<!-- screenshot: wizard step 2, mode and connection -->

**"What do you want to see in the car?"** Choose "Auto extended" or "Auto" (table in section 1).

> [!NOTE]
> **Privacy in "Auto extended".** Its panels use the phone's location, if you allow it, and open internet services:
> OpenStreetMap and OSRM for routes and chargers, Open-Meteo for weather and wind, and radio-browser.info for radio. To
> work these out, those services receive your position or your destination. If you don't want that, choose "Auto" or
> don't grant the "Photos, videos, music and location" permission.

**"Connection to the car"**

| Option | How it works | Recommendation |
|---|---|---|
| "Phone hotspot" | The car joins your phone's hotspot. | **Recommended with "Auto"**: it's the one tested on the C10, also with the screen off. |
| "Wi-Fi Direct" | The car creates the network and the phone joins it. The phone's hotspot must be off. | The original HeadQLink's connection. Not yet tested in the car with the QDAuto engine. |
| "USB cable" | The phone connects with a cable to the car's USB data port, without Wi-Fi. | **Recommended with "Auto extended"**: picture at 60 fps without radio dropouts, and the phone charges. It only works if the car switches the phone to accessory mode, as the C10 does. See [USB cable connection](#usb-cable-connection). |

> [!TIP]
> The "Recommended" tag follows the mode: "Phone hotspot" with "Auto" and "USB cable" with "Auto extended". Pick the
> one you want before tapping "Continue".

Tap "Continue". You can change the mode and the connection at any time with the "Change" button on the main screen.

### Step 3 of 3: "Set up Auto extended" (or "Set up Auto")

This is the **requirements check**: a list of everything your setup needs. It's the same list you'll find later in the
⚙ menu › "Requirements check".

<!-- screenshot: Requirements check screen -->

**How to read it**

- At the top it says "All set" (green) or "N things missing": red if something required is missing, amber if only
  something recommended is.
- Each row has an icon (✓ done, ! missing, ✕ error, ? unknown, … checking, i tip), its importance ("Required",
  "Recommended", "Optional" or "Tip") and a **button that takes you to the exact setting**.
- It refreshes by itself when you come back to Qonecta+.

**Row by row.** Only the rows that matter for your mode and connection are shown.

| Row | What it means | What to tap |
|---|---|---|
| "Android Auto" | Must be installed and enabled. Shows its version. | "Install" (Play Store), or "App info" if it's disabled. |
| "Qonecta+ accessibility" (Required with Android Auto 17.4 or later; Optional with the manual start) | Qonecta+ uses it to start Android Auto without you seeing it and to receive the car's touches. In Android Settings it's called **"Qonecta+ touch"**. | "Turn on" and switch on "Qonecta+ touch". See the note below. |
| "No accessibility?" (Tip, only when accessibility is missing) | You can start the Android Auto server yourself and leave it off. | "Manual start" (see [Without accessibility](#without-accessibility-manual-start-of-the-android-auto-server)). |
| "Android Auto developer mode" (Required with 17.4 or later) | Android Auto only accepts a "car screen" inside the phone through its developer mode. You turn it on once. | "Open AA" and follow the guide below. "Check" verifies it (accessibility must be on). |
| "Android Auto server" (Info, only with the manual start) | What is known **without connecting to it** (a test connection would block it): "In use by Qonecta+", "Not answering" (the attempts with the car fail) or, if unknown, how to start it. It never stops you connecting: if it doesn't answer, Qonecta+ tells you and retries. | "Open AA" (⋮ › "Stop head unit server" if shown and ⋮ › "Start head unit server") or "Automatic mode". |
| "Notifications" (Recommended) | To see the connection status and warnings. | "Allow" (or "Open" if you blocked them). |
| "No battery restrictions" (Recommended) | So that Android doesn't close Qonecta+ with the screen off or block the automatic connection. | "Allow" and accept Android's prompt. |
| "Samsung: never sleeping apps" (Tip, Samsung only) | Samsung closes background apps on its own. The app can't check this. | "Open" and choose "Unrestricted". Also: Settings › Battery › Background usage limits › Never sleeping apps › add Qonecta+. |
| "… power manager" (Tip, other brands) | Xiaomi, Honor, Oppo and others have their own battery saver. | "Open" and allow auto-start or background activity. |
| "Phone hotspot" (Required with "Phone hotspot") | The hotspot must be on. When it's fine it says "Hotspot on (…)". | "Open" and turn it on. |
| "5 GHz band" (Tip) | The app can't read this. 5 GHz works better, because on 2.4 GHz the radio is shared with the car's Bluetooth. | "Open": pick 5 GHz and turn off the hotspot's auto-off. |
| "Nearby Wi-Fi devices" or "Location" (Required with "Wi-Fi Direct") | Permission to join the car's Wi-Fi Direct network ("Location" on Android 12 or earlier). | "Allow" (or "Open" if you denied it). |
| "Wi-Fi on" (Required with "Wi-Fi Direct") | Wi-Fi Direct needs Wi-Fi on, even if you're not connected to any network. | "Open". |
| "Hotspot off" (Required with "Wi-Fi Direct") | Wi-Fi Direct doesn't work with the hotspot on. | "Open" and turn it off. |
| "QDLink" (Recommended) | The official QDLink app is installed on the phone. If it's open, it takes port 18463 and the car can't find Qonecta+. | "App info" › "Force stop" before connecting. |
| "QDLink" or "Port 18463" in red ("Busy") | QDLink (or another app) is open right now. | "Force stop". |
| "Bluetooth (nearby devices)" (Required if you turn on the automatic connection) | To recognise the car's Bluetooth and connect by itself. | "Allow". |
| "Display over other apps" (Optional) | To open Android Auto with the phone in the background. | "Allow". |
| "Photos, videos, music and location" (Optional, "Auto extended") | For the gallery, your music and the driving panels in the car. | "Allow". |
| "Location all the time" (Recommended, "Auto extended") | So the car data keeps going with the phone locked (see [What you see and how to use it](#what-you-see-and-how-to-use-it)). | "Open": explains why and opens Android's page; choose "Allow all the time". If it doesn't have the location yet, it asks for it first. |

> [!IMPORTANT]
> **"Restricted setting" when turning accessibility on.** On Android 13 or later, Android doesn't let apps installed
> from an APK turn on accessibility straight away. If "Restricted setting" appears when you switch on "Qonecta+ touch":
>
> 1. Tap the row's second button, "App info" (or go to Settings › Apps › Qonecta+).
> 2. Tap the ⋮ menu (top right) › **"Allow restricted settings"** and confirm. This option appears after you've tried
>    to turn the service on once.
> 3. Go back, tap "Turn on" and switch on "Qonecta+ touch".
>
> If the row says "On but not running (Android stopped it)", turn it off and on again.
>
> Rather skip all this? See [Without accessibility](#without-accessibility-manual-start-of-the-android-auto-server).

**How to turn on Android Auto developer mode** (the same guide the app shows):

1. Tap "Open AA". If it isn't shown, tap "Check" first.
2. Scroll to the bottom of the Android Auto settings.
3. Tap **"Version" 10 times** and accept the warning.
4. Come back to Qonecta+: it checks by itself.

<!-- screenshot: Android Auto settings with "Version" at the bottom -->

With the "Phone hotspot" connection, the list is followed by "How to connect the car to the hotspot" (section 4).

Tap **"Finish"**. If something required is missing, the "Still missing" prompt tells you what: you can go "Back" or
"Finish anyway" and complete it later.

> [!NOTE]
> When you finish the wizard, and every time you open Qonecta+ once it's set up, **the app starts connecting by
> itself** (just like tapping "Connect") and waits for the car for up to 5 minutes (or "Wait for the car", if longer).
> With Android Auto 17.4 or later you'll briefly see a "Starting Auto…" overlay: don't touch anything. If you're not in
> the car, tap "Disconnect".

### Without accessibility (manual start of the Android Auto server)

If you don't want to (or can't) turn accessibility on, choose **"Picture settings" › "Advanced ▾" › "Android Auto server
start" › "Manual (no accessibility)"**, or tap "Manual start" on the "No accessibility?" row of the "Requirements check".
With "Auto" and "Auto extended" Qonecta+ then doesn't use it at all: accessibility becomes "Optional" ("Only for the
automatic mode") and an "Android Auto server" row appears.

> [!IMPORTANT]
> **The Android Auto server keeps answering while it's on, as long as connections are closed in an orderly way.**
> Qonecta+ always closes its own that way (Disconnect, end of the trip, picture profile change), so **you don't need to
> restart it between trips**. What does block it is a connection **cut halfway** (something that connects and leaves
> without a word, or a session that drops abruptly): from then on it accepts connections but answers nobody until you
> stop it and start it again. That's why Qonecta+ **doesn't check it before connecting** (a check would be exactly
> that): the first real attempt with the car tells.

1. Start the server yourself: "Open AA" › ⋮ (top right) › **"Start head unit server"**. If that option isn't there,
   turn on developer mode first (10 taps on "Version"). If the menu says "Stop head unit server", it's already on:
   leave it. It may go off when the phone restarts (or Android Auto updates): then start it again.
2. Tap "Connect" (or let it start by itself over Bluetooth or the cable). When the car connects, Qonecta+ launches
   Android Auto and waits for it to **answer** (6 s at most). With the server on it also works **with the phone
   locked**: no unlocking and no automation needed.
3. If it doesn't answer (off, or blocked by a connection cut halfway), you'll see the **"Start (or restart) the Android
   Auto server"** notification and the "Auto" row (and the widget) says "Waiting for the Android Auto server". Tap it:
   Android Auto › ⋮ › "Stop head unit server" (if shown) and ⋮ › "Start head unit server", and come back. Qonecta+
   retries by itself every 5 s while the car is connected; as soon as Android Auto answers, the notification goes away
   by itself.
4. Everything else works as with the automatic mode: if the car leaves, 30 s of live video and then Android Auto paused;
   when "Wait for the car" runs out (or on "Disconnect") Qonecta+ closes Android Auto in an orderly way. The one thing
   it doesn't do is switch the server off (it can't without accessibility): **it stays on, and the next trip uses it
   again without a restart**, even with the phone locked, as long as it's still on.

What changes, and why automatic is still the **recommended** mode:

- You have to start it by hand whenever it's off (after a phone restart, for example) and, if it ever gets blocked,
  stop it and start it again.
- **It stays on** until you stop it, and it listens on the whole network: on a **public Wi-Fi**, any device on that
  network could try to connect to it (and, by connecting and leaving without a word, leave it blocked). Stop it when
  you're not going to use it.
- The "App" mode (a specific app in the car) still needs accessibility for the touches.

> [!TIP]
> **Installing with Obtainium usually avoids the "restricted settings" step.** Obtainium installs through Android's
> session installer and, on Android 13 and 14, accessibility can then usually be turned on straight away. On Android 15
> or later it isn't guaranteed.

### Android Auto versions

Since 17.4, Qonecta+ starts Android Auto through its developer "head unit server", and every new Android Auto version
can change it (the texts of its ⋮ menu or how it handles the connection). Versions it has been tested with:

| Android Auto | Status |
|---|---|
| 17.7.x | **Tested** with Qonecta+ (October 2026) |
| 17.9.x | **Tested** with Qonecta+ (October 2026): dozens of trips over Wi-Fi Direct and cable without problems |
| 18.0.x | **Tested** with Qonecta+ (November 2026): 20 sessions over Wi-Fi Direct without problems |
| 17.8, 18 and later | **Not tested yet.** Other projects (Open Headunit) report that with 17.8 the connection drops after 1-2 s |

The "Checklist" shows it in the "Android Auto 17.x" row (tested / not tested yet), and the log records it at start-up
(`androidAuto=…`) and for every session (`aa_version` column of `sessions.csv`).

**Recommended: turn off Android Auto auto-update.** Play Store › search "Android Auto" › ⋮ (top right) › untick "Enable
auto update". That way a new version won't leave the car without a picture overnight; update by hand once it has been
tested.

If a new version stops working:

1. **"Qonecta+ can't find the server button"**: Android Auto has changed its menu. Tap "Open AA" and start it by hand
   (⋮ › "Start head unit server", or whatever it is called now), or tap "Manual start" so you don't depend on
   accessibility (see [Without accessibility](#without-accessibility-manual-start-of-the-android-auto-server)).
2. **"Android Auto connects and drops after a few seconds"** (two drops in a row within 10 s): clear Android Auto's
   cache (Settings › Apps › Android Auto › Storage › **Clear cache**; no need to clear its data) and stop and start its
   server (⋮). Qonecta+ retries by itself, at most every 10 s.
3. If it persists, **export the log** (section 8) and send it: it contains the Android Auto version and, once, what
   Qonecta+ saw in its menu (the menu texts, no personal data), which is what's needed to adapt it.

> [!WARNING]
> **Going back to an older Android Auto is not "Uninstall updates".** On many phones the factory copy of Android Auto is
> just a stub (1.x) that's useless for Qonecta+: you have to install by hand the APK of the tested version (17.9.x or 17.7.x)
> that matches your phone (architecture and Android version) and then turn off auto-update, or the Play Store will
> upgrade it again.

---

## 4. Using it in the car

### The main screen

<!-- screenshot: Qonecta+ main screen -->

- At the top, the mode and connection (for example "Auto extended · Phone hotspot") with the "Change" button, and the ⚙
  menu.
- The "Connect when the car's Bluetooth is detected" switch.
- The "Status" card. At the top, the "Live" panel: two big numbers, the **fps** (frames per second) and the **Mbps**
  (Mbit/s) of the video reaching the car, each with a bar that fills up against what your picture profile delivers
  (30 fps with "Car"). The dot next to "Live" blinks while video is flowing; with no video, the numbers show "—".
  Below it, one row for each part of the connection:

| Row | What it tells you |
|---|---|
| "Car" | "Disconnected", "Searching…", "Found, connecting…", "Connected" (with the car screen size) or "Reconnecting… (Android Auto on hold)". |
| "Network" | "Hotspot on (…)", "Hotspot off: turn it on", "Wi-Fi Direct: looking for the car" or "Wi-Fi Direct: in the car's group (…)". If the hotspot is off, tapping the row opens its settings. |
| "Picture" | The video being sent to the car. |
| "Auto" | Android Auto's status and, if it doesn't start, why (for example "Doesn't start: unlock the phone"). |
| "Requirements" | "All set" or "N things missing". Tap it to open the "Requirements check". |

- A help text and the big "Connect" / "Disconnect" button.

### Step by step with "Phone hotspot" (recommended with "Auto")

1. **Turn on the phone's hotspot**, preferably on 5 GHz and with no auto-off.
2. **First time only:** in the car, go to Settings › Wi-Fi and pick your phone's hotspot. After that the car joins by
   itself.
3. **Open the mirroring app** on the car's screen.
4. **Open Qonecta+** with the phone unlocked. It starts connecting by itself; if it was already open and disconnected,
   tap "Connect". With Android Auto 17.4 or later you'll briefly see "Starting Auto…".
5. The "Car" row changes to "Found, connecting…" and then to "Connected". **Android Auto appears on the car's screen.**
6. **Lock the phone** and leave it somewhere cool. The picture keeps reaching the car with the screen off.

> [!CAUTION]
> While the hotspot is on, **the car may use your mobile data.**

**With "Wi-Fi Direct":** leave the hotspot off and Wi-Fi on, open the mirroring app in the car and then Qonecta+. The
"Network" row goes from "Wi-Fi Direct: looking for the car" to "Wi-Fi Direct: in the car's group (…)".

> [!IMPORTANT]
> If QDLink is installed on the phone, **force stop it before connecting**. If it's open, it takes the port Qonecta+
> needs and the car can't find Qonecta+.

### USB cable connection

> **Tested on the C10 (2026-10-06): 5 minutes at 40 fps with no drops**, and the phone charges. If the car doesn't answer within a few seconds, **unplug and plug the cable back in**: the car only talks during the first seconds after plugging in.

Like the car's original app, Qonecta+ can carry the picture **over a cable** instead of Wi-Fi: the car switches the
phone to "accessory mode" and the usual session goes over the cable. The C10 does it (the original app says only some
models do), and after many trips it's the recommended connection for "Auto extended".

1. Use a **data cable** (not a charge-only one) and plug it into the car's **USB data port** (the one for music or
   Android Auto/CarPlay, not a charge-only port).
2. Open the mirroring app on the car's screen.
3. If the car switches the phone to accessory mode, Android opens Qonecta+ by itself. If **QDLink** is also installed,
   Android may ask **which app opens "QDriveLink"**: choose **Qonecta+** and **"Always"** (or uninstall QDLink).
4. The "Network" row says "USB cable: Neusoft QDriveLink 1" and the car connects as usual.

- **No hotspot needed.** With the cable plugged in, **the cable takes priority**: even if another connection is chosen,
  Qonecta+ pauses Wi-Fi and goes back to it when you unplug the cable. To use only the cable, choose "USB cable" with
  "Change".
- Unplugging the cable is like the car going away (video kept alive for 30 s, then Android Auto paused); plugging it
  back in resumes instantly.
- **If the car's USB port hangs mid-trip** (it stops reading and doesn't recover), Qonecta+ carries on by itself over
  **Wi-Fi Direct** until the end of the trip, with the notice "The cable dropped: carrying on over Wi-Fi Direct" on the
  phone and in the car (on its screen with "Auto extended", spoken with "Auto"); the next trip uses the cable again, and
  to go back sooner choose "USB cable" in the widget or with "Change". Only with the car's Bluetooth connected; turn it
  off in ⚙ › Settings › "Connection" › "Switch to Wi-Fi Direct if the cable drops".
- **If the cable doesn't work with your car** (two trips in a row end on Wi-Fi Direct without a single session of more than a minute), the following trips start straight on **Wi-Fi Direct**, with the notice "The cable doesn't work with this car: Qonecta+ uses Wi-Fi Direct" shown once; your chosen connection doesn't change, and the cable is tried again if you choose it under "Change" or in the widget, after 7 days or after updating the app.

**If it doesn't work**, export the log ([section 8](#8-exporting-the-log-to-ask-for-help)) right after plugging in the
cable and send it to us, with the time. We're looking for the **`HQL/USB`** lines: what Android says about the cable
(`USB_STATE`), whether the car switched the phone to accessory mode and under what name (manufacturer, model and
version). That tells us whether the C10 supports it.

### What you see and how to use it

- **"Auto":** Android Auto in full screen.
- **"Auto extended":** a panel on the left, on the driver's side, with "Auto", "Car" (Route, Driving, Trips, Gauges,
  Efficiency and Status tabs), "Photos", "Videos", "Web", "TV", "Radio", "Games" and "Settings". With Android Auto on screen, the
  panel shrinks by itself after a few seconds (also in Photos, TV, Games…); tap the edge on the panel's side to bring it back. Photos, videos, web, TV and games are
  **only for when the car is stopped**.
- **Split screen ("Auto extended"):** in "Car", "Guide", "Web", "Videos" and "TV", the panel's "Split screen" button puts
  Android Auto on the left, next to the panel, and that screen on the right. The ⇄ button below it swaps the sides
  (that screen next to the panel and Android Auto on the right) without interrupting Android Auto, and it is remembered. With "Car" you get the gauges (consumption,
  battery, range, next stop) next to Android Auto, and it is fine while driving, with no notice. Android Auto keeps a bit more than half, just enough for
  Google Maps to pan and search. Each side takes its own touches. "Full screen" shows it alone again. It lasts while you
  stay connected to the car. The first time in each connection, a notice must be accepted: we recommend using it with
  the car stopped, and you use it at your own risk. Not on the T03: its screen is too narrow to split.
- **Car keyboard** (Web, destination search, names): numbers on top and, at the bottom, "#+=" with every symbol (any
  password can be typed) and "äé" with accents and umlauts (ä ö ü ß, á é í ó ú, ç, ã…; after one it goes back to the
  letters by itself). ⇧ capitalises the next letter; tap it twice in a row for caps lock (⇪). Hold ⌫ to keep deleting.
  Above the keys you see what you type, also in web page fields; in a password, dots and the last letter for a moment.
- **"Car" section** (estimated from the phone's sensors and open services; with the Leapmotor account, also with real
  car data: see [Real car data](#real-car-data-leapmotor-account)):
  - "Route": destination, arrival, expected energy and consumption; the elevation profile coloured by slope (descents
    in green, where energy is recovered), the wind along the way, the chargers and the expected battery; the battery on
    arrival in a ring (set your % with "−5"/"+5"), the weather at the destination and the chargers along the route ("Go"
    opens Google Maps navigation).
    - **Search destination:** it searches while you type (when you pause, from 3 letters), with Android's address search
      (Google's) and Photon (OpenStreetMap) at once: addresses with a number and places ("petrol station",
      "supermarket"), each with how many km away it is. Every key lights up when pressed and what you type is also shown
      above the keyboard. With the box empty you get your **recent destinations**. "Speak" searches what you say (the
      phone's speech recognition; it needs the microphone permission).
    - **Where the forecast comes from:** under the chips, how much the remaining km climb and descend and what those
      hills cost ("Ahead: up 90 m, down 20 m: +0.5 kWh"). With the Leapmotor account, the dashed line over the bars is
      **your car's average** (from its history: see [Real car data](#real-car-data-leapmotor-account)) and the forecast
      is fitted to your real consumption; on arrival it shows "expected … · real …".
    - **Filter chargers:** "Filter" has three tabs. In **"Chargers"**, the minimum power (any, 22, 50, 100, 150, 200 or
      300 kW), the voltage and the **networks**: at the top the ones on your route, with how many chargers each has, and
      below those of your country from A to Z (plus the ones found almost everywhere in Europe: Tesla, Ionity, Shell,
      Lidl); "Show networks from other countries" shows the rest. With none ticked, all count. **"Charging plan"** has
      what to arrive with, how far to charge, charging at the destination, food, voice and the navigation app, and
      **"Favourites and banned"**, the chargers you have marked. It is saved, and the bolts on the profile follow it
      too.
    - **Where the chargers come from:** in Spain, from the **official registry** of charging points (Ministry for the
      Ecological Transition, published by the DGT at nap.dgt.es): the power and **voltage** of each one. It is
      downloaded on the phone once a week (about 3 MB). What the registry lacks (some operators have not registered
      all their points) is filled in from OpenStreetMap, without repeating the ones already there; outside Spain,
      everything comes from OpenStreetMap, where power or network may be missing. **In Germany**, fast chargers come from the Bundesnetzagentur's official register (Ladesäulenregister), with their power and sockets (no voltage: each network's typical one is used). It weighs about 55 MB, so it is only downloaded on Wi-Fi, once a month and only on phones that have planned a route through Germany; meanwhile, OpenStreetMap. **In Switzerland**, they come from the Swiss Federal Office of Energy (ich-tanke-strom.ch), with their power and **how many points are free right now**: "Free now: 3 of 4" in green, "all occupied" in amber or "out of service" in red, in the list, in "Near me" and on the plan's stops; the plan skips a site whose points are all out of service. It is small (~1 MB): it is downloaded once a week when a route goes through Switzerland or you search for chargers there, and the status is checked every 3 minutes meanwhile. The app picks the register by where the route goes, not by the phone's language. **"Chargers along the route"** opens
      the list with each network's badge, the km, the power, the voltage ("350 kW · 920 V") and the sockets.
    - **Chargers near you:** "Near me" (next to "Filter") finds the chargers 5, 10, 25 or 50 km from where you are,
      without a route, nearest first: pick the network ("the Wenea ones near me") and the minimum power, and see how far
      they are, their power, voltage, sockets and points, with "Go".
    - **Navigate with Google Maps or Waze:** in "Filter" › "Charging plan" › "Navigate with" (if Waze is installed). The
      guide button and the "Go" buttons open the chosen one. Waze has no intermediate stops: "Go with the stops" takes
      you to the next one.
    - **Charging plan (free, like ABRP):** if you won't arrive with the margin, Route says **where to stop and how far
      to charge** among the filtered chargers: the best fast charger in the last stretch you can reach and only what is
      needed (the C10 charges more slowly above 50 %: two short stops beat one long one to 100 %). Each stop shows the
      km, what you arrive with, how far to charge and the minutes; the battery line jumps up at each stop. "Go with the
      stops" opens Google Maps with them (up to 3). In "Filter" › "Charging plan" you choose what to arrive with (10-30
      %) and the most to charge to (70-100 %); if a little more than the maximum gets you to the destination, it charges
      that instead of adding a stop a few km from the end. There is no plan on a REEV: the generator covers the rest.
    - **Change a stop:** each stop of the plan has "Change": you see the other chargers on that stretch you can reach,
      what you arrive with and how the stopped time changes ("+5 min stopped", "stops: 1 → 2"). "Use this" fixes it
      **for this trip** (📌) and the plan is redone from it; if consumption changes and you can no longer reach it, it
      picks another and tells you. "Remove my choice" goes back to the plan's one. It is forgotten when you change
      destination; to always prefer a charger, mark it with ★.
    - **Add a charging stop:** below the stops, **"Add charging stop"**: you pick a charger you know (for example, to eat
      while you charge) even if the plan does not need it. Search it by name, network or place ("Search the place near
      the route" lists what is within 8 km of the route) or pick it from the list of all chargers along the route, with
      its km, power, distance from the route and what you arrive with. The plan charges there (📌 "Added by you", with
      what you arrive with and how far you charge) and redoes the stops before and after it. If you cannot reach it even
      with a stop before, the plan says so ("... is out of reach") and leaves it out. "Remove" undoes it. It travels to
      the car with **"Use on the next trip"** and is forgotten when you change destination.
    - **800 V (81.9 kWh C10):** the big battery is 800 V and charges on 400–500 V chargers, but at half power. The plan
      stops at 800 V ones (or 150 kW and up, which almost always are, even if the registry does not say so) and keeps
      the 400–500 V ones in reserve: the list marks them in amber ("470 V: your 800 V car charges here at half power")
      and the plan says how many there are along the way. Tesla Superchargers in Spain are 400–500 V.
    - **Ad hoc price (Germany):** there, each charger shows what paying on the spot without a contract costs ("€0.59/kWh
      ad hoc", with any extra charges: "+€0.24/min from minute 30", "+€0.50 per session"), and each stop of the plan
      shows what it would cost ("≈ €24 for this stop"). It is the price each operator must publish by law (AFIR data
      from the Mobilithek, gathered by Ladekönig), updated once a day and with its time windows. In "Filter" ›
      "Chargers" › "Maximum ad hoc price" you set a cap (0.50, 0.60 or 0.70 €/kWh): the plan does not stop at more
      expensive ones; those that do not publish their price follow the option to include or not those without data.
      Only the areas of the route or the search in Germany are fetched (a few KB each).
    - **Live charging:** with the Leapmotor account, when you plug in a block over the route shows the kW, the % and the
      target ("54 % → 64 %"), the time it will be ready and what you reach the next stop or the destination with; if
      charging a little more saves you the next stop, it says so ("Up to 85 % saves you the stop at Lleida: +7 min here,
      −23 min there"). The curve compares what the charger is giving (solid line) with what your car should take there
      (dashed), and it warns if charging is much slower than expected. At the target: **"You can go on"** with a sound
      on the phone and, if you are in the car, voice and a green card. The phone keeps watching **even if the car's
      screen turns off** (you go for a coffee), slow charging at home too (one reading every 5 min): an ongoing
      notification with the %, the time and a bar up to the target (without a plan, 80 % on a fast charger and 100 % on
      a slow one), gone by itself when you unplug. On Android 16 it is a **Live Update**: at the very top, and,
      depending on the phone, with the % in the status bar or in Samsung's Now Bar. On the phone, **Trips** shows
      "Charging now" at the top: the %, the kW, when it reaches the target and 100 %, what was added, what it costs and
      the curve. Each charge is saved on the phone (real kW, % and minutes) to learn the car's real curve.
    - **The plan redoes itself during the trip:** with the Leapmotor account it compares how much your battery really
      drops with what was expected for those km and adjusts the rest ("Adjusted to this trip's consumption: +12 %").
      Chosen stops are kept while you reach them with margin; if you are running short (or have extra), the plan changes
      and **tells you**: an amber card on the car panel (also over Android Auto) with "Go" (Google Maps with the new
      stops) and "Route", the "Car" button in amber and **a voice alert** ("Charging plan changed. You're using 12 %
      more than expected. New stop: …"). Turn the voice off in "Filter" › "Charging plan" › "Voice alert if the plan
      changes". It does not alert while you are charging (that was your call).
  - "Driving": the next manoeuvre in large, with a bar that empties until the turn, the lanes and the manoeuvre after;
    the speed with the speed-limit sign, heading, altitude, slope and the sun until sunset.
  - "Trips": the current trip and the saved ones, with their route, consumption, climbing and cost; the km of the last
    14 days and the records. **Tap a trip** to open it in large: the route on a map (OpenStreetMap), the start, the end
    and **the stops** (2 minutes or more in the same place, with how long, the time and the km), and its figures. Stops
    are known for trips from 0.2.7 on. **The ghost:** if you repeat a road (same start, same way), "Current trip" tells
    you live how far ahead of or behind your best time to this point you are ("Ghost: 1:20 behind your best time"), and
    the fastest trip of each repeated road gets "Route record".
  - "Gauges": speedometer with **the speed limit sign in large** under the figure (with an amber ring if you are above it
    and red beyond 10 %) and the maximum, G forces with the trail of the last seconds and the peaks, inclination and a
    smoothness score (0-100) from the jerks when accelerating, braking and turning. Under the km/h, the **0-50 and 0-100 km/h timer**: it starts by itself when you pull away from a stop and, with the phone's GPS, is accurate to one or two tenths of a second.
  - **The speed limit** (Driving and Gauges) comes from OpenStreetMap: the one of the road in your direction or that of
    its zone ("DE:urban", "AT:rural"…). Where it is missing, the country's general limit for the road type is assumed
    (Spain, Portugal, Germany, Austria, Switzerland, Italy, France, the Netherlands, Belgium and Luxembourg) and marked
    "estimated". On an Autobahn without a limit you see the end-of-restrictions sign, with no colours; with variable
    signs, none. The roads of your trips are kept on the phone (60 days): on your usual ones, the limit shows even when
    the OpenStreetMap servers are overloaded. When it is not known, no sign is shown (better than a wrong one).
  - "Efficiency": the power of the last 2 minutes (what is recovered in green), consumption now, for the trip and on
    average, where the energy goes, the trip cost, the CO₂ that did not come out of a tailpipe and a tip.
  - "Status" (with the Leapmotor account): the car's real battery, range, charging, tyre pressures, doors and odometer,
    with the age of the data; the pressures sit on **a 3D C10 you rotate with your finger** (open doors and boot show
    open, in amber). Without an account, it explains how to set one up.
  - **With the phone locked: "Location all the time".** Route, Driving, Trips, Gauges and Efficiency use the phone's
    GPS. If Qonecta+'s location is only "Allow only while using the app", Android only gives it the GPS while
    Qonecta+ is on screen or if the link went to the foreground with Qonecta+ in front. When it starts without it
    (the Bluetooth automatic connection, the widget, the Android Auto start…), locking the phone keeps the car screen and
    the motion sensors going, but speed, route, trip and consumption stop until you unlock. Qonecta+ gets it back by
    itself as soon as you see it with the phone unlocked, but so as not to depend on that the "Requirements check"
    recommends **"Location all the time"** in "Auto extended": "Open" › "Allow all the time" (or Settings › Apps ›
    Qonecta+ › Permissions › Location). Not needed in "Auto". Qonecta+ only uses the GPS with the link running or
    the "Car" screens open.
  - **No GPS, no frozen numbers.** With more than 5 s without positions, the speed shows "—" and the panels say "GPS
    paused · phone locked (allow location “all the time”)" (or "no GPS", for example in a tunnel). When it comes back,
    the stretch without positions is added to the trip in a straight line, at its average speed, instead of counting
    as if the car had been stopped.
- **Touchscreen:** works as in Android Auto, with **multi-touch** up to 3 fingers (for example, pinch to zoom the map).
- **Steering wheel buttons:** play/pause, next and previous work through the **car's Bluetooth**, with no extra pairing.
- **Sound:** music and directions come out of the phone over the **car's Bluetooth**, so the phone must be connected to
  it as usual. Calls go through the car's hands-free.

### Dropouts and automatic reconnection

- If the link to the car drops for a moment, the "Car" row says "Reconnecting… (Android Auto on hold)" and the picture
  comes back by itself, usually in under a second, **without restarting Android Auto** (with the QDAuto engine, the
  default).
- If the car is **gone for longer** (for example because you switch it off for a short stop), after 30 seconds
  Qonecta+ stops sending the picture and **pauses Android Auto**, but **keeps listening for the car** for "Wait for the
  car" (**5 minutes** by default; change it in "Picture settings" › "Advanced"). The notification says "Waiting for the
  car · Android Auto paused". If the car comes back within that time, the picture returns **instantly**, without
  unlocking the phone or tapping anything.
- Once "Wait for the car" runs out, Qonecta+ closes Android Auto and the connection. **The Android Auto server stays on
  for the next trip**: that way Android Auto starts even with the phone locked. It turns off by itself if the phone
  joins a Wi-Fi without a password (cafés, service areas…), or on closing if you are already on one; change it in
  Settings › "Connection" › "Android Auto server on between trips". With the manual server start it always stays on
  ([Without accessibility](#without-accessibility-manual-start-of-the-android-auto-server)). To use Qonecta+ again, tap
  "Connect", or let the Bluetooth automatic connection handle it.
- If you tap "Connect" and no car shows up within **5 minutes** (or "Wait for the car", if longer), Qonecta+ stops by
  itself. As long as the car keeps announcing itself, even if it doesn't connect, the wait starts over.

### The video adapts to the link

The radio between the phone and the car doesn't always carry the 5 Mbit/s the C10 asks for: with the car far from the
phone, on 2.4 GHz or with interference, the picture stuttered and lagged. Now, with the "Car", "Automatic", "Medium"
and "Very low" profiles (the ones that re-encode on the phone):

- Qonecta+ measures the link ten times a second (data waiting to be sent and round-trip time) and, if it really
  clogs (half a second in a row with data piling up or a soaring round-trip time), **lowers the bitrate** (×0.75 each
  step, never below half of what the car asks for: 2.5 Mbit/s on the C10); if it's still clogged, it drops to
  **24 fps**. Once the link has been clean for 3 seconds it comes back quickly (fps first, then +25 % bitrate every
  3 s): from the minimum to what the car asks for in about 12 s. Occasional Wi-Fi retransmissions don't count (they're
  normal).
- Whatever doesn't fit in the link is dropped on the phone before lag builds up (at most ~150 ms queued).
- If the car stops reading for a moment but keeps talking (heartbeats, touches), the session holds on for up to **20 s**
  before giving it up (it used to be 10 s), discarding the old video and sending a fresh picture as soon as it can.

In the log (section 8) it shows as `enlace: congestión (outq 96 KB 300 ms, retrans +21) → bitrate 3.6 Mbit/s`,
`enlace: enlace limpio 5 s → bitrate 4.1 Mbit/s`, and in each session summary `enlace: bitrate mín. 2.5 Mbit/s ·
congestiones 4`.

### At the end of the trip

- Switch the car off (Qonecta+ closes by itself when "Wait for the car" runs out, 5 minutes by default) or tap
  "Disconnect" to close it now. Without touching the phone: in the car, Settings › Connection › "Disconnect" (it asks
  for a second tap), or the quick settings tile, which works with the phone locked. If you just unplug the cable, the
  trip is saved anyway; the app closes when "Wait for the car" runs out.
- If the phone was locked when it closed, you'll see the "Auto on hold until you unlock the phone (then it closes by
  itself)" notification. **Unlock the phone once** so it closes completely: you'll see "Closing Auto…" for a few
  seconds (section 9). If you get back in the car before unlocking it and use the Bluetooth automatic connection,
  Android Auto comes back instantly, without going through "Closing Auto…". With the manual start you don't need to:
  Android Auto closes right away and its server stays on.
- "Closing Auto…" and "Starting Auto…" last a few seconds. If something gets them stuck, they go away by themselves
  after 15 s; if the Android Auto server may have been left on, you'll see "The Android Auto server is still on · Tap to
  turn it off": tap it with the phone unlocked.
- Turn the hotspot off if you don't need it.

### Trip diary

In the phone's "Trips" tab › "Drives", open a trip and tap **"Trip postcard"**: an image with the date, the km and
the time, the route with its stops, consumption, cost, climb, up to three photos you took with the phone during the
trip and the places the Road guide told you about. You see it first; "Without photos" removes them and "Share"
sends it wherever you like. It does not leave the phone unless you share it. After a trip of 50 km or more, a
discreet notification offers it.

### Monthly report

Your month in figures, in the phone's "Trips" tab › "See the report". Use ‹ and › to move between months.

- **At the top:** "Your October with the C10" with the km, average consumption (kWh/100 km), energy and money spent.
  Each figure shows its change from the month before: green if it improves, amber if it gets worse.
- **What you save** compared with a petrol car, using the petrol consumption and price from the trip settings.
- **Charging:** how many charges, kWh at home and fast, the fastest one and what they cost (saved by live charging).
- **With the car parked:** what the battery lost during the month.
- **Highlights:** the most efficient trip, the longest one and the day with the most km.
- **"Share":** an image with only the figures, no places or routes.
- **On the 1st** (until the 7th) a notice arrives with the month that has just ended.

Trips come from the car (Leapmotor account) if its history covers the whole month; otherwise, from the ones the app
recorded. The cloud only keeps 35 days, so each month is saved as a summary on the phone. The first month has no
comparison.

### Planning the route on the phone ("Route" tab)

The fifth tab of the phone app, **"Route"**, does at home what the car's Route tab does: you plan the trip and the
charging before getting in the car.

- **Where to:** type the address with the phone keyboard and tap Search (or tap Home, Work, a saved place or a recent
  one). You can add up to 3 **stops on the way** and tick **round trip**.
- **Departure:** from where the phone is or from Home; the **battery when leaving** is the one in the Leapmotor cloud
  with its age ("Leapmotor cloud, 2 h ago: 74 %"), and with one tap you choose 80, 90 or 100 % or another value
  (without an account, the one you set in the car). The **time**: "Now", "Today at…" or "Tomorrow at…": the weather
  and the wind of each stretch are those of that time.
- **"Calculate route":** the km, the hours driving and charging, what you arrive with, the speed advice, each charging
  stop (km, what you arrive with, how far to charge, minutes and the cost when it is known) with **"Change"**, as in
  the car, and the map. Without the car there is no traffic: times are adjusted with Google Maps when you leave.
- **"Go with the stops"** opens Google Maps now. **"Use on the next trip"** saves it (only one, 48 h): when you connect
  in "Auto extended", the car asks **"Use the route you planned?"**; with "Yes" it recalculates it with the real battery
  and the Google times, opens Maps with the stops and tells you if the plan has changed ("Yesterday: 1 charging stop;
  today: 2"); with "No" it is discarded. In "Auto", nothing opens by itself when you connect: a notification appears on
  the phone (Android Auto shows it too) with **"Use the route you planned?"**, the destination and the charging stops;
  **"Go with the stops"** opens Google Maps with the stops as they came out on the phone and **"No"** discards it. If
  you don't answer, it goes away by itself when you disconnect from the car or when the route expires.

### Road guide ("Auto extended")

It tells you what is worth seeing near the road: castles, cathedrals, historic towns, reservoirs, mountain ranges… It
comes from Wikipedia, in the app's language.

- **How to turn it on:** it is off by default. In the car, "Settings" › "Side panel buttons" › "Guide" (Yes). From then
  on, "Guide" is in the panel.
- **What you see:** a card with the photo, the name, how far and on which side it is ("2.8 km · on the right") and a
  summary; below, what comes further ahead. "Tell me" reads it aloud and "Take me there" starts navigation to it.
  Tapping a place in the list moves it to the card.
- **Voice:** with "Voice" on (top right), it only tells you about the most notable places less than 5 km ahead, each
  one once and at most one every 4 minutes. It never talks over a call, the navigator's directions or another alert,
  and the music is lowered for a moment while it speaks. While it speaks, "Stop" cuts it off at once. "No
  voice": cards only (and it cuts off what it is saying).
- **Trivia:** "? Trivia" (top) asks three-answer questions about the places around, for those in the car: which
  century it is from, what it is (a town, a monument, a reservoir…), which one is closest and which one gets the
  most Wikipedia visits. The right one turns green and, with "Voice", it is said aloud; it keeps the score. "Back to
  the guide" closes it.
- **Stopped:** after a minute stopped (for example, charging), it shows what is nearby on foot, with the walking time.
- **Split screen:** with "Split screen", the guide sits next to Android Auto, in one column, and can be used while
  driving, with no warning.
- It works while the guide is open, alone or next to Android Auto. It needs the GPS position and very little mobile
  data. Text and photos: Wikipedia and Wikimedia Commons (CC BY-SA).

### Karaoke ("Auto extended")

The lyrics of what is playing in Android Auto (Spotify, YouTube Music…), synced with the song. They come from LRCLIB
(lrclib.net).

- **How to turn it on:** it is off by default. In the car, "Settings" › "Side panel buttons" › "Karaoke" (Yes).
- **Stopped:** the whole lyrics, with the current line highlighted and scrolling by itself.
- **While driving:** only the current line and the next one, large and still, so they don't distract.
- At the top, the cover, the title and previous / pause / next.
- It needs "Notification access" (the same as "Read the Google Maps route", in the phone's ⚙ menu). If a song has no
  synced lyrics, the plain text is shown; if there are none, it says so.
- With "Split screen" it sits next to Android Auto; like the rest of the entertainment, better with the car stopped.

### Voice companion (AI) ("Auto extended")

Talk to Claude (by Anthropic) in the car: conversation, curiosities, quizzes or stories for the kids on long trips.
Tap the microphone, speak, and the short answer is read aloud and shown on the screen.

- **Setup:** on the phone, ⚙ menu › "Voice companion (AI)": paste your Anthropic API key (console.anthropic.com › API
  Keys; it is stored encrypted on the phone) and, if you like, "Faster and cheaper" (Claude Haiku 5.5 instead of
  Claude Opus 5.5). In the car, "Settings" › "Side panel buttons" › "Companion" (Yes).
- **Cost:** each question is charged to your Anthropic account, about 1–2 cents with Opus and much less in fast mode.
- **What is sent:** what you say, with the time, the battery and the car's range; never your location. The app's log
  does not keep what you say or the answer.
- Tapping while it speaks stops it; "New conversation" starts afresh (a new one starts by itself every 12 questions).
  It needs Android 8 or later and mobile data.

### Automatic connection: "Connect when the car's Bluetooth is detected"

With this switch, Qonecta+ starts waiting for the car as soon as the phone connects to the car's Bluetooth, without
you opening the app.

1. Turn it on on the main screen.
2. In the "Automatic connection" prompt, type text contained in the **car's Bluetooth name** (the default is
   `Leapmotor_BT`; not case-sensitive) and tap "Save". If your car's Bluetooth has another name, you don't need to
   change it: after the first session with the car, Qonecta+ recognises it by its address.
3. Grant the Bluetooth permission and remove the battery restrictions when asked. Otherwise Android won't let it start
   in the background.

After that:

- If Bluetooth goes away before it manages to connect to the car, Qonecta+ stops. If it goes away after a session
  (you switch the car off), it keeps waiting for the car until "Wait for the car" runs out.
- If Android Auto was still paused (you're back before "Wait for the car" runs out, or it was left on hold with the
  phone locked), the picture comes back instantly, **without unlocking the phone**.
- If Android won't let it start in the background, you'll see the "Car detected · Tap to connect Qonecta+"
  notification. Tap it.
- If Android Auto has to start and the phone is locked, you'll see the **"Unlock the phone to start Android Auto"**
  notification. Unlock it (with the car stopped): Qonecta+ starts it by itself, without opening the app (you'll briefly
  see "Starting Auto…").

### Widget and Quick Settings button

To connect without opening the app:

- **"Qonecta+" widget** (home screen): ⚙ menu › "Add widget to the home screen", or touch and hold an empty spot on the
  home screen › Widgets › Qonecta+. It takes 4x2 and can be shrunk down to 2x2.
  - The **big button** does the same as "Connect" / "Disconnect" in the app: if something required is missing, it opens
    the "Requirements check". Its colour shows the state: grey off, amber looking for or waiting for the car, green with
    the picture in the car (with the fps and Mbit/s, refreshed every 5 s) and red if there's a problem (for example,
    QDLink open).
  - At the bottom, the **connection**: "Hotspot", "Wi-Fi Direct" or "USB cable". Tap another one to change it; with
    Qonecta+ running it switches straight away, without restarting Android Auto. If the car's cable is plugged in and
    in use, it keeps priority: the chosen connection is the one it goes back to when you unplug it.
  - At the top, the **mode** ("Auto" / "Extended"). With Qonecta+ running, changing it reconnects the video and Android
    Auto, like saving another picture profile.
  - At 2x2 you get the button, the state and the connection icon: tap the icon to move to the next connection.
  - "HEADQLINK" opens the app without connecting. The widget only updates when something changes: no battery use in the
    background.
- **"Qonecta+" Quick Settings button** (Android 8+): on Android 13+, ⚙ menu › "Add button to Quick Settings"; otherwise
  open Quick Settings, tap the pencil (edit) and drag it in. Tap it to connect or disconnect (to connect with the phone
  locked, it asks you to unlock first); touch and hold it to open the app. Underneath it shows the state ("Looking for
  the car…", "30 fps · 4.8 Mbit/s"…).

---

## 5. Useful settings

Everything is in the ⚙ menu on the main screen, a panel that slides up from the bottom. "Virtual car" is at the top and
"Diagnostics" at the bottom. In between, groups that open when tapped (each one says how many options it has):

- **Car:** "Requirements check", "Picture settings" and "Car data".
- **Extended mode content** (only in "Auto extended"): "TV list", "Radio list", "Web bookmarks" and "Home Assistant".
- **Games** (only in "Auto extended"): "Games folder".
- **App:** "Check for new version", "Language", "Add widget to the home screen" and "Add button to Quick Settings"
  (Android 13+).

### "Picture settings"

<!-- screenshot: Picture settings -->

**"Picture profile".** The app labels the best fit for your phone as "Recommended". On powerful phones it's "Car".

| Profile | What it does |
|---|---|
| "Automatic (…)" | Follows the recommended one for this phone. **The best choice if you're not sure.** |
| "Car" (recommended) | What the car asks for: 30 fps (60 with "Smoothness") and about 5 Mbit/s. Full resolution if the phone stayed cool on previous trips and 720p if it got hot; while driving it only drops to 720p if it heats up (reconnects: 2-4 s of black). The panel shows a label with the resolution, the fps and the phone's temperature. The coolest at full resolution. |
| "Maximum (cable)" | For the cable: 60 fps at full resolution and the sharpest picture (H.264 High, encoder at full power). On Wi-Fi, 30 fps. Heats the phone the most. If the car's screen stays black, go back to "Car". |
| "Very high" | On the cable, 60 fps at full resolution with the lowest delay (encoder at full power). On Wi-Fi, 30 fps. Heats the phone quite a bit. |
| "High" | On the cable, 60 fps at full resolution without pushing the phone (a little more delay than "Very high"). On Wi-Fi, 30 fps. |
| "Medium" | 720p at a steady 45 fps, without pushing the phone. |
| "Basic" | 720p at 30 fps and a low bitrate: lighter than "Car". |
| "Very low" | 720p at 20 fps and a very low bitrate: the least for the battery and the connection. |

If you're connected, saving another profile makes the car and Android Auto reconnect by themselves in a few seconds.

> [!TIP]
> If you picked "Very high" by hand in an earlier version, it stays that way. Switch to "Automatic" or "Car": that's
> what keeps the phone from overheating (section 6).

**"Smoothness".** Only matters with the "Car" and "Automatic" profiles:

- "30 fps · less heat (recommended)": what the car asks for (30 fps and about 5 Mbit/s on the C10). It heats the phone
  the least.
- "60 fps · maximum smoothness": 60 fps and 8 to 12 Mbit/s, like the original HeadQLink (the C10 accepts them). The
  picture is smoother, but the phone runs hotter: if it reaches the "moderate" thermal state, Qonecta+ drops to 30 fps
  by itself (section 6). If you're connected, saving makes the car and Android Auto reconnect by themselves; otherwise
  it applies to the next session.

**"2K picture (experimental)".** Only in Auto extended and on 14.6-inch screens (C10, B10). The car asks for a picture 1920
pixels wide and stretches it to the 2560 of its screen, which is why it looks a bit soft. With this on, we already send it at
2560. It is off by default. The first time, the car asks "Does the 2K picture look right?":

- If it is sharp and smooth, tap "Yes, keep it".
- If you don't touch anything for 25 seconds (for example, because the screen stays black), the usual one comes back.

Try it with the car parked, preferably over the cable: the phone runs hotter, and if it gets too hot it drops to 720p on its
own. It has no effect with the 720p profiles. It is not available on the T03: its screen is 1024 pixels wide.

**Other "Picture settings" options:**

- "Hide the side panel after a few seconds (Auto extended)": on by default.
- "Keep the phone screen on (more heat and battery; otherwise it turns off as usual and projection continues)": off by
  default. **Leave it off** unless you need it.
- "Heat protection": what Qonecta+ does when Android reports the phone is getting hot (section 6).
  - "Normal (recommended)": drops to 30 fps at "moderate" (only if the session runs at 60), to 24 fps at "severe" and
    to 20 fps at "critical", always with less bitrate.
  - "Gentle": only lowers the bitrate; the fps never go below 30 except at "critical" (20 fps). For those who prefer
    smoothness even if the phone runs hotter.
  - "Off": changes nothing, it's only logged.

  Applies at once, without reconnecting.
- "Advanced ▾" › "Protocol engine":
  - "QDAuto (recommended)": the default engine, with reconnection without restarting Android Auto and heat adaptation.
  - "Original headqlink": the original HeadQLink engine, as a **fallback** if QDAuto gives you trouble.

  The change "Applies on next connection": tap "Disconnect" and then "Connect".
- "Advanced ▾" › "Wait for the car": "1 min", "5 min (recommended)" or "15 min". How long Qonecta+ keeps listening for
  the car, with Android Auto paused, after losing it (section 4). Longer = it comes back instantly after longer stops;
  shorter = the Android Auto server is switched off sooner. It applies from the next stop.
- "Advanced ▾" › "Android Auto server start": "Automatic (accessibility) · Recommended" or "Manual (no accessibility)"
  (section 3, [Without accessibility](#without-accessibility-manual-start-of-the-android-auto-server)). Applies
  immediately.
- Settings › "Connection" › "Android Auto server on between trips" (automatic start only; on by default): the server
  isn't turned off at the end, and the next trip starts Android Auto with the phone locked (starting it needs Android
  Auto's settings, which can't be used with the phone locked). It turns off by itself on a Wi-Fi without a password
  (Android 12 or later; on older versions this can't be known and it stays on). Restarting the phone or an Android Auto
  update turns it off, and the first time "Unlock the phone to start Android Auto" shows again. Off: it is turned off
  after every trip, as before.
- The rest of "Advanced" (fps, kbps, width, height, H.264 profile, latency optimizations, throttle) is for testing.
  Leave it empty or as it is.

### Settings from the car ("Auto extended")

The "Settings" button on the car's panel lets you change the picture profile and "Smoothness" ("Apply · reconnects in
a few seconds"), auto-hide the panel and latency optimizations, the "Electricity price" (€/kWh, for the cost of trips;
0.20 by default), and see the connection and engine in use. Only use it with the car stopped.

"Fuel" (in the car, Settings › Trip; on the phone, in Settings): "Petrol price" and "Diesel price" (€/l; 1.60 and
1.50 by default), "Compare with" (petrol or diesel) and the "Comparison car consumption" (6.5 and 5.5 l/100 km by
default). They give the savings against a combustion car (Efficiency, monthly report) and the CO₂ you avoid; on the
REEV, the petrol the generator uses is always counted at the petrol price.

"Currency" (on the phone, in Settings, above the prices): the one for prices and costs. "Automatic" uses your SIM
card's country, which does not change when you travel (with a Spanish SIM in Switzerland it stays in euros); or pick
one: euro, Swiss franc, pound, Danish, Swedish, Norwegian and Icelandic krone, złoty, Czech koruna, forint or leu.
When you change it, your prices are converted at an approximate rate: check them.

"Side panel color": "Automatic" (dark at night and light by day, like the car's screen) or one of 16 fixed colors, which
stays the same day and night. It applies at once, and the panel's text turns light or dark so it stays readable.

Below, "Hue" and "Light / dark" give any other color, and "Transparency" blends it into the black of the screen. "Side
panel on the right" moves the panel to the other side, with Android Auto against the left edge. "Split screen: Android Auto on the right" does the same as the ⇄ button
of the split screen. "Side panel buttons"
picks which ones show (Yes / No) and in what order (arrows); "Auto" and "Settings" stay fixed. With the panel shrunk to
icons, the weather (an emoji) with the outside temperature and the phone's battery (when known) show at the bottom; not
the time, since LeapOS and Android Auto already show it. And on the phone's main
screen, when a new version is out a notice shows its news and "Download and install" (the app downloads the APK and opens Android's installer; the
first time it asks to allow Qonecta+ to install unknown apps); the first time a freshly installed
version starts, its news is shown. In the ⚙ menu, "Check for new version" checks right away.

"Speed camera voice alerts" (on by default, except in Germany and Switzerland, where the law forbids the driver from using speed camera warnings; there they stay off unless you turn them on yourself): when you approach a camera, "Speed camera in 700 meters, limit 80",
once per camera; and if at 400 meters or less you are over the limit, "You are doing 95, limit 80". Cameras come
from OpenStreetMap, so some may be missing.

"Voice alert volume" (50 to 150 %, 100 by default, in Settings > Trip next to the speed camera alerts): it covers cameras, the charging plan, the road guide and the cable notices; above 100 % the phone's media volume is raised while it speaks and put back afterwards (in the car, the car's own volume also counts).

### "Language"

"Language" (Android 13 or later): "System language", "Español", "English", "Português (Portugal)", "Português
(Brasil)", "Italiano", "Français", "Deutsch" or "Nederlands". The car interface switches on the next connection. On Android 12 or earlier, the app uses the system
language.

### "TV list" and "Radio list" ("Auto extended")

Paste the URL of an M3U list (for TV, also the TDTChannels JSON list: `https://www.tdtchannels.com/lists/tv.json`) and
tap **"Add list"**: it appears at the top with a ✓. If you close with the URL pasted without tapping it, it is added
anyway. You can also tap "Choose file". Without a radio list, the car shows the popular stations: the most listened
to in your country (the phone's region or, if it has none, the mobile network's country). In the car, Radio ›
"Popular" › "Change country" picks another one, and "Automatic" goes back to yours.
In a long list, the car's "Search stations…" box filters as you type with the panel keyboard (by name or group, ignoring case and accents), "✕ Clear" empties it, and "Order" switches between the list order, A–Z and by group (remembered). In "Popular" it also searches the whole radio-browser.info directory (your country's stations first, then the rest of the world). In Android Auto, search and voice "play X" find among your favorites and recent stations.

### "My music" (Radio, "Auto extended")

In the car, Radio › "♪ My music" shows the songs on the phone (MP3, FLAC, OGG, M4A… the ones in Android's library:
the Music folder, Downloads or a USB drive), by artist and album. Tap one and the rest follow; "Shuffle" mixes them.
It plays like the radio: it keeps going when you change screen, with the panel's mini player and the steering
wheel buttons. It needs the "Photos, videos, music and location" permission (Android 13 or later).

If the radio or "My music" was playing when the connection with the car ended (when you switch it off, for example),
it carries on by itself when you connect again; a song, from where it was. Not if you had stopped it. It works in both
modes: in "Auto" (without the panel), the station comes back a few seconds after connecting, once Android Auto is on
the car, and not if other music is already playing. Turn it off in Settings › "Car screen" › "Resume the radio when
connecting".

### The radio in Android Auto

While Qonecta+'s radio (or "My music") is playing, **Android Auto shows it as what's playing**: the song, if the
station sends it, or the station's name, with its logo. Its buttons, and those on the steering wheel or your
headphones, then control the radio (⏯, previous and next station) until you play something else (Spotify, the TV or
another app). The same shows in the phone's notification and, over Bluetooth, on the car's instrument cluster (the
logo only if the car shows cover art over Bluetooth). Among Android Auto's music apps, **Qonecta+** appears with your
**Favorites** (the ★ ones) and **Recent** stations: tap one and it plays. Qonecta+ **never starts the radio by itself**
when connecting: what you choose plays, and what was playing when you switched the car off only if "Resume the radio
when connecting" is on.

> [!NOTE]
> For Qonecta+ to show up in Android Auto, turn on **"Unknown sources"** once in Android Auto's developer settings
> ("Open AA" › ⋮ › Developer settings), if you haven't already: it's the only way Android Auto shows apps installed
> outside Google Play. Without it the radio still plays, but Android Auto keeps showing the last music app (Spotify,
> for example).

### "Web bookmarks" ("Auto extended")

The shortcuts on the car's "Web" screen (YouTube, Google, Wikipedia and Twitch by default). Add your own with a
name and an address, remove them or reorder them with the arrows; "Defaults" puts back the original four.

### "Home Assistant" ("Auto extended")

If you have Home Assistant, enter your home's outside address (Nabu Casa or your own domain: in the car the phone uses
mobile data) and a long-lived access token (Home Assistant › your profile › Security), and tap "Test and save". In the
car, the side panel's **"Home Assistant"** button opens **your full dashboard**, with its cards, without logging in
again (it uses the same token). In "My dashboard in the car" you pick another dashboard (its path, such as
`lovelace/car`, or paste its address); empty, your usual one. If you also pick items on the phone (lights, plugs,
garage, blinds, scenes, sensors), "‹ My buttons" shows them as big buttons and "▦ My dashboard" goes back to the
dashboard; the last one you saw is remembered. The token is stored encrypted; while the dashboard is open its page uses
it, and it is removed from it when you close it.

With 📌 next to a chosen item you **pin it to the side panel** in the car (up to 3): one tap does it, without leaving
Android Auto (the garage door when you leave home). Locks and doors ask for a second tap within 4 s. When you tap a
button, there or in "My buttons", a **green ✓** shows if Home Assistant did it, or a red ✕ if not.

### "Aquarium" (Games › For the wait)

For the kids, with the car parked: colourful fish swimming, bubbles, seaweed and rays of light. **Tap the water** and
food falls for the fish to eat; tap a fish and it darts away. "Another fish" adds one (up to 14).

### "Games folder": NES, Mega Drive and Super Nintendo ("Auto extended")

⚙ menu › Games. Pick the phone folder with your games: one folder for every console, and .zip files work as they are
(the app ships none). In the car, Games › NES, Mega Drive or SNES open that folder and its subfolders, each with its
own games (.nes; .md, .gen, .bin or .smd; .sfc or .smc; and the .zip files that contain them). Tap a game to play, with touch buttons
or a Bluetooth gamepad connected to the phone. On the Mega Drive, the gamepad's X, A and B are A, B and C; LB, Y and RB
are X, Y and Z (six-button games), and Select is Mode. On the Super Nintendo they follow its pad's layout: the gamepad's A, B, X and Y are B, A, Y and X, and LB and RB are L and R. When a game starts, the phone shows "Gamepad connected to the
car": keep it in front so the whole gamepad reaches the game. Only with the car stopped. Games with saved progress save
it by themselves. The cores are RetroArch's: Nestopia (NES), ClownMDEmu (Mega Drive), bsnes (Super Nintendo, with the cartridge chips: Super FX, SA-1, DSP…) and PCSX ReARMed (PlayStation).

PlayStation (Games › PS1): discs as .chd (best: a single compressed file), .cue with its .bin files next to it, .pbp, .iso or an .m3u list for multi-disc games; inside a .zip too. The first time, the disc is copied to the phone (it shows how far along it is); after that it starts straight away. The last three discs played are kept. No Sony BIOS is needed: the core has its own. If you have yours (scph1001.bin, scph5501.bin…), put it in the games folder (or next to the game) and it is used. Some games need it: without it, Gran Turismo goes black when the race starts. Buttons go by position, like on its controller: A, B, X and Y on the gamepad are ✕, ○, □ and △; LB and RB are L1 and R1, and the triggers L2 and R2. Progress is saved on the memory card, as on the console.

### "Diagnostics"

- "Export log": section 8.
- "Sessions": the latest sessions with the car, one per line: when, how long, over which connection, the fps, the
  dropouts and how it ended. To see what went wrong without sending the log.
- "Test without Android Auto (pattern)": shows a test image in the car instead of Android Auto. It tells you whether
  the problem is the connection or Android Auto. **Turn it off afterwards.**
- "Test options (QDAuto)": for testing the engine. Normally leave them as they are. One of them is "Wait for the car to
  come back, in seconds (5-600; empty = 30)".
- "Extended mode preview": the car panel on the phone (landscape) with a demo drive; tap it as in the car. Nothing is
  saved, and it is not available while connected to the car.

### Real car data (Leapmotor account)

**What it is.** Optional. With your Leapmotor account, Qonecta+ reads your car's status from the Leapmotor cloud
(battery and range, charging, tyre pressures, doors, boot and lock, temperatures and odometer) and uses it in "Auto
extended":

- **"Status"** (the sixth "Car" tab): the battery in a ring with the range and the kWh left; charging (AC or DC fast,
  with the power and the time left) or, unplugged, the power leaving or entering the battery; the battery temperature
  (with "Cold battery: slower fast charging and less regeneration" below 10 °C); the four pressures on **a 3D C10** you
  rotate with your finger, the low tyre in amber (below 2.1 bar, 0.3 bar or more below the others, or with the car's own
  warning); open doors and boot (open on the model), the lock, the odometer and how old the data is. The cloud does not
  report the windows. The 3D view only redraws while you move it (it doesn't heat the phone); without WebGL you get the
  car seen from above.
- **"My car"** (fourth tab of the phone app, 0.3.10): your car as in the Leapmotor app, but here. At the top the
  range, the battery and whether it is locked; in the middle **the C10 in 3D** (turn it with your finger; open doors
  and boot open in the drawing); below, the row of orders **Unlock · Lock · Boot · Climate · Locate** (the same as the
  "Car" widget, with their confirmation: they need the car's PIN saved in "Car data" and the orders enabled; without
  them the row is dimmed; when the car's state is known, "Unlock" and "Lock" are a single button, here and in the widget: car locked, "Unlock" with the padlock in green; unlocked, "Lock" in red; if it is not known, both) the cards **"Charging"** (like the charging centre of the Leapmotor app: the % over a drawn battery, the charging state (unplugged, the km since the last charge Qonecta+ saw), the **"Unlock the charging cable"** button while the cable is plugged in, charging or already charged (in the "Car" widget, "Find" becomes "Cable" meanwhile), and the latest charges Qonecta+ saw, with the % and the charger) and **"Consumption"** (Week / Month / Year: km, energy, consumption per 100 km and the Driving / A/C / Other split, the same figures as the Leapmotor app, and the latest trips; "All trips ›" and "All charges ›" open Trips), and two cards that unfold: **"Climate"** (cabin temperature, the climate turned on from here
  and the climate button) and **"Health"** (the four pressures, amber for a low tyre or a warning; doors and boot;
  battery temperature; odometer). It only reads the cloud while the tab is visible.
- **C10 REEV (range extender):** Qonecta+ recognises it by itself (the car reports its tank) and switches the battery
  to 28.4 kWh. In "Status", the **tank** (%, exact litres, range on petrol and total range); in "Trips", the **litres**
  of each trip and L/100 km (with the generator off, "0 L: all electric"), and the cost including petrol; in "Route",
  the battery doesn't go below 20 % (where the generator steps in) and it says how many litres it will add to get there.
- **"Route"**: the current % is the real one ("−5"/"+5" disappear) and the battery on arrival comes from it with your
  variant's capacity. The **consumption forecast** is fitted to your car: it starts from the real consumption of your
  trips (its history) and is refined by the routes you finish (on arrival it compares the forecast with what the battery
  dropped). The hills part is physics and isn't touched: if what's left climbs, the forecast goes up even if your average
  is lower.
- **"Efficiency"**: the trip consumption is the real one (how much the battery dropped times its capacity, over the
  odometer km) once the battery has dropped 2 %; before that it says "too little used to measure yet". Next to the
  estimated power, the real one shows when the data is recent. From then on, the trip cost comes from that real
  consumption and "Where the energy goes" is fitted to it: the percentages are the model's, except climate and
  "other" once the car has uploaded them. The car doesn't upload those live: they arrive when it stops, and until then
  they stay estimated. "Avg. trips" uses the best data of each trip: the car's, the real one or the estimate.
- **"Trips"**: each trip's consumption is **the car's own** from its history (marked "CAR"; the same as the official
  Leapmotor app) or, if missing, the real one from the % drop (marked "REAL"); under "Records", the last 30 days' total
  according to the car.
- **Car history:** the cloud keeps your trips of the last weeks with the kWh (and on a REEV the litres) measured by the
  car itself, and its weekly average consumption. Qonecta+ reads it every 30 minutes at most (3 and 12 minutes after a
  trip ends) and the weekly average every 12 hours.

Every figure says where it comes from: "real · 40 s ago" (the age of the data: the cloud is not real time and, with
the car off, gives the last it knew) or "estimated".

**How to set it up** (⚙ › "Car data (Leapmotor account)", Android 6 or later):

1. **Client certificate.** The same one the LMB10 app asks for; Qonecta+ neither includes nor provides it. Tap "Import
   certificate…" and pick app.crt and app.key in the file picker: both at once (long-press to select two) or **one
   after the other** (it says which one is still missing; "Start over" forgets a half pick), a .pem with both blocks or
   a .p12/.pfx (it asks for the password if it has one).
2. **Account.** Your Leapmotor email and password, then "Sign in". The password is not stored.
3. **Car.** If the account has one, it is chosen; with several, pick yours.
4. **Battery.** The cloud does not report the variant: "C10 Life · 69.9 kWh", "C10 ProMax · 81.9 kWh", "C10 REEV ·
   28.4 kWh + petrol" (chosen by itself if the car has a tank) or "Other" (kWh by hand). It turns the % into kWh.
5. **"Read status now"** to check it: battery, range, charging, pressures and the age of the data.

With "Auto extended" running (or the "Extended mode preview"), Qonecta+ reads the car every 2 minutes (90 s with the
"Car" section on screen, like LMB10); if the car hasn't uploaded anything new (parked or asleep), every 5 and then 15
minutes; after errors, at 2, 5 and 10 minutes; and at most 400 reads a day (history included), so as not to abuse an
unofficial API. It stops when you disconnect. "Use the real car
data" turns it off without deleting anything.

**Lock the car when I walk away** (optional, off by default; in "Car data"). The C10 locks itself when you walk away;
the T03 doesn't, and Qonecta+ can do it for you (it works with any model; with a T03 it suggests it in "My car"). When
the phone loses the car's Bluetooth, it waits a minute (if the Bluetooth comes back within that minute, it does nothing)
and checks the car in the Leapmotor cloud:

- if it's already locked, switched on or moving, it does nothing;
- if it's unlocked with every door and the boot closed, it locks it and says "I locked the car as you walked away", with
  an **"Unlock"** button (it asks you to unlock the phone and confirm); if the car doesn't confirm it, "I couldn't lock
  the car", with **"Try again"**;
- it **doesn't lock** if a door or the boot is open ("The car is still unlocked", saying which) or if it can't get a
  reliable reading: the cloud doesn't answer, the session has expired or the reading is from before you walked away ("I
  couldn't check the car: it may still be unlocked"). It never locks blindly.

It needs the Leapmotor account connected and the car PIN saved (it is sent without asking, like the "Cheap charging" plan and the warming of "Warm
battery for the charger" if you turn them on, and it only locks). It goes through the cloud: it takes a few seconds, the car needs mobile coverage (in a garage without coverage
you'll most likely get the "couldn't check" warning) and the phone needs a connection. Once per walk-away, with one
reading of the daily cap (two if it has to check the lock).

Losing the Bluetooth doesn't always mean walking away: the T03 turns it off when you switch the car off, so the minute
counts even if you are still next to the car or the phone stayed inside. That's what **"Only if I've really walked
away"** is for, below the switch (off by default; it needs location "Allow all the time"): Qonecta+ compares the phone's
own positions and only locks once you have moved about 40 metres. While it checks (8 minutes at most) there is a notice
with **"Lock now"** and **"Not this time"**. If it can't tell that you have walked away (the phone stayed inside, you are at
home with the car at the door, or in a garage with no signal), it doesn't lock: it says "The car is still unlocked", with
"Lock now". Your location is never saved or sent. Mind that it doesn't know where the keys are: if you walk away with the
phone and they stay inside, it locks.

**Cheap charging** (experimental, optional and off by default; in ⚙ › "Cheap charging"). When you plug the car in **at
home**, Qonecta+ picks the cheapest continuous period before your departure time and sets the car's charging window
through the Leapmotor cloud.

- **Tariff:** "PVPC (Spain, hourly prices)", read from Red Eléctrica (tomorrow's prices come out in the evening; until
  then the window is provisional and is recalculated by itself); "Three bands (off-peak, mid-peak, peak)", with your
  prices and hours; or "Flat rate", where there is no cheap hour and the car charges when plugged in.
- **Settings:** "Departure time", "Battery target" (50–100 %) and "Home charger power".
- **Notification** with the window, the cost and the saving, and a **"Charge now"** button (removes the window and the
  car charges). In the morning, another one with what it cost. "My car" has a card with the state and, with PVPC, the
  hourly prices.
- **Your plan goes back to how it was when you unplug** (or with "Charge now", or when you turn the feature off). If
  you already had a window set in the car yourself, it is respected and nothing is touched.

It needs the Leapmotor account connected, the car PIN saved and "Home" saved in the Route tab (the car must be within
300 m). AC charging only. Plugging in is detected by the background check (every 15 minutes or more), so the window may
take a few minutes to be set; the car charges meanwhile.

**Warm battery for the charger** (experimental, optional and off by default; in ⚙, next to "Cheap charging", and in the
car in Route › "Filter" › "Charging plan"). If the route plan has a **fast-charging stop** (DC, 40 kW or more) and it is
**below 15 °C** outside, about **25 minutes before arriving** Qonecta+ asks the car through the Leapmotor cloud to warm
the battery, so it charges fast from the first minute (with a cold battery, fast charging is much slower). It is shown on
the car screen ("Warming the battery for the charger at … · arriving in 24 min") and said by voice (if "Voice alert if
the plan changes" is on), with a **"Cancel"** button.

- Once per stop. It is not sent if the battery is already warm or warming, if you would arrive below 10 % (warming uses
  battery) or if less than 5 minutes are left. The temperature is the weather shown on the panel (without it, the
  forecast at the stop).
- **It turns itself off** if the arrival is delayed by 20 minutes or more (a traffic jam, another plan), if the stop
  leaves the plan, if the trip ends far from it or if 20 minutes pass after the expected time without arriving. Once
  plugged into fast charging it does nothing more.
- It needs the Leapmotor account connected and the car PIN saved (it is sent without asking). If the car answers that it
  does not have the feature (it may happen with the T03), it is turned off for that car and said once.

**Privacy and security.**

- Read-only, with one optional exception: the **commands of the "Car" widget and of the "My car" tab** (lock, unlock, boot, climate, find and unlock the charging cable),
  and only if you save your car PIN in "Car data" → "5 · Car PIN" and turn on the widget commands there (the PIN is
  the one in the Leapmotor app; stored encrypted on the phone and never logged). Without a PIN, Qonecta+ **never sends
  commands to the car**, and no other command exists (no charging or limits). Every command is confirmed before it is
  sent (except, if you turn them on, "Lock the car when I walk away", which only locks, the "Cheap charging" plan and
  the warming of "Warm battery for the charger", which is announced with "Cancel"); "Forget PIN" deletes it.
- Your data only goes **to Leapmotor's servers**. The car's location is neither read nor stored.
- The certificate, the session and the trip history are stored **encrypted** with an Android Keystore key, outside
  backups. The password
  is not stored: if the session expires, "Status" says so and you sign in again on the phone.
- The Leapmotor server uses a certificate from its own authority. Qonecta+ checks that its key is the known one; if it
  ever changes, it does not connect until you accept it on the phone (only do so on a network you trust).
- In the log: the masked email (c\*\*\*@e\*\*\*.com) and one line per read (%, range, charging, kW, km and latency),
  with no tokens, VIN or location.
- "Sign out and delete data" deletes the certificate, the session and the account settings from this phone.

> [!WARNING]
> It uses an **unofficial Leapmotor API**: it may stop working at any time, and Qonecta+ is not affiliated with
> Leapmotor. With the **C10 REEV**, the real consumption from the % drop is meaningless while the generator charges on
> the move: then the car's history and its petrol counter rule.

The protocol comes from **[LMB10](https://github.com/txurtxil/LPB10)** by **txurtxil** (GPL-3.0). The REEV tank signals
and the trip history come from **[leapmotor-mate](https://github.com/ProtossBlaster/leapmotor-mate)** (ProtossBlaster),
and the weekly consumption from **[leapmotor-api](https://github.com/markoceri/leapmotor-api)** (markoceri), both
AGPL-3.0.

---

## 6. Heat and battery

Projecting video over Wi-Fi with GPS on heats the phone. In the first long test, with the "Very high" profile at
60 fps, the S25 Ultra reached Android's "severe" thermal state within 15 minutes and later "critical". That's why this
version brings three changes:

1. **"Car" profile:** sends 30 fps and the bitrate the C10 asks for (about 5 Mbit/s). That's exactly what the car
   shows: more doesn't look better and runs hotter.
2. **Phone screen off:** the screen turns off as usual and projection continues. The "Keep the phone screen on" option
   is off by default.
3. **Automatic heat adaptation** (Android 10 or later and the QDAuto engine; it does nothing with "Basic" in "Auto"
   mode, because that profile doesn't re-encode):

| Android thermal state | "Heat protection" Normal (recommended) | "Gentle" |
|---|---|---|
| Normal or light | Nothing: the session's fps and bitrate. | Nothing. |
| Moderate | To **30 fps** if the session runs at 60 because of "Smoothness" (at 30, the same fps) and 80 % of the bitrate. | Only the bitrate, to 80 %. |
| Severe | Drops to **24 fps** and at most **3.5 Mbit/s**. | **30 fps** at most and 3.5 Mbit/s. |
| Critical or worse | Drops to **20 fps** and at most **3 Mbit/s**. | The same: 20 fps and 3 Mbit/s. |

It steps down straight away. It goes back to normal once the phone has been cooler for **30 seconds in a row**. It does
this without cutting the session or restarting Android Auto, and without any warning: you'll just notice a slightly less
smooth picture. It's recorded in the log. With "Heat protection" set to "Off" nothing changes (it's only logged). If the
link is also tight, the lower of the two caps (heat or link) applies.

**Anticipation** (Android 11 or later): besides the status, Android gives a forecast of the thermal headroom. If it stays close to the limit (0.85) for 20 seconds, the picture drops to 45 fps (if it was at 60) and 90 % of the bitrate; closer still (0.92), to 30 fps and 80 %. That way the phone does not reach "severe" and there are no sudden drops. It goes back step by step after a cooler minute. With "Off" it does nothing either.

**Charging and heat:** above 80 %, charging is what heats the most. If the phone is charging above 80 % with the battery at 39 °C or more, Qonecta+ suggests (once a day) turning on "Protect battery" (charges up to 80 %), with a button to the battery settings.

**Tips**

- Use the "Automatic" or "Car" profile.
- **Lock the phone** as soon as Android Auto appears.
- Avoid **direct sunlight**: don't leave it on the dashboard or against the windscreen.
- A **ventilated or fan-cooled mount**, for example on the air-conditioning vent, is better than a closed tray. If the
  wireless charger makes it very hot, charge it by cable.
- While projecting, **don't record 4K video**, play games or run other heavy apps on the phone.
- Take off a thick case in summer.
- On long trips, keep the phone charging, by cable if possible.

---

## FAQ

**After an update, why do I have to turn accessibility on again?**
Android (and some manufacturers) turns off an app's accessibility services when it is updated from an APK. Since 0.2.62
Qonecta+ notifies you when that happens, and the notification opens the setting; ⚙ › "Check" › "Enable" works too.

**Installing says "App not installed as package conflicts with an existing package".**
You have another app with the same identifier signed with a different key, almost always the original HeadQLink.
Uninstall it (its settings are lost) and install Qonecta+ again.

**When I disconnect, the phone seems to reboot (black for a moment, the launcher reloads).**
That was Android's "car mode": leaving it makes Android reload every app. Since 0.2.62 Qonecta+ no longer uses it. If you
want it back: "Picture settings" › "Advanced" › "Android car mode while projecting".

**Music is quieter than with a dongle.**
With Qonecta+ the audio goes over the car's Bluetooth, not the cable. Set the phone's media volume to maximum and use the
car's. If it is still low, enable "Disable absolute volume" in the phone's Developer options. And in Settings › Sound there
is **"Extra volume"**: it turns up to 300 % everything the phone plays while it is connected to the car (music, Maps voice,
radio and videos); when you disconnect, the sound goes back to normal.

**On the T03 everything looks huge.**
Since 0.2.55 Android Auto adapts to small screens by itself. For smaller or bigger: "Picture settings" › "Android Auto
size" (also from the car, Settings › Picture).

**With the "Maximum (cable)" profile the car screen stays black or glitches.**
That is H.264 High, which not every car accepts. Go back to "Car", or stay on "Maximum" with "Advanced" › "H.264
profile" › "Baseline".

**No route and no chargers appear.**
Usually the terrain-elevation service was overloaded. Since 0.2.60 the route appears anyway (ignoring hills, and says
so). If nothing appears, check the phone has mobile data.

**TV is missing some national channels.**
They have no open internet stream, so no M3U list carries them. With the TDTChannels JSON list
(`https://www.tdtchannels.com/lists/tv.json`) some broadcasters open their live web page, and YouTube channels show up.

**With a Bluetooth controller the phone screen turns on with every button.**
Android does that and an app cannot prevent it. Since 0.2.60 the phone shows a black cover at minimum brightness while
you play; touching the phone removes it.

**Can I support the project?**
Qonecta+ is free and has no ads. If it's useful to you, you can buy me a coffee on [Ko-fi](https://ko-fi.com/charlysev)
(card or PayPal) or with [PayPal](https://www.paypal.me/CharlysEV); also from the app, in "About and credits". Thank
you!

**How do I ask for help?**
Export the log (section 8) and say what happened and when. It carries no passwords, addresses or typed text.
To report a bug or suggest something, open an issue at [github.com/CharlysEV/qonecta/issues](https://github.com/CharlysEV/qonecta/issues). It's public: better share the log privately.

---

## 7. Troubleshooting

Always start with the ⚙ menu › "Requirements check": every red row has its own button.

| Symptom | Likely cause | What to do |
|---|---|---|
| On the cable, the car's screen freezes and "Disconnect" and "Connect" don't fix it | The car's mirroring app (QDLink) has frozen with the cable plugged in: it stops answering and doesn't even read what it gets. It's the car, not the phone. | Unplug the cable, plug it back in and open QDLink on the car's screen; Qonecta+ reconnects by itself. It tells you by voice and with a notice on the phone ("The car's app has frozen"). If there was already a picture on this trip and the car's Bluetooth is still connected, there's no need: Qonecta+ carries on by itself over Wi-Fi Direct ("Switch to Wi-Fi Direct if the cable drops", on by default). |
| The car isn't found ("Searching…" all the time) | The car isn't on the phone's hotspot, the hotspot switched itself off, or the mirroring app isn't open in the car. With Wi-Fi Direct: the hotspot is on or Wi-Fi is off. | Check the "Network" row: it should say "Hotspot on (…)". Join the car to the hotspot (car Settings › Wi-Fi) and open the mirroring app. Turn off the hotspot's auto-off. After 5 minutes without the car announcing itself Qonecta+ stops: tap "Connect" again. |
| "Port 18463 is busy (is QDLink open?)", or "Port 18463 · Busy" in the "Requirements check" | The QDLink app (or another one) is open on the phone and holds the port. | "Force stop" QDLink. Qonecta+ retries every 5 s and the warning clears by itself. |
| Black screen in the car, or an error in the "Auto" row | Android Auto didn't start: the phone was locked ("Doesn't start: unlock the phone"), or developer mode or accessibility is missing. | Unlock the phone (with the "Unlock the phone to start Android Auto" notification, it starts by itself when you unlock). If it still fails, check the "Requirements check" and tap "Disconnect" and "Connect". To find out what's failing, turn on Diagnostics › "Test without Android Auto (pattern)": if you see the test image, the connection is fine and the problem is Android Auto (turn it off afterwards). If nothing works, try the "Original headqlink" engine. |
| Choppy or delayed picture | Hotspot on 2.4 GHz, hot phone, profile too high, or phone screen on (with the screen on, Android scans for Wi-Fi networks often). | Hotspot on 5 GHz, "Automatic" or "Car" profile, lock the phone and cool it down. If it continues, try "Medium". |
| Many radio dropouts (the picture stops for half a second again and again; in the log, «Corte … RADIO» and «enlace muy congestionado» lines) | The radio between the phone and the car can't carry more: hotspot on 2.4 GHz, the phone in a pocket, in a metal tray or far from the screen. Qonecta+ already lowers the quality as far as it can (down to 1.2 Mbit/s and 20 fps), but with the radio saturated that isn't enough. | Put the hotspot on **5 GHz** (Settings › Hotspot › Band). Keep the phone out of pockets and metal trays and close to the car's screen. The **USB cable** is the most stable. In the log, the «radio de la zona Wi-Fi» line gives the band and channel when Android lets the app read them. |
| The picture is less smooth than with the original HeadQLink | The original sent 60 fps; Qonecta+ sends 30 (what the car asks for) so the phone doesn't overheat. Or the phone is already hot and the heat adaptation has lowered the fps, or the link is tight and the bitrate or fps were lowered. | "Picture settings" › "Smoothness" › "60 fps · maximum smoothness" (with the "Car" or "Automatic" profile). If heat lowers the fps, "Heat protection" › "Gentle" (section 6). In the log, the "HQL/Térmico" lines ("estado térmico 2" or higher) and the "enlace:" lines tell you which of the two it is. |
| The picture freezes for about 10 s and then reconnects | In earlier versions, a full frame larger than ~512 KB hung the car's receiver, which stopped reading until the connection dropped. **Fixed**: Qonecta+ no longer sends any that large and keeps them at about 300 KB at most. | Update Qonecta+. If it happens with the "Basic" profile (there Android Auto decides the size), use "Automatic" or "Car". If it continues, export the log (section 8). |
| A video or a TV channel plays without sound | Its audio is AC-3, E-AC-3 (Dolby Digital Plus) or DTS, which many phones cannot decode. **Fixed**: Qonecta+ decodes it with FFmpeg when the phone cannot. | Update Qonecta+. If "No sound: this phone can't decode this video's audio…" still appears, export the log (section 8). |
| It disconnects often | Hotspot auto-off, battery saving, QDLink open, or the car's mirroring app closed. | Short dropouts reconnect by themselves ("Reconnecting…"). If they're long or frequent: "No battery restrictions", "Samsung: never sleeping apps", turn off the hotspot's auto-off and close QDLink. If it continues, export the log (section 8). |
| "Start (or restart) the Android Auto server" notification, or the "Auto" row says "Waiting for the Android Auto server" | Manual start, and Android Auto doesn't answer: its server is off (after restarting the phone or updating Android Auto) or blocked: a connection was cut halfway (something connected and left without a word, or a session dropped abruptly). | Tap the notification or the row: Android Auto › ⋮ › "Stop head unit server" (if shown) and ⋮ › "Start head unit server". Qonecta+ retries every 5 s and carries on by itself. |
| "Qonecta+ can't find the server button" notification | Android Auto has updated and changed its ⋮ menu (the automation looks for it by its text). | "Open AA" and start it by hand, or "Manual start". See [Android Auto versions](#android-auto-versions) and export the log (section 8). |
| "Android Auto connects and drops after a few seconds" notification | A known symptom of some new Android Auto versions (17.8). | Clear Android Auto's cache (Settings › Apps › Android Auto › Storage › Clear cache), stop and start its server, or go back to a tested version ([Android Auto versions](#android-auto-versions)). |
| Accessibility turns itself off | Android turns it off when the app is updated, or if the app crashed. Some manufacturers do too. | "Requirements check" › "Turn on". If it says "On but not running", turn it off and on. If it says "Restricted setting", use "Allow restricted settings" (section 3). Remove the battery restrictions. |
| Android Auto asks you to check the phone | It's the first time Android Auto sees this "car screen", or it needs you to grant a permission or confirm something. | Park, unlock the phone and accept what Android Auto asks. It usually happens only once. |
| The phone gets very hot | "Very high" or "High" profile, direct sun, screen on, wireless charging. | Section 6. |
| "Android Auto server open · Unlock the phone to close it" notification | The session ended with the phone locked and the Android Auto server is still open. | Unlock the phone: Qonecta+ closes it. |
| After a stop it takes a long time to come back, or you have to close and reopen the app | The stop lasted longer than "Wait for the car" and Qonecta+ closed everything; when you unlock, it first closes Android Auto ("Closing Auto…") and then it has to be started again. | Raise "Wait for the car" to "15 min" (Picture settings › Advanced) and turn on the Bluetooth automatic connection: when you're back, Android Auto returns instantly without unlocking. If you see "Unlock the phone to start Android Auto", unlock it and wait: it starts by itself, without opening the app. |
| "Closing Auto…" or "Starting Auto…" doesn't go away, or the "The Android Auto server is still on · Tap to turn it off" notification | The automation of the Android Auto settings didn't finish (for example, the phone locked halfway). | The overlay goes away by itself after 15 s. Tap the notification with the phone unlocked to switch the server off. If it keeps happening, export the log (section 8): the "ciclo:" lines record every step. |
| The car data freezes when you lock the phone (speed, route, trip, consumption; it comes back when you unlock) | Qonecta+'s location is only "while using the app" and Android cuts its GPS with the phone locked. The car screen and the motion sensors keep going; the GPS doesn't. | "Requirements check" › "Location all the time" › "Open" › "Allow all the time". In the log, "GPS: ubicación todo el tiempo sí · con el móvil bloqueado llega" confirms it works. |
| The automatic connection doesn't start | The Bluetooth name doesn't match, or Android won't let it start in the background. | Check the text in the "Automatic connection" prompt, remove the battery restrictions, or tap the "Tap to connect Qonecta+" notification. |
| It won't install or update | Play Protect, Samsung Auto Blocker, or a version with a different signature. | Section 2. |

---

## 8. Exporting the log to ask for help

If something goes wrong, the log helps a lot to find the cause. **Export it right after the problem** and, if you can,
note the time it happened.

1. ⚙ menu › "Diagnostics".
2. Tap **"Export log"**. You'll see "Exporting the log…" and then "Saved to Downloads/Qonecta/…".
3. The "Share Qonecta+ log" sheet opens: send it by email, Telegram, Drive or any app you like, or just keep it.

<!-- screenshot: Diagnostics screen with "Export log" -->

**Where it goes:** `Downloads/Qonecta/Qonecta-log-YYYYMMDD-HHMMSS.zip`. On Android 9 or earlier it stays in the app's
folder (`Android/data/com.headqlink.app/files/exports/`) and the message shows the exact path.

**What's in the ZIP**

| File | Contents |
|---|---|
| `resumen.txt` | App version, phone model and Android version, your settings, connection and engine, current status, network interfaces, recent sessions and the list of included files (in Spanish). |
| `logs/` | The full log, with `sessions.csv` (one line per session with the car). |
| `car/`, `perf/`, `logcat/`, `crash/` | Car journal, performance, the app's system log and crashes (the most recent ones). |

**Log privacy**

- **It includes:** car identifiers (CarUUID, ProjectID), IP addresses, network names, the phone model and your
  settings.
- **It doesn't include:** your GPS trips (`trips/` is never exported), coordinates or destinations, or screenshots. Logs
  written by earlier versions could contain some location.
- **Nothing is sent automatically:** you choose who to share it with. Better privately, not posted in public.

You can ask for help on the project's GitHub page: [CharlysEV/qonecta](https://github.com/CharlysEV/qonecta).

---

## 9. Security, privacy and legal notice

### Permissions and what they're for

| Permission | What for | When |
|---|---|---|
| Accessibility "Qonecta+ touch" | Starting and stopping the Android Auto server by tapping through its developer menu, and receiving the car's touches. **It's limited to Android Auto:** it doesn't see other apps. | Android Auto 17.4 or later |
| Nearby Wi-Fi devices (or Location on Android 12 or earlier) | Joining the car's Wi-Fi Direct network. | Only with "Wi-Fi Direct" |
| Notifications | Seeing the connection status and warnings. | Always (recommended) |
| Bluetooth (nearby devices) | Recognising the car's Bluetooth. | Only with the automatic connection |
| No battery restrictions | Keeping it running with the screen off. | Recommended |
| Display over other apps | Opening Android Auto with the phone in the background. | Optional |
| Photos, videos, music and location | Gallery, your music and driving panels. | Optional, "Auto extended" |
| Location all the time | Keeping the "Car" panels going with the phone locked. Only used with the link running or the "Car" screens open. | Recommended, "Auto extended" |
| Microphone | "Speak" in "Search destination": the phone's speech recognition understands it. | Optional, "Auto extended" |
| Internet | "Auto extended" services (OpenStreetMap, OSRM, Open-Meteo, radio-browser.info), the destination search (Photon and Android's address search, Google's: they receive what you type), the trip map (OpenStreetMap tiles), your TV and radio lists and, if you set it up, the Leapmotor cloud (real car data, read-only). | Only those features |

- Qonecta+ **sends no telemetry** and has no ads.
- It **doesn't share GPS** with Android Auto by default.
- Its internal services aren't open to other apps.
- The APK declares other permissions inherited from Open Headunit. Qonecta+ doesn't ask for them during setup; the
  microphone is only used for "Speak" in the search (if it isn't allowed, the car says how to allow it).
- The search's **recent destinations** and the **trip routes** are only stored on the phone (the log carries neither
  destinations nor positions).

> [!IMPORTANT]
> **The Android Auto server.** With Android Auto 17.4 or later, Qonecta+ switches on the "head unit server" in Android
> Auto's developer mode. While it's on, it listens on all of the phone's networks, so **Qonecta+ switches it off when
> it finishes**: when you tap "Disconnect" or when "Wait for the car" runs out (at most 15 minutes without the car, with
> Android Auto paused and holding the server). With the phone locked it can't switch it off, and keeps it on hold until
> you unlock ("Auto on hold until you unlock the phone…"). **Unlock the phone after every trip.**
>
> With the manual start (no accessibility), Qonecta+ can't switch it off: at the end it closes Android Auto, but the
> server stays on (that's what lets the next trip start without touching anything). **Stop it yourself** (Android Auto ›
> ⋮ › "Stop head unit server") if you're not going to use it, especially on a public Wi-Fi.

**When you're not using it:**

- Tap "Disconnect" if you opened Qonecta+ outside the car: it starts connecting as soon as it opens.
- Turn the hotspot off.
- Turn off "Connect when the car's Bluetooth is detected" if you don't want it to start by itself.
- If you stop using it for a while, turn off the "Qonecta+ touch" accessibility service and, if you like, leave Android
  Auto's developer mode.

### Legal notice

- **The software is provided "AS IS", WITHOUT WARRANTY of any kind.** It's experimental, relies on an undocumented
  protocol and may fail or stop working at any time.
- **The authors accept no liability** for damage of any kind: accidents, injuries, damage to the car, the phone or third
  parties, data loss, fines, loss of warranty, or breach of third-party terms. You use it **at your own risk**.
- **Don't use it while driving.** The driver alone is responsible for obeying traffic laws. Don't watch videos, TV, web
  pages or games while moving.
- Qonecta+ is **not affiliated with, endorsed or sponsored by** Leapmotor, Google, Neusoft, Open Headunit or any other
  company or project. Leapmotor, C10, Android Auto and QDLink are trademarks of their respective owners.

### Licence and credits

- **Qonecta+ is made by [CharlysEV](https://github.com/CharlysEV)** (Copyright © 2026 CharlysEV).
- Licensed under the **[GNU AGPL-3.0](LICENSE)**. You're entitled to the source code: it's at
  [github.com/CharlysEV/qonecta](https://github.com/CharlysEV/qonecta). Sections 15 and 16 of the licence (no
  warranty and limitation of liability) also apply.
- Based on **[headqlink](https://github.com/ryazrm/headqlink)** by **ryazrm**, which in turn builds on
  **[Open Headunit](https://github.com/andreknieriem/open-headunit)** by **André Rinas (andreknieriem)**, and on the
  original work of **Michael Reid** ([copyright notice](COPYRIGHT_MICHAEL_REID_GPLv3AFFERO.txt)). Qonecta+ is an
  independent project with no relationship to HeadQLink, Open Headunit or their authors.
- **QDAuto** protocol engine: [CharlysEV/qdauto](https://github.com/CharlysEV/qdauto).
- Real car data (Leapmotor account): the protocol, ported from **[LMB10](https://github.com/txurtxil/LPB10)** by
  **txurtxil** (GPL-3.0); the "Car" widget commands and the weekly consumption, following
  **[leapmotor-api](https://github.com/markoceri/leapmotor-api)** by **markoceri**; the REEV tank and the trip history,
  following **[leapmotor-mate](https://github.com/ProtossBlaster/leapmotor-mate)** by **ProtossBlaster** (both AGPL-3.0).
- 3D car: **[three.js](https://threejs.org)** (MIT) and the "LEAPMOTORS C10" model by **vinishows-1753d1** (CC BY 4.0,
  modified). Maps: **[Leaflet](https://leafletjs.com)** (BSD 2-Clause).
- Online data: maps, roads and chargers © **OpenStreetMap** contributors (ODbL), through Overpass, OSRM, Photon
  (komoot) and Nominatim; weather and elevation by **Open-Meteo.com** (CC BY 4.0) and Open Topo Data; chargers in Spain
  from the MITECO registry published by the DGT and in Germany from the **Bundesnetzagentur** Ladesäulenregister
  (CC BY 4.0) and in Switzerland from the **Swiss Federal Office of Energy** (ich-tanke-strom.ch, open data); radio from **radio-browser.info**; Road guide places from **Wikipedia** (CC BY-SA); Karaoke lyrics
  from **LRCLIB**.
- Emulators: Nestopia, halfNES, bsnes, ClownMDEmu and PCSX ReARMed, each under its own licence. All of it, in
  [NOTICE](NOTICE).
