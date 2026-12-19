# Creator Growth AI – Legal, Privacy & Google Cloud YouTube API Guide

## 1. Privacy Policy Summary
- **Data Collected**: Google Account display name, email, and user-authored workspace data (saved video plans, AI history, content calendar items, saved thumbnail metadata, notifications, and settings).
- **Tenant Isolation**: Every user document is stored under `/users/{userId}` and strictly enforced by server-side Firebase Firestore security rules. No user can read or modify another user's private records.
- **YouTube API Data**: Accessed only after explicit, separate OAuth 2.0 user consent requesting read-only scopes:
  - `https://www.googleapis.com/auth/youtube.readonly`
  - `https://www.googleapis.com/auth/yt-analytics.readonly`
- **No External AI Training**: User YouTube analytics and channel metadata are never used to train external AI models.
- **User Control & Deletion**: Users can disconnect and revoke YouTube OAuth tokens or permanently delete their account and all Firestore + Room offline data anytime from **Settings**.
- **Children's Privacy**: Creator Growth AI is built for adult content creators and channel managers. Channels or videos marked `madeForKids` are respected transparently.

## 2. Terms of Service & YouTube Compliance
- Creator Growth AI is an organic creator productivity and analytics application.
- It strictly prohibits subscriber-selling, sub-for-sub exchanges, view bots, automated clicking, or fake engagement.
- AI SEO and growth recommendations never guarantee search rankings, viral views, or revenue.
- **Monetization Disclaimer**: Final eligibility and approval for the YouTube Partner Program (YPP) are determined solely by YouTube inside **YouTube Studio > Earn**.

## 3. Google Cloud & YouTube OAuth 2.0 Production Setup
1. In Google Cloud Console, select your linked Firebase project (`gen-lang-client-0161657016`).
2. Enable **YouTube Data API v3** and **YouTube Analytics API**.
3. Configure the **OAuth Consent Screen** (External) and add scopes `youtube.readonly` and `yt-analytics.readonly`.
4. Add your release keystore SHA-1/SHA-256 fingerprints to your Android OAuth 2.0 client ID for package `com.aistudio.creatorgrowth.mkrxqz`.
5. Submit the OAuth consent screen for Google verification before launching publicly on Google Play.
