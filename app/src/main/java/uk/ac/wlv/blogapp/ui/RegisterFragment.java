package uk.ac.wlv.blogapp.ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import uk.ac.wlv.blogapp.R;
import uk.ac.wlv.blogapp.viewmodel.AuthViewModel;

public class RegisterFragment extends Fragment {
    private AuthViewModel viewModel;
    private TextInputEditText etDisplayName, etEmail, etPassword;
    private TextInputLayout tilDisplayName, tilEmail, tilPassword;
    private MaterialButton btnRegister;
    private View cardView;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_register, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(requireActivity()).get(AuthViewModel.class);

        cardView = view.findViewById(R.id.cardView);
        etDisplayName = view.findViewById(R.id.etDisplayName);
        etEmail = view.findViewById(R.id.etEmail);
        etPassword = view.findViewById(R.id.etPassword);
        tilDisplayName = view.findViewById(R.id.tilDisplayName);
        tilEmail = view.findViewById(R.id.tilEmail);
        tilPassword = view.findViewById(R.id.tilPassword);
        btnRegister = view.findViewById(R.id.btnRegister);

        Animation fadeIn = AnimationUtils.loadAnimation(getContext(), R.anim.fade_in);
        cardView.startAnimation(fadeIn);

        etDisplayName.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s.length() < 2) {
                    tilDisplayName.setError("Display name must be at least 2 characters");
                } else {
                    tilDisplayName.setError(null);
                }
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });

        etEmail.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (!android.util.Patterns.EMAIL_ADDRESS.matcher(s).matches()) {
                    tilEmail.setError("Invalid email format");
                } else {
                    tilEmail.setError(null);
                }
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });

        etPassword.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s.length() < 6) {
                    tilPassword.setError("Password must be at least 6 characters");
                } else {
                    tilPassword.setError(null);
                }
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });

        btnRegister.setOnClickListener(v -> {
            Animation scale = AnimationUtils.loadAnimation(getContext(), R.anim.scale);
            v.startAnimation(scale);
            String displayName = etDisplayName.getText().toString().trim();
            String email = etEmail.getText().toString().trim();
            String password = etPassword.getText().toString().trim();
            if (tilDisplayName.getError() == null && tilEmail.getError() == null && tilPassword.getError() == null) {
                view.findViewById(R.id.progressBar).setVisibility(View.VISIBLE);
                viewModel.register(email, password, displayName);
            }
        });

        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), errorMessage -> {
            if (errorMessage != null && !errorMessage.isEmpty()) {
                Snackbar.make(view, errorMessage, Snackbar.LENGTH_LONG).show();
                view.findViewById(R.id.progressBar).setVisibility(View.GONE);
                Animation shake = AnimationUtils.loadAnimation(getContext(), R.anim.shake);
                cardView.startAnimation(shake);
            }
        });

        viewModel.getLoginSuccessLiveData().observe(getViewLifecycleOwner(), success -> {
            if (success != null && success) {
                view.findViewById(R.id.progressBar).setVisibility(View.GONE);
                Snackbar.make(view, "Registration successful", Snackbar.LENGTH_SHORT).show();
            }
        });
    }
}