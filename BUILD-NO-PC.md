# Build without a PC — quick notes

`STEP-BY-STEP.md` me poora raasta hai. Yahan sirf wahi cheezein hain jo zyada log galat karte hain.

## Kya chahiye

- Ek GitHub account (public repo — private par Actions free nahi).
- Ek free Node host (Render) — phone hi kaafi hai.
- APK jis phone pe chalana hai us tak pahunchane ka rasta (WhatsApp/Send app/Drive).

## Kya nahi chahiye

- Android Studio, JDK, gradle — sab GitHub ke runner pe hai.
- Port forwarding, router login — dono taraf outbound hai.

## Build kahan hota hai

``.github/workflows/main.yml`` me `workflow_dispatch` hai. Repo ke **Actions** tab se **Run workflow** dabao. Pehla run dependency download par fail ho sakta hai — dobara chala do, second run pakka banta hai.

## File sign kaisi hai

`assembleDebug` debug keystore se sign karta hai. Install chalta hai, Play Store ke liye `release` build + apna keystore chahiye.

## Host par kya chalta hai

`server/` folder — `npm install` + `node index.js`. Ye ek relay hai: phone aur panel dono isme outbound connect karte hain, koi traffic phone tak pahunchana nahi padta.
