# JARVIS Android Assistant

An Android voice assistant starter project for a phone (including 6 GB RAM devices).
It uses Android SpeechRecognizer and TextToSpeech, with Gemini accessed through a
Cloudflare Worker so the Gemini API key is not embedded in the APK.

## Features
- Tap-to-speak voice input (English India recognition service)
- Spoken replies using Android TextToSpeech
- English/Hinglish answer mode
- Time/date and simple website commands
- Gemini AI answers through a secure server-side proxy
- GitHub Actions debug APK build

## 1. Create the GitHub repository
Create a repository named `JARVIS-ANDROID`, then upload the complete contents
of this folder to the repository root. Keep the `.github/workflows/android.yml`
path exactly as shown.

## 2. Deploy the Gemini backend (Cloudflare Workers)
1. Create an account at https://dash.cloudflare.com/ and open Workers & Pages.
2. Create a Worker named `jarvis-gemini-backend`.
3. Paste the contents of `backend/worker.js` into the Worker editor and deploy.
4. In the Worker settings, open Variables and Secrets.
5. Add a secret named `GEMINI_API_KEY` with your key from https://aistudio.google.com/apikey.
6. Add a second secret named `JARVIS_ACCESS_TOKEN`. Make a long random token (at least 20 characters); use a password manager or a trusted random generator. Do not reuse your Google password.
7. Save/deploy the Worker again if the dashboard requests it.
8. Copy the Worker HTTPS URL, for example `https://jarvis-gemini-backend.<your-subdomain>.workers.dev`.
9. In the JARVIS app, paste the Worker URL and the same `JARVIS_ACCESS_TOKEN`, then tap SAVE AI CONNECTION.

Never put the Gemini key in GitHub source code, Android code, screenshots, or chat.
The Worker URL is not a secret, but do not publish your API key.

## 3. Build the APK
1. Commit the files to the `main` branch.
2. Open the repository's Actions tab.
3. Select `Build JARVIS Android APK` and run it, or wait for the push build.
4. Open the successful run and download `JARVIS-debug-APK` under Artifacts.
5. Extract the ZIP and install `app-debug.apk` on your Android phone.
6. Android may ask you to allow installation from the browser or file manager you used.

This is a debug APK for personal testing, not a Play Store release.

## 4. Connect JARVIS to Gemini
1. Open JARVIS and grant microphone permission.
2. Paste the deployed Worker HTTPS URL in the connection box.
3. Tap `SAVE AI CONNECTION`.
4. Tap the microphone and ask a question.

## 5. Build locally (optional)
Requires JDK 17 and Gradle 8.9:
`gradle assembleDebug`

## Notes and limitations
- Voice recognition depends on the speech recognition service installed on the phone and may require internet.
- AI answers require internet and a deployed Worker.
- The app does not run a permanent background wake-word listener. Activation is by tapping the button.
- The app opens supported websites through Android intents; it does not silently control every phone feature.
- The Worker checks a separate `JARVIS_ACCESS_TOKEN` secret. Keep this token private and do not share it. The token is stored in the app's private preferences, but anyone with access to an unlocked phone may use the assistant.
- The shared-token check is a basic personal-project safeguard, not full user authentication or rate limiting. Do not publish the Worker URL/token or share the Worker publicly; add Cloudflare rate limiting before wider use.
- Review Gemini API pricing, quotas, and terms in Google AI Studio before use.
