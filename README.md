# MiniProject2 - ReviewHub (Food Reviews)

## Setup
1. **Firebase app:** In the Firebase Console (same project as FireBaseApp is fine), Project settings -> Add app -> Android,
   package name `com.example.miniproject2`. Download `google-services.json` into the `app/` folder.
2. **Authentication:** Enable Email/Password. Add 3 users under Authentication -> Users. Copy each user's UID.
3. **Firestore profiles:** Create a collection `users`. For each account, add a document whose **Document ID = that user's UID** with fields:

   | field | type | example |
   |---|---|---|
   | name | string | Audrey |
   | email | string | audrey@test.com |
   | photo | string | profile1  (profile1 / profile2 / profile3) |
   | favoriteCuisine | string | Japanese |

   `photo` is the name of an image in `app/src/main/res/drawable`. The 3 included ones are colored placeholders;
   to use real photos, delete `profile1.xml` and add `profile1.jpg` (same name, lowercase, no spaces).
4. **Rules:** Copy `firestore.rules` into Firestore Database -> Rules and Publish.
5. **Gemini:** Replace `YOUR_API_KEY` in `ReviewActivity.java`.
6. Log in with each account and create at least 2 reviews each (6 total).

## Emulator camera
AVD Manager -> Edit device -> Advanced -> Back camera: VirtualScene or Webcam0.
