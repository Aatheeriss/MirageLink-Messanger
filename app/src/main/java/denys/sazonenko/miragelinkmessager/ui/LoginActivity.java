package denys.sazonenko.miragelinkmessager.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.browser.customtabs.CustomTabsIntent;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;

import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HashMap;
import java.util.Map;

import denys.sazonenko.miragelinkmessager.BuildConfig;
import denys.sazonenko.miragelinkmessager.R;
import denys.sazonenko.miragelinkmessager.data.repo.AuthRepository;
import denys.sazonenko.miragelinkmessager.data.supabase.SupabaseServiceFactory;
import denys.sazonenko.miragelinkmessager.data.supabase.TokenStorage;
import denys.sazonenko.miragelinkmessager.data.supabase.api.AuthApi;
import denys.sazonenko.miragelinkmessager.data.supabase.dto.AuthModels;
import retrofit2.Retrofit;

public class LoginActivity extends AppCompatActivity {

    private static final String TAG = "LoginActivity";
    private EditText editTextEmail;
    private EditText editTextPassword;
    private Button buttonLogin;
    private TextView textViewRegister;
    private Button buttonSignInWithGoogle;

    private AuthRepository authRepository;
    private TokenStorage tokenStorage;
    private GoogleSignInClient googleSignInClient;
    private Gson gson;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        editTextEmail = findViewById(R.id.editTextEmail);
        editTextPassword = findViewById(R.id.editTextPassword);
        buttonLogin = findViewById(R.id.buttonLogin);
        textViewRegister = findViewById(R.id.textViewRegister);
        buttonSignInWithGoogle = findViewById(R.id.buttonSignInWithGoogle);

