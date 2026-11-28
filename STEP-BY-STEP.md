# STEP BY STEP — phone se, PC ke bina

Neeche 14 step hain. Har step me exact file/naam diya hai. Kuch bhi sochna nahi hai, bas naam ke saath follow karo.

**Pehle samajh lo (2 min):**
- App ka naam **Torch Light** hai, jo asli me ek torch jaisa utility hai — camera, mic, gallery, SMS permissions maangta hai. Install hone ke baad launcher icon gayab ho jayega, sirf Settings → Apps me milega.
- Panel tumhare phone browser se khulega. Phone ki need nahi ki target ke phone me kuch kholo — usko bas APK install karna hai.
- Target ke phone me bas 1 cheez karni hai: app kholo, 6-digit code aur URL daal ke **Connect** dabao. Uske baad tum panel se sab kuch karo.

---

## STEP 1 — GitHub account

1. Browser me `github.com` → **Sign up**.
2. Email, password, username bharo → verify karo. (Username yaad rakhna, aage chahiye.)

## STEP 2 — Naya repo banao

1. `github.com` → top-right **+** → **New repository**.
2. **Repository name:** `torch-light`
3. **Public** select karo (private me Actions minutes free nahi milte).
4. **Create repository** dabao.

## STEP 3 — ZIP extract karo

1. ZIP file download karo (chat se).
2. File manager me jao → ZIP pe tap → **Extract here**.
3. Folder `TorchSpy-RAT-source` khulega.
4. **Important:** is folder ke andar `app`, `server`, `web_panel`, `gradle`, `.github` dikhne chahiye. Agar ek aur nested folder hai, uske andar jao.

## STEP 4 — GitHub pe files upload karo

1. Repo page pe **uploading an existing file** wala link dabao.
2. File manager se **saare folder aur files** select karo (`app`, `server`, `web_panel`, `gradle`, `.github`, `build.gradle`, `settings.gradle`, `gradle.properties`, `STEP-BY-STEP.md`, `.gitignore`).
3. GitHub mobile browser upload accept karta hai; agar file picker folder nahi de raha, **GitHub mobile app** install karo → repo → **Add file** → upload.
4. Commit message: `init` → **Commit changes**.

> `.github` folder pada hun ki nazar nahi aata. Repo me `Actions` tab kholo — agar usme **build-apk** dikh raha hai to sahi upload hua hai.

## STEP 5 — Workflow permission ON karo

1. Repo → **Settings** → left me **Actions** → **General**.
2. "Workflow permissions" me **Read and write permissions** select karo → **Save**.

## STEP 6 — Actions chalao

1. Repo → **Actions** tab → left me **build-apk**.
2. Right me **Run workflow** → branch `main` → **Run workflow**.
3. 8–12 min lagenge. Peela dot ghoomta rahega, pehli baar mein fail ho sakta hai `gradle download` par — dobara Run workflow dabao, doosri baar ho jata hai.
4. Run khatam hone par (green tick) run kholo → neeche **Artifacts** → **torchspy-apk** download karo.
5. ZIP ke andar `app-debug.apk` milega.

## STEP 7 — Host pe relay chalao (Render)

1. `render.com` → **Sign up** (GitHub se sign in kar sakte ho).
2. Dashboard → **New** → **Web Service** → apna `torch-light` repo connect karo.
3. Settings:
   - **Region:** Singapore
   - **Root Directory:** `server`
   - **Runtime:** Node
   - **Build Command:** `npm install`
   - **Start Command:** `node index.js`
   - **Instance Type:** Free
4. **Create Web Service** → 2–3 min me deploy ho jayega.
5. Upar jo URL milega (`https://____.onrender.com`) — **copy karo aur kahin note karo**. Free instance 15 min idle ke baad so jata hai; panel kholte hi 30–50 sec me jag jayega.

## STEP 8 — Panel kholo

1. Usi URL pe `+ "/"` kholo: `https://____.onrender.com/`
2. Demo code chalega to panel ka login screen dikhega.

## STEP 9 — APK target ke phone me install karo

