package com.example.tcg;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.tasks.Task;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseUser;

public class LoginActivity extends AppCompatActivity {

    private FirebaseAuth auth;

    private EditText emailEditText;
    private EditText passwordEditText;
    private Button loginButton;
    private Button registerButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        auth = FirebaseAuth.getInstance();

        // Si ya hay una sesión iniciada en Firebase, se entra directo al álbum
        if (auth.getCurrentUser() != null) {
            abrirAlbum(auth.getCurrentUser());
            return;
        }

        setContentView(R.layout.activity_login);

        emailEditText = findViewById(R.id.emailEditText);
        passwordEditText = findViewById(R.id.passwordEditText);
        loginButton = findViewById(R.id.loginButton);
        registerButton = findViewById(R.id.registerButton);

        loginButton.setOnClickListener(v -> iniciarSesion());
        registerButton.setOnClickListener(v -> crearCuenta());
    }

    private void iniciarSesion() {
        if (!validarCampos()) return;

        setCargando(true);
        auth.signInWithEmailAndPassword(getEmail(), getPassword())
                .addOnCompleteListener(this, this::procesarResultado);
    }

    private void crearCuenta() {
        if (!validarCampos()) return;

        setCargando(true);
        auth.createUserWithEmailAndPassword(getEmail(), getPassword())
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(this, R.string.login_cuenta_creada, Toast.LENGTH_SHORT).show();
                    }
                    procesarResultado(task);
                });
    }

    private void procesarResultado(Task<AuthResult> task) {
        setCargando(false);

        if (task.isSuccessful() && task.getResult().getUser() != null) {
            abrirAlbum(task.getResult().getUser());
            return;
        }

        Exception error = task.getException();
        int mensaje;
        if (error instanceof FirebaseAuthWeakPasswordException) {
            mensaje = R.string.login_error_password_corta;
        } else if (error instanceof FirebaseAuthUserCollisionException) {
            mensaje = R.string.login_error_cuenta_existente;
        } else if (error instanceof FirebaseAuthInvalidCredentialsException
                || error instanceof FirebaseAuthInvalidUserException) {
            mensaje = R.string.login_error_credenciales;
        } else if (error instanceof FirebaseNetworkException) {
            mensaje = R.string.login_error_red;
        } else {
            mensaje = R.string.login_error_generico;
        }
        Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show();
    }

    private boolean validarCampos() {
        String email = getEmail();

        if (email.isEmpty()) {
            emailEditText.setError(getString(R.string.login_error_empty));
            emailEditText.requestFocus();
            return false;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailEditText.setError(getString(R.string.login_error_email));
            emailEditText.requestFocus();
            return false;
        }

        if (getPassword().isEmpty()) {
            passwordEditText.setError(getString(R.string.login_error_empty));
            passwordEditText.requestFocus();
            return false;
        }

        return true;
    }

    private void abrirAlbum(FirebaseUser usuario) {
        Sesion.iniciar(usuario);

        Intent intent = new Intent(LoginActivity.this, MainActivity.class);
        intent.putExtra("usuario_email", usuario.getEmail());
        startActivity(intent);
        finish();
    }

    /** Deshabilita los botones mientras Firebase responde, para evitar doble click. */
    private void setCargando(boolean cargando) {
        loginButton.setEnabled(!cargando);
        registerButton.setEnabled(!cargando);
    }

    private String getEmail() {
        return emailEditText.getText().toString().trim();
    }

    private String getPassword() {
        return passwordEditText.getText().toString();
    }
}
