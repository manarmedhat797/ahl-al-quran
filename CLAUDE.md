# أهل القرآن: rules for the AI

- App for the teacher, Dr Ahmed and Manar to prepare surahs (تحضير السورة). Not a kids' app. Business: `docs/business.md`.
- Same backend (`MagdyBugStore/ruyati-games-backend`, tenant `ahl-al-quran`) and dashboard (`MagdyBugStore/ruyati-games-dashboard`, app picker in the menu) as عالم عمو أحمد. Backend changes go there; push backend first, then dashboard, then this repo.
- Work on `main`. Every push to `main` builds and publishes the APK.
- **Commit message = the update notes users read.** Write it in plain Arabic for the end user, about what they will notice. Technical-only change: "تحسينات تقنية في التطبيق". Never module/library names.
- Signing: secrets `KEYSTORE_B64`, `KEYSTORE_PASSWORD` (alias `ahlalquran`). Never commit a keystore, never make a new one: Android refuses updates signed with another key. Never change `applicationId` (`com.ahlalquran.app`).
- Backend publishing: secret `RELEASE_KEY` (publishes only this tenant, `POST /api/v1/app-releases/publish`). The backend admin key is not used here.
- Update module: `app/src/main/java/com/ahlalquran/app/update/` (same as the kids' app).
- The owner is not technical: ask only business questions, in plain Arabic.
