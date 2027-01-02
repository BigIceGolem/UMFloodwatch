package my.edu.um.Umfloodwatch;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseUser;

import java.util.Locale;

/** Log in, create an account or reset a password using a Siswamail address. */
public class LoginActivity extends AppCompatActivity {
    // 8 digits, then the UM student domain
    private static final String SISWAMAIL = "\\d{8}@siswa\\.um\\.edu\\.my";
    private static final int MIN_PASSWORD = 6;   // Firebase's default minimum

    private FirebaseAuth auth;
    private EditText emailInput;
    private EditText passwordInput;
    private TextView message;

    /** True only if the user is logged in and has verified their Siswamail. */
    public static boolean isLoggedIn() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        return user != null && user.isEmailVerified();
    }

    static boolean isSiswamail(String email) {
        return email.matches(SISWAMAIL);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        auth = FirebaseAuth.getInstance();
        emailInput = findViewById(R.id.input_email);
        passwordInput = findViewById(R.id.input_password);
        message = findViewById(R.id.text_message);

        findViewById(R.id.button_login).setOnClickListener(v -> logIn());
        findViewById(R.id.button_register).setOnClickListener(v -> register());
        findViewById(R.id.button_forgot).setOnClickListener(v -> resetPassword());
        findViewById(R.id.button_guest).setOnClickListener(v -> finish());
    }

    private void logIn() {
        String email = readEmail();
        String password = readPassword();
        if (email == null || password == null) return;

        setBusy(true);
        auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    FirebaseUser user = result.getUser();
                    if (user != null && user.isEmailVerified()) {
                        finish();   // back to the screen the user came from
                    } else {
                        sendVerification(user);
                    }
                })
                .addOnFailureListener(e -> showError(e, "Incorrect email or password."));
    }

    private void register() {
        String email = readEmail();
        String password = readPassword();
        if (email == null || password == null) return;

        setBusy(true);
        auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> sendVerification(result.getUser()))
                .addOnFailureListener(e -> showError(e, "Could not create the account."));
    }

    private void resetPassword() {
        String email = readEmail();
        if (email == null) return;

        setBusy(true);
        auth.sendPasswordResetEmail(email)
                .addOnSuccessListener(unused -> showMessage(
                        "If this address has an account, a reset link has been sent. Check spam too."))
                .addOnFailureListener(e -> showError(e, "Could not send the reset link."));
    }

    /** Emails the link, then logs out until the user has opened it. */
    private void sendVerification(FirebaseUser user) {
        if (user == null) {
            showMessage("Something went wrong. Try again.");
            return;
        }
        user.sendEmailVerification().addOnCompleteListener(task -> {
            auth.signOut();
            if (task.isSuccessful()) {
                showMessage("Open the link sent to your Siswamail, then log in. Check spam too.");
            } else {
                showError(task.getException(),
                        "Could not send the verification email. Log in later to resend it.");
            }
        });
    }

    /** Returns the email, or null after showing an error. */
    private String readEmail() {
        String email = emailInput.getText().toString().trim().toLowerCase(Locale.ROOT);
        if (isSiswamail(email)) return email;
        emailInput.setError("Use your Siswamail, e.g. 12345678@siswa.um.edu.my");
        emailInput.requestFocus();
        return null;
    }

    /** Returns the password, or null after showing an error. */
    private String readPassword() {
        String password = passwordInput.getText().toString();
        if (password.length() >= MIN_PASSWORD) return password;
        showMessage("Enter a password with at least " + MIN_PASSWORD + " characters.");
        passwordInput.requestFocus();
        return null;
    }

    private void showError(Exception e, String otherwise) {
        if (e instanceof FirebaseNetworkException) {
            showMessage("No internet connection. Try again.");
        } else if (e instanceof FirebaseTooManyRequestsException) {
            showMessage("Too many attempts. Wait a while, then try again.");
        } else if (e instanceof FirebaseAuthUserCollisionException) {
            showMessage("This Siswamail already has an account. Log in or reset your password.");
        } else {
            android.util.Log.e("LoginActivity", otherwise, e);
            showMessage(otherwise);
        }
    }

    private void showMessage(String text) {
        setBusy(false);
        message.setText(text);
        message.setVisibility(View.VISIBLE);
    }

    private void setBusy(boolean busy) {
        findViewById(R.id.button_login).setEnabled(!busy);
        findViewById(R.id.button_register).setEnabled(!busy);
        findViewById(R.id.button_forgot).setEnabled(!busy);
        if (busy) message.setVisibility(View.GONE);
    }
}