        tokenStorage = new TokenStorage(this);
        Retrofit retrofit = SupabaseServiceFactory.createRetrofit(tokenStorage);
        AuthApi authApi = retrofit.create(AuthApi.class);
        authRepository = new AuthRepository(authApi, tokenStorage);
        gson = new Gson();

        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(BuildConfig.GOOGLE_WEB_CLIENT_ID)
                .requestEmail()
                .build();
        googleSignInClient = GoogleSignIn.getClient(this, gso);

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
                public void onSuccess(String userId) {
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

        textViewRegister.setOnClickListener(v -> {
            startActivity(new Intent(LoginActivity.this, RegisterActivity.class));
        });

        buttonSignInWithGoogle.setOnClickListener(v -> {
            startGoogleOAuthFlow();
        });

        handleOAuthRedirect(getIntent().getData());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent); // IMPORTANT: Update the activity's intent
        handleOAuthRedirect(intent.getData());
    }

    private void startGoogleOAuthFlow() {
        String codeVerifier = generateCodeVerifier();
        tokenStorage.saveCodeVerifier(codeVerifier); // Store the verifier
        String codeChallenge = generateCodeChallenge(codeVerifier);

        String supabaseOAuthUrl = BuildConfig.SUPABASE_URL + "/auth/v1/authorize"
                + "?provider=google"
                + "&redirect_to=" + Uri.encode(getSupabaseRedirectUrl())
                + "&code_challenge=" + Uri.encode(codeChallenge)
                + "&code_challenge_method=S256";

        CustomTabsIntent.Builder builder = new CustomTabsIntent.Builder();
        CustomTabsIntent customTabsIntent = builder.build();
        customTabsIntent.launchUrl(this, Uri.parse(supabaseOAuthUrl));
    }

    private String getSupabaseRedirectUrl() {
        return "miragelinkmessager://login/callback";
    }

    private boolean isOurRedirect(Uri data) {
        if (data == null) return false;
        return "miragelinkmessager".equals(data.getScheme())
                && "login".equals(data.getHost())
                && "/callback".equals(data.getPath());
    }

    private Map<String, String> parseFragment(String fragment) {
        Map<String, String> map = new HashMap<>();
        if (fragment == null || fragment.isEmpty()) return map;
        for (String part : fragment.split("&")) {
            String[] kv = part.split("=", 2);
            if (kv.length == 2) {
                try {
                    map.put(kv[0], URLDecoder.decode(kv[1], "UTF-8"));
                } catch (UnsupportedEncodingException e) {
                    Log.e(TAG, "Error decoding fragment param: " + kv[0], e);
                }
            }
        }
        return map;
    }

    // PKCE Helper methods
    private String generateCodeVerifier() {
        SecureRandom sr = new SecureRandom();
        byte[] codeVerifier = new byte[32];
        sr.nextBytes(codeVerifier);
        return Base64.encodeToString(codeVerifier, Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
    }

    private String generateCodeChallenge(String codeVerifier) {
        try {
            byte[] bytes = codeVerifier.getBytes("US-ASCII");
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(bytes, 0, bytes.length);
            byte[] digest = md.digest();
            return Base64.encodeToString(digest, Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
        } catch (UnsupportedEncodingException | NoSuchAlgorithmException e) {
            Log.e(TAG, "Error generating code challenge: " + e.getMessage(), e);
            return null;
        }
    }

    private void exchangeCodeForSession(String code) {
        String codeVerifier = tokenStorage.getCodeVerifier();
        if (codeVerifier == null) {
            Log.e(TAG, "PKCE: code_verifier not found.");
            Toast.makeText(this, "OAuth failed: PKCE verifier missing.", Toast.LENGTH_LONG).show();
            return;
        }

        String redirectUri = getSupabaseRedirectUrl();

        authRepository.exchangePkceCode(code, codeVerifier, redirectUri, new AuthRepository.CallbackResult() {
            @Override
            public void onSuccess(String userId) {
                runOnUiThread(() -> {
                    Toast.makeText(LoginActivity.this, "Google Sign-in successful (PKCE)!", Toast.LENGTH_SHORT).show();
                    startActivity(new Intent(LoginActivity.this, UsersActivity.class));
                    finish();
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    Log.e(TAG, "PKCE exchange failed: " + message);
                    Toast.makeText(LoginActivity.this, "Google Sign-in failed (PKCE): " + message, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void handleOAuthRedirect(Uri data) {
        // Consolidated log for initial redirect check
        Log.d(TAG, "OAuth Redirect URI received. URI: " + (data != null ? data.toString() : "null")
                     + ", Query: " + (data != null ? data.getQuery() : "null")
                     + ", Fragment: " + (data != null ? data.getFragment() : "null"));

        if (!isOurRedirect(data)) {
            Log.d(TAG, "Not our OAuth redirect URI.");
            return;
        }

        // 1) PKCE/code flow: ?code=...
        String code = data.getQueryParameter("code");
        if (code != null && !code.isEmpty()) {
            Log.d(TAG, "OAuth code received: " + code);
            exchangeCodeForSession(code);
            return;
        }

        // 2) Implicit flow: #access_token=...
        String fragment = data.getFragment();
        if (fragment != null && !fragment.isEmpty()) {
            Map<String, String> p = parseFragment(fragment);
            String accessToken = p.get("access_token");
            String refreshToken = p.get("refresh_token");
            String userJsonString = p.get("user");

            String userId = null;
            if (userJsonString != null) {
                Log.d(TAG, "Raw user JSON from fragment: " + userJsonString);
                try {
                    AuthModels.AuthResponse.User user = gson.fromJson(userJsonString, AuthModels.AuthResponse.User.class);
                    if (user != null) {
                        userId = user.id;
                    }
                } catch (JsonSyntaxException e) {
                    Log.e(TAG, "JSON parsing error for user: " + e.getMessage(), e);
                } catch (Exception e) {
                    Log.e(TAG, "General error parsing user JSON: " + e.getMessage(), e);
                }
            }

            if (accessToken != null && refreshToken != null && userId != null) {
                tokenStorage.saveTokens(accessToken, refreshToken, userId);
                Toast.makeText(this, "Google Sign-in successful!", Toast.LENGTH_SHORT).show();
                startActivity(new Intent(this, UsersActivity.class));
                finish();
            } else {
                Log.e(TAG, "OAuth failed: Missing access_token (" + (accessToken == null) + "), refresh_token (" + (refreshToken == null) + "), or user ID (" + (userId == null) + ").");
                Toast.makeText(this, "OAuth failed: tokens/user ID missing", Toast.LENGTH_LONG).show();
            }
            return;
        }

        Toast.makeText(this, "OAuth redirect received, but no code/tokens found.", Toast.LENGTH_LONG).show();
    }
}