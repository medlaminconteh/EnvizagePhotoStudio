package com.example.envizagephotostudio;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class adminLogin extends AppCompatActivity {
    EditText username, password;
    Button phuLogin;
    TextView loginError;
    private int count = 3;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_login);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            getWindow().setStatusBarColor(Color.parseColor("#4A2C63"));
        }

        username = findViewById(R.id.adminUsername);
        password = findViewById(R.id.adminPass);
        phuLogin = findViewById(R.id.adminLogin);
        loginError = findViewById(R.id.loginError);

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        phuLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                attemptLogin();
            }
        });

        // Pressing "Done" on the keyboard in the password field signs in
        password.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_DONE && phuLogin.isEnabled()) {
                    attemptLogin();
                    return true;
                }
                return false;
            }
        });
    }

    private void attemptLogin() {
        String user = username.getText().toString().trim();
        String pass = password.getText().toString();

        if (user.isEmpty() || pass.isEmpty()) {
            showError(getString(R.string.login_error_empty));
            return;
        }
        hideKeyboard();
        validate(user, pass);
    }

    private void validate(String userName, String userPassword) {
        if (userName.equals("medlamin") && userPassword.equals("12345")) {
            loginError.setVisibility(View.GONE);
            Intent inte = new Intent(this, adminDashboardActivity.class);
            inte.putExtra(adminDashboardActivity.EXTRA_USERNAME, userName);
            startActivity(inte);
            // Back from the dashboard should not land on the login form again
            finish();
        } else {
            count--;
            password.getText().clear();
            if (count <= 0) {
                phuLogin.setEnabled(false);
                username.setEnabled(false);
                password.setEnabled(false);
                showError(getString(R.string.login_error_locked));
            } else {
                showError(getResources().getQuantityString(R.plurals.login_error_attempts, count, count));
            }
        }
    }

    private void showError(String message) {
        loginError.setText(message);
        loginError.setVisibility(View.VISIBLE);
    }

    private void hideKeyboard() {
        View focus = getCurrentFocus();
        if (focus != null) {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.hideSoftInputFromWindow(focus.getWindowToken(), 0);
            }
        }
    }
}
