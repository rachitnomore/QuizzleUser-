# User Profile Data Preparation Walkthrough

I have updated the **QuizzleUser** app to store and maintain essential user profile information in Firestore. This data will be used later for the Admin User Management feature.

## Changes Implemented

### 1. New User Registration
In [RegisterActivity.java](file:///C:/Users/HP/AndroidStudioProjects/QuizzleUser/app/src/main/java/com/example/quizzleuser/RegisterActivity.java), I updated the account creation logic to initialize the following fields using Firebase server timestamps:
- `username`: Captured from the registration form.
- `email`: Captured from the registration form.
- `createdAt`: Set once during initial account creation.
- `lastLogin`: Set during account creation.

### 2. Login Synchronization
In [LoginActivity.java](file:///C:/Users/HP/AndroidStudioProjects/QuizzleUser/app/src/main/java/com/example/quizzleuser/LoginActivity.java), I added a method `updateUserLastLogin()` that executes upon every successful sign-in. This method:
- Updates the `lastLogin` field with a fresh server timestamp.
- Ensures the `email` field is synchronized with the authenticated user's email.
- Uses `SetOptions.merge()` to safely update existing documents without overwriting other user data like `username` or `createdAt`.

## Firestore Document Structure
The data is stored in the `Users` collection using the Firebase Authentication UID as the document ID:

```json
Users / {UID}
{
  "username": "User's Name",
  "email": "user@example.com",
  "createdAt": timestamp (server-side),
  "lastLogin": timestamp (server-side)
}
```

## Verification Summary

- **New Users**: Will have all four fields populated immediately upon registration.
- **Existing Users**: Their documents will be updated with `lastLogin` and `email` on their next successful login, while keeping their existing `username` intact.
- **Security**: No sensitive data (passwords) is stored in Firestore.
- **Reliability**: Server timestamps are used to ensure consistency across different time zones and device clocks.

> [!NOTE]
> This completes **Step 1**. The QuizzleUser app is now generating the data required for the upcoming Admin User Management module.
