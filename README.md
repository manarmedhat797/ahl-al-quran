# أهل القرآن (Android, Kotlin + Jetpack Compose)

تطبيق تحضير السور للمعلم ود. أحمد ومنار.

- Same backend and dashboard as عالم عمو أحمد (`https://ruyati.zad-shipping.com`), tenant `ahl-al-quran`.
- Accounts are made in the dashboard (`/admin`, menu التطبيق → أهل القرآن, page الحسابات).
- Every push to `main` builds a signed APK (`.github/workflows/release.yml`): GitHub Release + update message in the app.
- **The update message shows the commit message**: write it for the user, in plain Arabic ("تحسينات تقنية في التطبيق", not "refactor module").

Download (always the newest):
- https://github.com/manarmedhat797/ahl-al-quran/releases/latest/download/ahl-al-quran.apk
- https://ruyati.zad-shipping.com/api/v1/app-releases/latest/download?tenant=ahl-al-quran
