package uk.ac.wlv.blogapp.viewmodel;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import com.google.firebase.auth.FirebaseUser;
import uk.ac.wlv.blogapp.data.model.User;
import uk.ac.wlv.blogapp.data.repository.AuthRepository;

public class AuthViewModel extends AndroidViewModel {
    private final AuthRepository repository;
    private final LiveData<FirebaseUser> userLiveData;
    private final LiveData<Boolean> loggedOutLiveData;
    private final LiveData<String> errorMessage;
    private final LiveData<Boolean> loginSuccessLiveData;

    public AuthViewModel(@NonNull Application application) {
        super(application);
        repository = new AuthRepository(application);
        userLiveData = repository.getUserLiveData();
        loggedOutLiveData = repository.getLoggedOutLiveData();
        errorMessage = repository.getErrorMessageLiveData();
        loginSuccessLiveData = repository.getLoginSuccessLiveData();
    }

    public void register(String email, String password, String displayName) {
        if (!validateInputs(email, password, displayName)) return;
        repository.register(email, password, displayName);
    }

    public void login(String email, String password) {
        if (!validateInputs(email, password, null)) return;
        repository.login(email, password);
    }

    public void logOut() {
        repository.logOut();
    }

    private boolean validateInputs(String email, String password, String displayName) {
        if (email == null || email.trim().isEmpty()) {
            repository.setErrorMessage("Email is required");
            return false;
        }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
            repository.setErrorMessage("Invalid email format");
            return false;
        }
        if (password == null || password.trim().isEmpty()) {
            repository.setErrorMessage("Password is required");
            return false;
        }
        if (password.length() < 6) {
            repository.setErrorMessage("Password must be at least 6 characters");
            return false;
        }
        if (displayName != null) { // Only for registration
            if (displayName.trim().isEmpty()) {
                repository.setErrorMessage("Display name is required");
                return false;
            }
            if (displayName.length() < 2) {
                repository.setErrorMessage("Display name must be at least 2 characters");
                return false;
            }
        }
        return true;
    }

    public LiveData<FirebaseUser> getUserLiveData() {
        return userLiveData;
    }

    public LiveData<Boolean> getLoggedOutLiveData() {
        return loggedOutLiveData;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public LiveData<Boolean> getLoginSuccessLiveData() {
        return loginSuccessLiveData;
    }

    public boolean isLoggedIn() {
        return repository.isLoggedIn();
    }

    public User getCurrentUser() {
        return repository.getCurrentUser();
    }
}
