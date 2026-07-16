# Shake Volume

Phone shake karo → media volume turant ek step badh jayega, aur Android ka
apna system volume slider bhi automatically screen par dikhega. Poora self-contained
native Android app hai — koi server ki zaroorat nahi, sab kuch app ke andar hi hota hai.

## Kaise kaam karta hai
- `ShakeService.kt` ek foreground service hai jo accelerometer sunta hai
- Shake detect hote hi `AudioManager.adjustStreamVolume(..., FLAG_SHOW_UI)` call hota hai
- Yeh direct Android ka STREAM_MUSIC volume badhata hai aur system slider khud dikhata hai
- App band/minimize karne par bhi service chalti rehti hai (jab tak "Stop" na dabao)

## GitHub par APK build karna (Android Studio ki zaroorat nahi)
1. Is poore folder ko apne GitHub repo mein push karo:
   ```bash
   cd VolumeShaker
   git init
   git add .
   git commit -m "Shake volume app"
   git branch -M main
   git remote add origin <tumhari-repo-url>
   git push -u origin main
   ```
2. GitHub par repo kholo → **Actions** tab → "Build Volume Shaker APK" workflow apne aap chalega
   (ya "Run workflow" button se manually trigger karo)
3. Workflow complete hone ke baad, us run ke andar **Artifacts** section mein
   `volume-shaker-debug-apk` milega — download karo
4. APK ko phone mein transfer karke install karo (Unknown Sources allow karna padega)

## Settings jo tune kar sakti ho (`ShakeService.kt` mein)
- `shakeThreshold` — kitna tez shake karna padega (zyada number = tez shake chahiye)
- `debounceMillis` — ek shake ke baad next shake tak kitna gap chahiye

## Permissions
- Notification (Android 13+) — foreground service ke liye chhota persistent notification zaroori hai
- Pehli baar app khulte hi "Shake Control Shuru Karo" dabaogi to permission maangega
