# BAbueg AI — Android source project

BAbueg AI is a starter Android app for AI-assisted website coding. It includes:
- AI chat using an OpenAI-compatible Chat Completions endpoint
- HTML/CSS/JavaScript code editor
- Sends the current editor contents with the prompt
- Copy and share/export code
- Configurable endpoint, model, and API key

## Build an APK
This source project is not itself an APK. To build:
1. Install Android Studio on a computer.
2. Open this folder (`BAbuegAI_Android_Project`) in Android Studio.
3. Allow Gradle sync and install Android SDK Platform 35 if prompted.
4. Select Build > Build Bundle(s) / APK(s) > Build APK(s).
5. Android Studio will show the generated APK location, usually `app/build/outputs/apk/debug/app-debug.apk`.

## Connect the AI
Open the app > Settings. Enter:
- Endpoint: `https://api.openai.com/v1/chat/completions` (or your provider's compatible endpoint)
- Model: a model name supported by your provider/account
- API key: a key you are authorized to use

API usage may incur charges under the provider's terms. Do not share your key. This starter app stores the key in the app's private preferences; it is not a production-grade secret vault. For a public release, route requests through a secure backend rather than embedding user secrets in a client app.

## Notes
- Requires Android 6.0+ (API 23).
- Internet connection required for AI requests.
- The app uses the provider's Chat Completions-compatible JSON format.
- Review and test generated code before using it on a live website.


## Build APK automatically with GitHub Actions
A workflow is included at `.github/workflows/android-apk.yml`.
1. Create a GitHub repository and upload the contents of this project.
2. Push the files to the `main` branch, or open the repository's Actions tab.
3. Select **Build BAbueg AI APK** and choose **Run workflow** if needed.
4. When the workflow finishes, open its run and download the **BAbueg-AI-debug-APK** artifact.
5. Extract the artifact ZIP to get `app-debug.apk`.

The APK produced by this workflow is a debug build for testing, not a Play Store release. It is unsigned for Play Store distribution.
