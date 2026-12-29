# FitSaathi — Daily Health, Calorie & Protein Tracker (Web PWA + Android)

Hinglish daily health tracker jo **Samsung Health Watch steps**, **Voice Command**, aur **Meal Photo** se calories aur protein track karta hai.

## Pre-configured Profile
- **Age:** 42 years (Profile me editable)
- **Height:** 5 ft 10.5 in (`179.1 cm`)
- **Current Weight:** `92.0 kg`
- **Target Weight:** `85.0 kg` (`7 kg` goal)
- **Diet:** Eggetarian (Veg + Eggs; occasional Non-Veg tag)
- **Daily Targets (Light Active, Mifflin-St Jeor):**
  - BMR: `1,834 kcal/day`
  - Maintenance (TDEE): `2,522 kcal/day`
  - Healthy Weight-Loss Target: `1,972 kcal/day` (`-550 kcal/day`, ~0.5 kg/week, ~14 weeks)
  - Protein Target: `136 g/day` (`1.6 g/kg` target weight)
  - Carbs: `234 g` | Healthy Fat: `55 g` | Water: `3.2 L`
  - BMI Trend: `28.7 → 26.5`

## Folder Structure
```
swasthya-tracker/
├── web/      # Progressive Web App (HTML/CSS/JS, offline Service Worker, CSV sync, Web Speech API)
└── android/  # Native Android App (Kotlin, Jetpack Compose, Material 3, SQLite, Health Connect)
```

## 1. Web App / PWA Kaise Chalayein
```bash
cd web
python3 -m http.server 8080
```
Browser me `http://localhost:8080` kholein. Phone par Chrome menu &rarr; **Add to Home screen** se app ki tarah install ho jayega.
- **Samsung Health Sync (Web):** Samsung Health &rarr; Settings &rarr; *Download personal data* &rarr; pedometer CSV file app me upload karein.
- **Voice Logging:** Mic dabakar bolein `"2 boiled egg aur 1 plate poha"` ya type karke Calculate karein.
- **Photo Logging:** Camera/Gallery photo upload karein. Real-time AI vision ke liye Profile tab me optional Gemini API Key daalein; bina key ke instant Eggetarian presets milte hain.

## 2. Android App (Samsung Health Auto-Sync via Health Connect)
Android Studio me `android/` folder open karein ya CLI se build karein:
```bash
cd android
gradle assembleDebug
```
APK location: `android/app/build/outputs/apk/debug/app-debug.apk`

### Phone par Samsung Watch Connect Karna
1. Phone me **Samsung Health** &rarr; Settings &rarr; **Health Connect** ON karein.
2. FitSaathi app kholein aur **Sync Watch** dabayein.
3. Steps, Active Calories aur Distance ki **READ** permission Allow karein.
