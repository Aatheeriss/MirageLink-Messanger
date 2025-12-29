package denys.sazonenko.miragelinkmessager.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import denys.sazonenko.miragelinkmessager.R;
import denys.sazonenko.miragelinkmessager.data.repo.AuthRepository;
import denys.sazonenko.miragelinkmessager.data.supabase.SupabaseServiceFactory;
import denys.sazonenko.miragelinkmessager.data.supabase.TokenStorage;
import denys.sazonenko.miragelinkmessager.data.supabase.api.AuthApi;
import retrofit2.Retrofit;

public class LoginActivity extends AppCompatActivity {

    private EditText editTextEmail;
    private EditText editTextPassword;
    private Button buttonLogin;

    private AuthRepository authRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        editTextEmail = findViewById(R.id.editTextEmail);
        editTextPassword = findViewById(R.id.editTextPassword);
        buttonLogin = findViewById(R.id.buttonLogin);

        // 🔌 Supabase init
        TokenStorage tokenStorage = new TokenStorage(this);
        Retrofit retrofit = SupabaseServiceFactory.createRetrofit(tokenStorage);
        AuthApi authApi = retrofit.create(AuthApi.class);
        authRepository = new AuthRepository(authApi, tokenStorage);

        buttonLogin.setOnClickListener(v -> {
            String email = editTextEmail.getText().toString().trim();
            String password = editTextPassword.getText().toString().trim();

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please enter email and password", Toast.LENGTH_SHORT).show();
                return;
            }

            buttonLogin.setEnabled(false);

            authRepository.login(email, password, new AuthRepository.CallbackResult() {
                @Override
                public void onSuccess(String userId) { // Corrected method signature
                    runOnUiThread(() -> {
                        Toast.makeText(LoginActivity.this, "Login successful", Toast.LENGTH_SHORT).show();
                        startActivity(new Intent(LoginActivity.this, UsersActivity.class));
                        finish();
                    });
                }

                @Override
                public void onError(String message) {
                    runOnUiThread(() -> {
                        buttonLogin.setEnabled(true);
                        Toast.makeText(LoginActivity.this, message, Toast.LENGTH_LONG).show();
                    });
                }
            });
        });
    }
}