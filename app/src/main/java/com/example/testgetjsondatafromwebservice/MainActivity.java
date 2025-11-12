package com.example.testgetjsondatafromwebservice;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.gson.Gson;

import java.io.IOException;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class MainActivity extends AppCompatActivity {

    private EditText wins, losses, ties;
    private EditText jsonText;
    private Button saveBtn, getBtn;

    private OkHttpClient client;

    // If using the Android emulator to reach a server on your computer:
    private static final String BASE_URL = "http://10.0.2.2:8080"; // localhost of your PC from emulator

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // bind controls
        wins = findViewById(R.id.editWins);
        losses = findViewById(R.id.editLosses);
        ties = findViewById(R.id.editTies);
        jsonText = findViewById(R.id.editJson);

        client = new OkHttpClient();

        // bind buttons
        saveBtn = findViewById(R.id.saveButton);
        getBtn = findViewById(R.id.getButton);

        saveBtn.setOnClickListener(v -> save());
        getBtn.setOnClickListener(v -> get());
    }

    private void get() {
        String url = BASE_URL + "/score";

        Request request = new Request.Builder()
                .get()
                .url(url)
                .build();

        client.newCall(request).enqueue(new UiCallback() {
            @Override
            public void onSuccessBody(@NonNull String body) {
                // Parse JSON directly from response body
                Gson gson = new Gson();
                Score score = gson.fromJson(body, Score.class);

                if (score != null) {
                    // Update UI on main thread
                    runOnUiThread(() -> {
                        wins.setText(String.valueOf(score.getWins()));
                        losses.setText(String.valueOf(score.getLosses()));
                        ties.setText(String.valueOf(score.getTies()));
                        jsonText.setText(body); // optional: show raw JSON
                    });
                } else {
                    runOnUiThread(() ->
                            Toast.makeText(MainActivity.this, "Failed to parse response", Toast.LENGTH_SHORT).show()
                    );
                }
            }
        });
    }

    private void save() {
        String url = BASE_URL + "/score";

        // Create Score object
        Score score = new Score(
                Integer.parseInt(wins.getText().toString().trim()),
                Integer.parseInt(losses.getText().toString().trim()),
                Integer.parseInt(ties.getText().toString().trim())
        );

        // Serialize with Gson
        Gson gson = new Gson();
        String json = gson.toJson(score);

        RequestBody requestBody = RequestBody.create(
                json,
                okhttp3.MediaType.parse("application/json; charset=utf-8")
        );

        Request request = new Request.Builder()
                .url(url)
                .post(requestBody)
                .build();

        client.newCall(request).enqueue(new UiCallback() {
            @Override
            public void onSuccessBody(@NonNull String body) {
                runOnUiThread(() -> jsonText.setText(body));
            }
        });
    }


    /**
     * Small helper to reduce boilerplate: checks success, reads body safely, posts results to UI.
     */
    private abstract class UiCallback implements Callback {
        public abstract void onSuccessBody(@NonNull String body);

        @Override
        public void onFailure(@NonNull Call call, @NonNull IOException e) {
            runOnUiThread(() ->
                    Toast.makeText(MainActivity.this, "Network error: " + e.getMessage(), Toast.LENGTH_LONG).show()
            );
        }

        @Override
        public void onResponse(@NonNull Call call, @NonNull Response response) {
            try {
                if (!response.isSuccessful()) {
                    String msg = "HTTP " + response.code();
                    runOnUiThread(() ->
                            Toast.makeText(MainActivity.this, "Request failed: " + msg, Toast.LENGTH_LONG).show()
                    );
                    return;
                }
                String body = response.body() != null ? response.body().string() : "";
                runOnUiThread(() -> onSuccessBody(body));
            } catch (IOException e) {
                runOnUiThread(() ->
                        Toast.makeText(MainActivity.this, "Read error: " + e.getMessage(), Toast.LENGTH_LONG).show()
                );
            } finally {
                response.close(); // ensure resources released
            }
        }
    }
}
