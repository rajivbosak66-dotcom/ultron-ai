# ULTRON AI — Android App (Kotlin)

Proper Android app ka source code: voice sunna, "Hey Ultron",
Groq Cloud se Hinglish jawab, girl voice, aur voice se
WhatsApp / YouTube / Camera / Call / Google Search kholna.

## Chalane ke liye

1. Computer (Windows/Mac/Linux) par **Android Studio** install karo (free).
2. Android Studio → **New Project** → **Empty Views Activity** →
   naam `Ultron`, package `com.ultron.ai`, language **Kotlin**.
3. Is folder ki files project mein wahi jagah copy karo:
   - `app/src/main/java/com/ultron/ai/MainActivity.kt`
   - `app/src/main/res/layout/activity_main.xml`
   - `app/src/main/AndroidManifest.xml`
4. Android phone mein **Developer Options → USB Debugging** on karo,
   cable se computer se jodo, Android Studio mein **Run (▶)** dabao.
   App phone mein install ho jayegi.
5. App kholo, neeche apni **Groq API key** daal kar save karo
   (console.groq.com → API Keys → Create API Key), orb dabao aur bolo.

## APK banana (bina cable, kisi ko bhejna ho toh)

Android Studio → **Build → Build App Bundle(s) / APK(s) → Build APK(s)**.
APK file phone mein bhej kar install kar sakte ho
("unknown apps install" permission deni padegi).
Play Store par dalne ke liye Google Play Developer account lagega.

## Android par zyada control

iPhone ke muqable Android par zyada ho sakta hai: voice se apps kholna
is code mein hai. Aage **Accessibility Service** jodkar dusre apps ke
andar tap/type bhi karwa sakte hain — lekin us permission se app
tumhari screen par sab dekh sakti hai, isliye soch kar dena.
Bank/OTP wale kaam phir bhi nahi karne chahiye.

## API key

Key sirf phone mein save hoti hai. Key kisi ko chat mein mat bhejo.
