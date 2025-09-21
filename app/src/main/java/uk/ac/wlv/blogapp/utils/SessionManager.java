package uk.ac.wlv.blogapp.utils;

import android.content.Context;
import android.content.SharedPreferences;

import uk.ac.wlv.blogapp.data.model.User;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class SessionManager {
    private static final String PREF_NAME = "BlogAppSession";
    private static final String KEY_IS_LOGGED_IN = "isLoggedIn";
    private static final String KEY_USER_ID = "userId";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_DISPLAY_NAME = "displayName";
    private static final String KEY_LAST_SYNC = "lastSync";

    private SharedPreferences pref;
    private SharedPreferences.Editor editor;
    private Context context;

    public SessionManager(Context context) {
        this.context = context;
        pref = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        editor = pref.edit();
    }

    public void createLoginSession(User user) {
        editor.putBoolean(KEY_IS_LOGGED_IN, true);
        editor.putString(KEY_USER_ID, user.getUserId());
        editor.putString(KEY_EMAIL, user.getEmail());
        editor.putString(KEY_DISPLAY_NAME, user.getDisplayName());
        editor.apply();
    }

    public void updateUserFromFirebase() {
        FirebaseUser firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
        if (firebaseUser != null) {
            editor.putString(KEY_USER_ID, firebaseUser.getUid());
            editor.putString(KEY_EMAIL, firebaseUser.getEmail());
            editor.putString(KEY_DISPLAY_NAME, firebaseUser.getDisplayName());
            editor.apply();
        }
    }

    public User getUser() {
        if (!isLoggedIn()) {
            return null;
        }

        String userId = pref.getString(KEY_USER_ID, null);
        String email = pref.getString(KEY_EMAIL, null);
        String displayName = pref.getString(KEY_DISPLAY_NAME, null);

        User user = new User(userId, email, displayName);
        return user;
    }

    public boolean isLoggedIn() {
        return pref.getBoolean(KEY_IS_LOGGED_IN, false);
    }

    public void logoutUser() {
        editor.clear();
        editor.apply();
    }

    public void setLastSyncTime(long time) {
        editor.putLong(KEY_LAST_SYNC, time);
        editor.apply();
    }

    public long getLastSyncTime() {
        return pref.getLong(KEY_LAST_SYNC, 0);
    }
}