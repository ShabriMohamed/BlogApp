package uk.ac.wlv.blogapp.data.repository;

import android.app.Application;
import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

import uk.ac.wlv.blogapp.data.database.AppDatabase;
import uk.ac.wlv.blogapp.data.model.User;
import uk.ac.wlv.blogapp.data.model.UserEntity;
import uk.ac.wlv.blogapp.utils.NetworkUtils;
import uk.ac.wlv.blogapp.utils.PasswordUtils;
import uk.ac.wlv.blogapp.utils.SessionManager;

public class AuthRepository {
    private static final String TAG = "AuthRepository";

    private final Application application;
    private final FirebaseAuth firebaseAuth;
    private final FirebaseFirestore firestore;
    private final SessionManager sessionManager;
    private final AppDatabase database;
    private final MutableLiveData<FirebaseUser> userLiveData;
    private final MutableLiveData<Boolean> loggedOutLiveData;
    private final MutableLiveData<String> errorMessageLiveData;
    private final MutableLiveData<Boolean> loginSuccessLiveData;

    public AuthRepository(Application application) {
        this.application = application;
        firebaseAuth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();
        sessionManager = new SessionManager(application);
        database = AppDatabase.getInstance(application);
        userLiveData = new MutableLiveData<>();
        loggedOutLiveData = new MutableLiveData<>();
        errorMessageLiveData = new MutableLiveData<>();
        loginSuccessLiveData = new MutableLiveData<>();

        if (firebaseAuth.getCurrentUser() != null && NetworkUtils.isNetworkAvailable(application)) {
            userLiveData.postValue(firebaseAuth.getCurrentUser());
            loggedOutLiveData.postValue(false);
        }
    }

    public LiveData<FirebaseUser> getUserLiveData() {
        return userLiveData;
    }

    public LiveData<Boolean> getLoggedOutLiveData() {
        return loggedOutLiveData;
    }

    public LiveData<String> getErrorMessageLiveData() {
        return errorMessageLiveData;
    }

    public LiveData<Boolean> getLoginSuccessLiveData() {
        return loginSuccessLiveData;
    }

