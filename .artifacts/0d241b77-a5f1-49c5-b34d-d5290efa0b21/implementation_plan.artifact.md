# Implementation Plan - Prepare User Profile Data for Admin

Update the `QuizzleUser` app to store and update user profile data in Firestore for future admin management.

## User Review Required

> [!IMPORTANT]
> The `Users` document will be created/updated using the Firebase Auth UID as the document ID. The fields stored will be `username`, `email`, `createdAt`, and `lastLogin`.

## Proposed Changes

### [QuizzleUser]

#### [MODIFY] [RegisterActivity.java](file:///C:/Users/HP/AndroidStudioProjects/QuizzleUser/app/src/main/java/com/example/quizzleuser/RegisterActivity.java)
- Update the user data map to include:
    - `createdAt`: `FieldValue.serverTimestamp()`
    - `lastLogin`: `FieldValue.serverTimestamp()`
- This ensures new users have both timestamps initialized.

#### [MODIFY] [LoginActivity.java](file:///C:/Users/HP/AndroidStudioProjects/QuizzleUser/app/src/main/java/com/example/quizzleuser/LoginActivity.java)
- On successful login, update the user's Firestore document:
    - `lastLogin`: `FieldValue.serverTimestamp()`
    - `email`: `mAuth.getCurrentUser().getEmail()`
- Use `SetOptions.merge()` to ensure `username` and `createdAt` are preserved and the document is created if it missing for some reason.

## Verification Plan

### Automated Tests
- Build the `QuizzleUser` project to ensure no compilation errors.

### Manual Verification
1. **New Registration**:
    - Register a new account.
    - Check Firestore `Users` collection for a document with the new UID.
    - Verify fields: `username`, `email`, `createdAt` (timestamp), `lastLogin` (timestamp).
2. **Existing User Login**:
    - Log in with an existing account.
    - Verify in Firestore that `lastLogin` is updated to a new timestamp.
    - Verify that `createdAt` (if it existed) and `username` remain unchanged.
3. **App Stability**:
    - Verify that the Home screen still displays the correct username.
    - Verify that the app does not crash for users missing these new fields.