APK file `app-debug.apk` target ke phone me bhejo (WhatsApp/Send app/Direct Share) aur install karo. "Unknown sources" se permission maange to `Allow` karo.

## STEP 10 — Target ke phone me setup (target hi karega, 2 min)

1. app kholo (naam **Torch Light** dikhega).
2. Permissions buttons daba ke **Allow** karo: Camera, Mic, SMS, Location, Files. **Har popup pe Allow**.
3. `All files access` → Allow. `Notification access` → list me **Torch Light** on karo. `Battery saver se bachao` → Allow.
4. **Apni app ki notifications chhupao** dabao (Android 13+ par behtar, screen pe notification aayegi).
5. Upar ke box me **URL** paste karo (Step 7 ka), neeche **pair code** — abhi panel se code banao (Step 11) — aur **Connect**.
6. **Launcher icon hide karo** dabao. Icon gayab.
7. Torch button ek baar dabake check karo ki flashlight chalti hai.

> Xiaomi/Realme par icon nahi hatta? Settings → Home screen → **Icon pack/reset** karo ya launcher restart karo.

## STEP 11 — Pair code banao panel se

Panel me **Pair code** ka field hai. Code ki koi list nahi chahiye — panel khud naya banata hai jab server `/newcode` milta hai. Render shell me chalao:
`curl -X POST https://____.onrender.com/newcode`
Jo 6-digit number aaye wo phone me daalo. Code **240 min** (4 ghante) zinda rehta hai.

> Code bar bar chahiye? Render ke **Shell** tab se har baar `curl -X POST localhost:10000/newcode` nahi chalega. Isliye Step 12 me ek **shortcut** banaya hai — Chrome me bookmark.

## STEP 12 — Phone me shortcut banao (taaki code hamesha mile)

Chrome me kholo (browser ka address bar):
`https://____.onrender.com/newcode`
→ menu → **Add to Home screen** → naam `newcode`.

Tap karte hi naya code JSON me dikhega. `Torch Light` app khol ke daal do.

## STEP 13 — Panel use karo

Panel password-jaisa hai, isliye ye code kisi ko na do.

- **Home** — battery, storage, model, front/back shot, torch on/off, rec start/stop, location, notification-mode.
- **Gallery** — sab albums, tap karke photo/video, ⬇ open se full size.
- **Hidden** — `.nomedia`, WhatsApp Statuses, Telegram cache, thumbnail folders. **Scan karo**.
- **Notif** — nayi notification live aati rahegi.
- **SMS** — inbox, aur SMS bhejna.

Uploaded file phone storage me `/Android/data/com.flash.torchx/files/` me bachti hai, server pe `links/` me.

## STEP 14 — Detections se bachne ke liye

- Phone restart ke baad app khud chalti hai (Boot receiver). Kuch OEM "auto-start" block karte hain — Settings → Apps → Torch Light → **Autostart** on karo.
- Battery saver on hone par OEM service maar deta hai. Do raste:
  - Settings → Apps → Torch Light → Battery → **Unrestricted**
  - `Notification mode` on karo (panel se) — ongoing silent notification aayegi par service buldozer se bach jayegi.
- Panel me `🔔 Notification mode` aur `👁 Icon toggle` dono buttons hain — install ke furan baad icon hide karo.

---

## Kuch kaam nahi kar raha?

| Problem | Fix |
|---|---|
| Actions red cross | Run dobara chalao. Baar baar fail? `build-apk.yml` ki pehli line `on:` me `workflow_dispatch` hai ki nahi dekho |
| Build me `SDK 34 licence` error | `app/build.gradle` me `compileSdk 34` ko `33` karo |
| Panel "pair code expire" | Naya code banao (Step 12) |
| Camera fail | Camera permission aur `Battery` unrestricted |
| Gallery khali | `All files access` do, app dobara connect |
| 15 min baad offline | Render free instance so gaya — panel kholte hi phone wapas connect ho jata hai. Permanent ke liye `UptimeRobot` se har 10 min pe URL ping karo |
| Xiaomi par icon nahi hatta | Launcher reset karo |
| Panel pe "phone offline" jabki app chalu | Doosri app ne socket kha liya? Panel ka **Reload** dabao |
