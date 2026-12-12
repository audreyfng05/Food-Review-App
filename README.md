# Food Review App

This project was for COMP433. This Android app lets users photograph a food item, use AI to fill in its details, and write and share reviews. First, the user logs in, takes a photo of the food, and then the app:

* Sends the photo to a multimodal LLM (Gemini) to fill in the food's title and secondary detail
* Lets the user correct the details, write a review, and pick a 1–5 star rating
* Polishes the review's wording with AI, adjusting the tone to match the rating
* Saves the review to Cloud Firestore so all logged-in users can see it
* Shows each user's profile and a newest-first review list with a "My Reviews Only" filter

# Demo

https://github.com/user-attachments/assets/b8342a52-0e2f-463a-a62c-f463e97e229f


## How to Run

### Prerequisites

* [Android Studio](https://developer.android.com/studio) (latest stable version)
* A [Firebase](https://console.firebase.google.com/) project with Authentication (Email/Password) and Cloud Firestore enabled
* A [Gemini API key](https://aistudio.google.com/app/apikey)
* An Android device with a camera, or an Android emulator with camera support

### Setup

1. Clone the repository:

```
git clone https://github.com/audreyfng05/AI-Review-App.git
```

2. Open Android Studio and select File → Open, then choose the `AI-Review-App` folder.
3. In the Firebase Console, register an Android app with this project's package name. Download `google-services.json` and place it in the `app/` folder.
4. Add your Gemini API key to `local.properties`:

```
GEMINI_API_KEY=your_api_key_here
```

5. In Firebase Authentication, create test accounts with email and password. In Firestore, add a `users` document for each account, using the account's UID as the document ID, with fields `name`, `email`, `photo`, and `bio`.
6. Copy the Firestore Security Rules from `firestore.rules` into the Firebase Console.
7. Wait for Gradle to sync. Android Studio downloads any required dependencies automatically.

### Run on a Physical Device (Recommended)

1. Enable Developer Options and USB Debugging on your phone.
2. Connect the phone to your computer via USB.
3. Select your device from the device dropdown and click Run ▶.

### Run on an Emulator

1. Create a virtual device in Device Manager.
2. Under Show Advanced Settings, set the back camera to Emulated or Webcam0.
3. Click Run ▶.

## Usage

1. Log in with one of your test accounts.
2. On the Home screen, view your profile and browse reviews. Check My Reviews Only to see only your own reviews.
3. Tap Add Review, then Take Photo to capture an item.
4. Tap Analyze Photo to fill in the item details automatically. Edit them if needed.
5. Write your review, select a star rating, and optionally tap Polish to improve the wording.
6. Tap Save Review to post it. Tap any review on the Home screen to see its full details.
>>>>>>> c722d2b8df02c2e1144e14f8c42b81511a6a3bf9
