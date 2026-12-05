# Syllabiz

Syllabiz is an Android career-planning app that helps students answer three questions when they find a job they like: What skills does it require? What should I learn next? How can I prepare for the interview?

Built as a Diploma in Information Technology project at Taylor’s College.

## What you can do

- **Build your profile.** Add your education, skills, certificates, career interests, and profile photo.
- **Find jobs.** Search for a target role and compare the skills listed for a job with the skills in your profile.
- **Save jobs.** Bookmark a listing and revisit it after restarting the app and signing in with the same account.
- **Follow a learning roadmap.** Generate a roadmap for a selected job and mark sections complete as you learn.
- **Practise interviews.** Answer questions tailored to a selected job, receive feedback, and review your interview history.

## Example walkthrough

1. Sign in and add a skill such as Java to your profile.
2. Search for a role such as Software Engineer and open a listing.
3. Tap **Save Job** to keep it in **Saved Jobs**.
4. Tap **Roadmap** to explore what to learn for that role, or **Interview** to practise answering questions about it.

## Technology

| Component | Technology |
| --- | --- |
| Android app | Java, Android XML layouts, Gradle |
| Accounts, profile photos, and saved data | Appwrite Auth, Storage, and TablesDB |
| Job listings | Headcount API |
| Learning roadmaps and interview practice | Gemini through Firebase AI Logic |

## Run locally

1. Clone the repository and open the project folder in Android Studio.
2. In the project’s root `local.properties` file, keep the existing `sdk.dir` entry and add your own Headcount API key on a new line:

   ```properties
   HEADCOUNT_API_KEY=your_key_here