    public void register(String email, String password, String displayName) {
        if (!NetworkUtils.isNetworkAvailable(application)) {
            errorMessageLiveData.postValue("Registration requires an internet connection");
            return;
        }

        firebaseAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser firebaseUser = firebaseAuth.getCurrentUser();
                        if (firebaseUser != null) {
                            firebaseUser.updateProfile(
                                    new com.google.firebase.auth.UserProfileChangeRequest.Builder()
                                            .setDisplayName(displayName)
                                            .build()
                            ).addOnCompleteListener(updateTask -> {
                                if (updateTask.isSuccessful()) {
                                    User user = new User(firebaseUser.getUid(), email, displayName);
                                    saveUserToFirestore(user);

                                    // Store in local SQLite
                                    String passwordHash = PasswordUtils.hashPassword(password);
                                    UserEntity localUser = new UserEntity();
                                    localUser.setFirebaseUid(firebaseUser.getUid());
                                    localUser.setEmail(email);
                                    localUser.setPasswordHash(passwordHash);
                                    localUser.setDisplayName(displayName);

                                    new Thread(() -> database.userDao().insert(localUser)).start();

                                    sessionManager.createLoginSession(user);
                                    userLiveData.postValue(firebaseUser);
                                    loginSuccessLiveData.postValue(true);
                                } else {
                                    errorMessageLiveData.postValue("Failed to set display name");
                                }
                            });
                        }
                    } else {
                        String errorMessage = task.getException() != null ?
                                task.getException().getMessage() : "Registration failed";
                        errorMessageLiveData.postValue(errorMessage);
                        Log.e(TAG, "Registration failed: " + errorMessage);
                    }
                });
    }

    public void login(String email, String password) {
        if (NetworkUtils.isNetworkAvailable(application)) {
            // Online login with Firebase
            firebaseAuth.signInWithEmailAndPassword(email, password)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            FirebaseUser firebaseUser = firebaseAuth.getCurrentUser();
                            userLiveData.postValue(firebaseUser);
                            getUserFromFirestore(firebaseUser.getUid());

                            // Update local SQLite
                            new Thread(() -> {
                                UserEntity localUser = database.userDao().getUserByEmail(email);
                                String passwordHash = PasswordUtils.hashPassword(password);
                                if (localUser != null) {
                                    localUser.setPasswordHash(passwordHash);
                                    database.userDao().update(localUser);
                                } else {
                                    localUser = new UserEntity();
                                    localUser.setFirebaseUid(firebaseUser.getUid());
                                    localUser.setEmail(email);
                                    localUser.setPasswordHash(passwordHash);
                                    localUser.setDisplayName(firebaseUser.getDisplayName());
                                    database.userDao().insert(localUser);
                                }
                            }).start();

                            loginSuccessLiveData.postValue(true);
                        } else {
                            handleFirebaseError(task.getException());
                        }
                    });
        } else {
            // Offline login with SQLite
            new Thread(() -> {
                UserEntity localUser = database.userDao().getUserByEmail(email);
                if (localUser == null) {
                    errorMessageLiveData.postValue("No account found with this email. Please register online first.");
                    return;
                }

                if (PasswordUtils.checkPassword(password, localUser.getPasswordHash())) {
                    User user = new User();
                    user.setUserId(localUser.getFirebaseUid());
                    user.setEmail(localUser.getEmail());
                    user.setDisplayName(localUser.getDisplayName());
                    sessionManager.createLoginSession(user);
                    loginSuccessLiveData.postValue(true);
                    Log.d(TAG, "Offline login successful for " + email);
                } else {
                    errorMessageLiveData.postValue("Invalid password");
                }
            }).start();
        }
    }

    public void logOut() {
        firebaseAuth.signOut();
        loggedOutLiveData.postValue(true);
        sessionManager.logoutUser();
        userLiveData.postValue(null);
    }

    public void setErrorMessage(String message) {
        errorMessageLiveData.postValue(message);
    }

    private void saveUserToFirestore(User user) {
        Map<String, Object> userMap = new HashMap<>();
        userMap.put("userId", user.getUserId());
        userMap.put("email", user.getEmail());
        userMap.put("displayName", user.getDisplayName());
        userMap.put("lastLoginTimestamp", System.currentTimeMillis());

        firestore.collection("users")
                .document(user.getUserId())
                .set(userMap)
                .addOnSuccessListener(aVoid -> Log.d(TAG, "User saved to Firestore"))
                .addOnFailureListener(e -> Log.e(TAG, "Error saving user to Firestore", e));
    }

    private void getUserFromFirestore(String userId) {
        firestore.collection("users")
                .document(userId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    User user;
                    if (documentSnapshot.exists()) {
                        user = documentSnapshot.toObject(User.class);
                        user.setLastLoginTimestamp(System.currentTimeMillis());
                    } else {
                        FirebaseUser firebaseUser = firebaseAuth.getCurrentUser();
                        user = new User(firebaseUser.getUid(), firebaseUser.getEmail(),
                                firebaseUser.getDisplayName() != null ? firebaseUser.getDisplayName() : "User");
                    }
                    saveUserToFirestore(user);
                    sessionManager.createLoginSession(user);
                })
                .addOnFailureListener(e -> Log.e(TAG, "Error fetching user from Firestore", e));
    }

    private void handleFirebaseError(Exception exception) {
        String errorMessage;
        if (exception instanceof FirebaseAuthInvalidUserException) {
            errorMessage = "No account found with this email";
        } else if (exception instanceof FirebaseAuthInvalidCredentialsException) {
            errorMessage = "Invalid password";
        } else {
            errorMessage = exception != null ? exception.getMessage() : "Login failed";
        }
        errorMessageLiveData.postValue(errorMessage);
        Log.e(TAG, "Login failed: " + errorMessage);
    }

    public boolean isLoggedIn() {
        return sessionManager.isLoggedIn();
    }

    public User getCurrentUser() {
        return sessionManager.getUser();
    }
}
