package denys.sazonenko.miragelinkmessager.ui;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import denys.sazonenko.miragelinkmessager.R;
import denys.sazonenko.miragelinkmessager.data.repo.AuthRepository;
import denys.sazonenko.miragelinkmessager.data.repo.ProfileRepository;
import denys.sazonenko.miragelinkmessager.data.supabase.SupabaseServiceFactory;
import denys.sazonenko.miragelinkmessager.data.supabase.TokenStorage;
import denys.sazonenko.miragelinkmessager.data.supabase.api.AuthApi;
import denys.sazonenko.miragelinkmessager.data.supabase.api.ProfilesApi;
import denys.sazonenko.miragelinkmessager.data.supabase.api.StorageApi;
import retrofit2.Retrofit;

public class RegisterActivity extends AppCompatActivity {

    private static final String TAG = "RegisterActivity";
    private static final long DEBOUNCE_DELAY = 500;

    private EditText editTextEmail;
    private EditText editTextUsername;
    private EditText editTextPassword;
    private EditText editTextConfirmPassword;
    private Button buttonRegister;

    private AuthRepository authRepository;
    private ProfileRepository profileRepository;

    private Handler handler = new Handler();
    private Runnable usernameCheckRunnable;
    private boolean isUsernameAvailable = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        editTextEmail = findViewById(R.id.editTextEmail);
        editTextUsername = findViewById(R.id.editTextUsername);
        editTextPassword = findViewById(R.id.editTextPassword);
        editTextConfirmPassword = findViewById(R.id.editTextConfirmPassword);
        buttonRegister = findViewById(R.id.buttonRegister);

        TokenStorage tokenStorage = new TokenStorage(this);
        Retrofit retrofit = SupabaseServiceFactory.createRetrofit(tokenStorage);
        AuthApi authApi = retrofit.create(AuthApi.class);
        ProfilesApi profilesApi = retrofit.create(ProfilesApi.class);
        StorageApi storageApi = retrofit.create(StorageApi.class);

        authRepository = new AuthRepository(authApi, tokenStorage);
        profileRepository = new ProfileRepository(profilesApi, storageApi, null);

        setupUsernameTextWatcher();

        buttonRegister.setOnClickListener(v -> {
            String email = editTextEmail.getText().toString().trim();
            String username = editTextUsername.getText().toString().trim();
            String password = editTextPassword.getText().toString().trim();
            String confirmPassword = editTextConfirmPassword.getText().toString().trim();

            if (email.isEmpty() || username.isEmpty() || password.isEmpty() || confirmPassword.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!password.equals(confirmPassword)) {
                Toast.makeText(this, "Passwords do not match", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!isUsernameAvailable) {
                Toast.makeText(this, "Please choose an available username", Toast.LENGTH_SHORT).show();
                return;
            }

            buttonRegister.setEnabled(false);

            authRepository.register(email, password, new AuthRepository.CallbackResult() {
                @Override
                public void onSuccess(String userId) {
                    // Update ProfileRepository with the actual userId after successful auth
                    profileRepository = new ProfileRepository(profilesApi, storageApi, userId);

                    // Update the profile with the username
                    profileRepository.updateProfile(userId, username, null, new ProfileRepository.UpdateProfileCallback() {
                        @Override
                        public void onSuccess() {
                            runOnUiThread(() -> {
                                Toast.makeText(RegisterActivity.this, "Registration successful!", Toast.LENGTH_SHORT).show();
                                startActivity(new Intent(RegisterActivity.this, UsersActivity.class));
                                finish();
                            });
                        }

                        @Override
                        public void onError(String message) {
                            runOnUiThread(() -> {
                                Log.e(TAG, "Profile update failed after registration: " + message);
                                Toast.makeText(RegisterActivity.this, "Registration successful, but profile update failed: " + message, Toast.LENGTH_LONG).show();
                                startActivity(new Intent(RegisterActivity.this, UsersActivity.class));
                                finish();
                            });
                        }
                    });
                }

                @Override
                public void onError(String message) {
                    runOnUiThread(() -> {
                        buttonRegister.setEnabled(true);
                        Toast.makeText(RegisterActivity.this, "Registration failed: " + message, Toast.LENGTH_LONG).show();
                    });
                }
            });
        });
    }

    private void setupUsernameTextWatcher() {
        editTextUsername.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                // Not used
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                editTextUsername.setError(null);
                buttonRegister.setEnabled(false);
                isUsernameAvailable = false;

                if (usernameCheckRunnable != null) {
                    handler.removeCallbacks(usernameCheckRunnable);
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
                String username = s.toString().trim();
                if (username.length() < 3) {
                    editTextUsername.setError("Username too short (min 3 characters)");
                    return;
                }

                usernameCheckRunnable = () -> checkUsername(username);
                handler.postDelayed(usernameCheckRunnable, DEBOUNCE_DELAY);
            }
        });
    }

    private void checkUsername(String username) {
        profileRepository.checkUsernameAvailability(username, new ProfileRepository.UsernameCheckCallback() {
            @Override
            public void onResult(boolean exists) {
                runOnUiThread(() -> {
                    if (exists) {
                        editTextUsername.setError("Username already exists");
                        isUsernameAvailable = false;
                        buttonRegister.setEnabled(false);
                    } else {
                        editTextUsername.setError(null);
                        isUsernameAvailable = true;
                        updateRegisterButtonState();
                    }
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    Log.e(TAG, "Error checking username availability: " + message);
                    editTextUsername.setError("Error checking username: " + message);
                    isUsernameAvailable = false;
                    buttonRegister.setEnabled(false);
                });
            }
        });
    }

    private void updateRegisterButtonState() {
        boolean emailValid = !editTextEmail.getText().toString().trim().isEmpty();
        boolean usernameValid = !editTextUsername.getText().toString().trim().isEmpty() && isUsernameAvailable;
        boolean passwordValid = !editTextPassword.getText().toString().trim().isEmpty() &&
                                editTextPassword.getText().toString().trim().equals(editTextConfirmPassword.getText().toString().trim());

        buttonRegister.setEnabled(emailValid && usernameValid && passwordValid);
    }
}