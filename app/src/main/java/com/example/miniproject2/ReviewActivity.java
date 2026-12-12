package com.example.miniproject2;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Base64;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.RatingBar;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;

// Screen 3: Create Review
// NOTE: Use your own API Key
public class ReviewActivity extends AppCompatActivity {

    private static final String API_KEY = "YOUR_API_KEY";
    private static final String GEMINI_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.6-flash:generateContent";

    private ImageView imageView;
    private Button btnTakePhoto;
    private Button btnAnalyze;
    private EditText etItemTitle;
    private EditText etItemDetail;
    private EditText etReview;
    private RatingBar ratingBar;
    private Button btnPolish;
    private Button btnSave;
    private ProgressBar progressBar;

    private Bitmap imageBitmap;
    private String reviewerName;

    private FirebaseUser user;
    private FirebaseFirestore db;

    ActivityResultLauncher<Intent> cameraLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                // user pressed back in the camera app -> RESULT_CANCELED, no data
                if (result.getResultCode() == RESULT_OK && result.getData() != null
                        && result.getData().getExtras() != null) {
                    Bundle extras = result.getData().getExtras();
                    imageBitmap = (Bitmap) extras.get("data");
                    imageView.setImageBitmap(imageBitmap);
                } else {
                    Toast.makeText(this, "Photo canceled", Toast.LENGTH_SHORT).show();
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_review);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        user = FirebaseAuth.getInstance().getCurrentUser();
        db = FirebaseFirestore.getInstance();
        if (user == null) {
            finish();
            return;
        }

        reviewerName = getIntent().getStringExtra("reviewerName");

        imageView = findViewById(R.id.imageView);
        btnTakePhoto = findViewById(R.id.btnTakePhoto);
        btnAnalyze = findViewById(R.id.btnAnalyze);
        etItemTitle = findViewById(R.id.etItemTitle);
        etItemDetail = findViewById(R.id.etItemDetail);
        etReview = findViewById(R.id.etReview);
        ratingBar = findViewById(R.id.ratingBar);
        btnPolish = findViewById(R.id.btnPolish);
        btnSave = findViewById(R.id.btnSave);
        progressBar = findViewById(R.id.progressBar);

        // keep the photo if the screen is rotated
        if (savedInstanceState != null) {
            imageBitmap = savedInstanceState.getParcelable("imageBitmap");
            if (imageBitmap != null) {
                imageView.setImageBitmap(imageBitmap);
            }
        }

        btnTakePhoto.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                takePhoto();
            }
        });

        btnAnalyze.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                analyzePhoto();
            }
        });

        btnPolish.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                polishReview();
            }
        });

        btnSave.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                saveReview();
            }
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (imageBitmap != null) {
            outState.putParcelable("imageBitmap", imageBitmap);
        }
    }

    // ---------- Feature 1: Camera ----------

    private void takePhoto() {
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        try {
            cameraLauncher.launch(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "No camera app found", Toast.LENGTH_SHORT).show();
        }
    }

    // ---------- Feature 2: LLM image extraction ----------

    private void analyzePhoto() {
        if (imageBitmap == null) {
            Toast.makeText(this, "Take a photo first", Toast.LENGTH_SHORT).show();
            return;
        }

        String base64Image = bitmapToBase64(imageBitmap);
        setLoading(true);

        new Thread(() -> {
            try {
                String prompt = "This is a photo of a food dish. Identify the dish name and the cuisine "
                        + "(for example Italian, Mexican, Japanese). Respond with only JSON in this format: "
                        + "{\"dishName\": \"...\", \"cuisine\": \"...\"}. "
                        + "If you cannot identify a value, use an empty string \"\" for it. Do not guess.";

                // {"contents":[{"parts":[{"text": prompt}, {"inline_data": {...image...}}]}]}
                JSONObject imagePart = new JSONObject();
                JSONObject inlineData = new JSONObject();
                inlineData.put("mime_type", "image/jpeg");
                inlineData.put("data", base64Image);
                imagePart.put("inline_data", inlineData);

                JSONObject textPart = new JSONObject();
                textPart.put("text", prompt);

                JSONArray parts = new JSONArray();
                parts.put(textPart);
                parts.put(imagePart);

                JSONObject body = new JSONObject();
                body.put("contents", new JSONArray().put(new JSONObject().put("parts", parts)));
                // asks Gemini to answer in JSON so it is easy to read
                body.put("generationConfig", new JSONObject().put("response_mime_type", "application/json"));

                String text = sendGeminiRequest(body.toString());

                // remove ```json fences in case the model adds them
                text = text.replace("```json", "").replace("```", "").trim();
                JSONObject result = new JSONObject(text);
                String dishName = result.optString("dishName", "").trim();
                String cuisine = result.optString("cuisine", "").trim();

                runOnUiThread(() -> {
                    setLoading(false);
                    etItemTitle.setText(dishName);
                    etItemDetail.setText(cuisine);
                    if (dishName.isEmpty() && cuisine.isEmpty()) {
                        Toast.makeText(this, "Could not identify the dish. Please enter it manually.",
                                Toast.LENGTH_LONG).show();
                    } else if (dishName.isEmpty() || cuisine.isEmpty()) {
                        Toast.makeText(this, "Some info was not found. Please fill in the empty field.",
                                Toast.LENGTH_LONG).show();
                    }
                });
            } catch (Exception e) {
                Log.w("ReviewActivity", "Analyze failed", e);
                runOnUiThread(() -> {
                    setLoading(false);
                    Toast.makeText(this, "Analysis failed. Please enter the info manually.",
                            Toast.LENGTH_LONG).show();
                });
            }
        }).start();
    }

    // ---------- Feature 4: LLM review polishing ----------

    private void polishReview() {
        String original = etReview.getText().toString();

        // don't call the LLM for an empty or whitespace-only review
        if (original.trim().isEmpty()) {
            Toast.makeText(this, "Write a review first", Toast.LENGTH_SHORT).show();
            return;
        }

        int rating = (int) ratingBar.getRating();   // 0 means no rating selected
        String prompt = getPolishPrompt(original, rating);
        setLoading(true);

        new Thread(() -> {
            try {
                JSONObject textPart = new JSONObject();
                textPart.put("text", prompt);

                JSONObject body = new JSONObject();
                body.put("contents", new JSONArray().put(
                        new JSONObject().put("parts", new JSONArray().put(textPart))));

                String polished = sendGeminiRequest(body.toString()).trim();

                runOnUiThread(() -> {
                    setLoading(false);
                    if (polished.isEmpty()) {
                        // keep the original review
                        Toast.makeText(this, "Polish returned no text. Your review was kept.",
                                Toast.LENGTH_LONG).show();
                    } else {
                        etReview.setText(polished);
                        etReview.setSelection(polished.length());
                        Toast.makeText(this, "Review polished", Toast.LENGTH_SHORT).show();
                    }
                });
            } catch (Exception e) {
                Log.w("ReviewActivity", "Polish failed", e);
                runOnUiThread(() -> {
                    setLoading(false);
                    Toast.makeText(this, "Polish failed. Your review was kept.", Toast.LENGTH_LONG).show();
                });
            }
        }).start();
    }

    // builds the instructions based on the selected rating
    private String getPolishPrompt(String review, int rating) {
        String toneRule;
        if (rating == 0) {
            toneRule = "No star rating was selected. Improve grammar, clarity, and readability "
                    + "while preserving the original tone.";
        } else if (rating <= 2) {
            toneRule = "The reviewer gave " + rating + " out of 5 stars. Use a more critical or "
                    + "dissatisfied tone, consistent with the opinions already expressed.";
        } else if (rating == 3) {
            toneRule = "The reviewer gave 3 out of 5 stars. Use a balanced, neutral tone, keeping "
                    + "both the positive and negative observations that are present.";
        } else {
            toneRule = "The reviewer gave " + rating + " out of 5 stars. Use a more positive or "
                    + "appreciative tone, consistent with the opinions already expressed.";
        }

        return "You are helping polish a food review. " + toneRule + "\n"
                + "Rules:\n"
                + "- Preserve the reviewer's meaning and all factual information.\n"
                + "- Do not invent experiences, praise, or complaints that are not in the original.\n"
                + "- Do not reverse any opinion just to match the rating. Only adjust wording and tone "
                + "where it fits the original content.\n"
                + "- Return only the polished review text, with no title, quotes, or explanation.\n\n"
                + "Review:\n" + review;
    }

    // ---------- Gemini request (same as AskGemini) ----------

    // sends the JSON body to Gemini and returns the text answer. Must run on a background thread.
    private String sendGeminiRequest(String body) throws Exception {
        URL url = new URL(GEMINI_URL);

        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setRequestProperty("x-goog-api-key", API_KEY);
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(60000);
        conn.setDoOutput(true);

        OutputStream out = conn.getOutputStream();
        out.write(body.getBytes("UTF-8"));
        out.close();

        int code = conn.getResponseCode();
        InputStream input;
        if (code == HttpURLConnection.HTTP_OK) {
            input = conn.getInputStream();
        } else {
            input = conn.getErrorStream();
        }

        BufferedReader reader = new BufferedReader(new InputStreamReader(input));
        StringBuilder response = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            response.append(line);
        }
        reader.close();
        conn.disconnect();

        if (code != HttpURLConnection.HTTP_OK) {
            throw new Exception("Gemini error " + code + ": " + response);
        }

        // response: {"candidates":[{"content":{"parts":[{"text":"..."}]}}]}
        JSONObject json = new JSONObject(response.toString());
        JSONArray candidates = json.optJSONArray("candidates");
        if (candidates == null || candidates.length() == 0) {
            return "";
        }
        JSONArray parts = candidates.getJSONObject(0).getJSONObject("content").optJSONArray("parts");
        if (parts == null) {
            return "";
        }

        StringBuilder text = new StringBuilder();
        for (int i = 0; i < parts.length(); i++) {
            JSONObject part = parts.getJSONObject(i);
            if (!part.optBoolean("thought", false)) {
                text.append(part.optString("text", ""));
            }
        }
        return text.toString();
    }

    private String bitmapToBase64(Bitmap bitmap) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out);
        byte[] data = out.toByteArray();
        return Base64.encodeToString(data, Base64.NO_WRAP);
    }

    // ---------- Feature 5: Save ----------

    private void saveReview() {
        String itemTitle = etItemTitle.getText().toString().trim();
        String itemDetail = etItemDetail.getText().toString().trim();
        String reviewText = etReview.getText().toString().trim();
        int rating = (int) ratingBar.getRating();

        if (itemTitle.isEmpty()) {
            etItemTitle.setError("Dish name is required");
            return;
        }
        if (reviewText.isEmpty()) {
            etReview.setError("Review text is required");
            return;
        }
        if (rating < 1 || rating > 5) {
            Toast.makeText(this, "Select a rating from 1 to 5 stars", Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> review = new HashMap<>();
        review.put("userId", user.getUid());
        review.put("reviewerName", reviewerName);
        review.put("itemTitle", itemTitle);
        review.put("itemDetail", itemDetail);
        review.put("reviewText", reviewText);
        review.put("rating", rating);
        review.put("createdAt", FieldValue.serverTimestamp());

        setLoading(true);

        // add() creates a new document with a unique auto-generated ID
        db.collection("reviews").add(review)
                .addOnSuccessListener(documentReference -> {
                    Toast.makeText(this, "Review saved", Toast.LENGTH_SHORT).show();
                    finish();   // back to Home, which reloads in onResume
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    Log.w("ReviewActivity", "Error saving review", e);
                    Toast.makeText(this, "Save failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    // disables buttons while a request is running
    private void setLoading(boolean loading) {
        if (loading) {
            progressBar.setVisibility(View.VISIBLE);
        } else {
            progressBar.setVisibility(View.GONE);
        }
        btnTakePhoto.setEnabled(!loading);
        btnAnalyze.setEnabled(!loading);
        btnPolish.setEnabled(!loading);
        btnSave.setEnabled(!loading);
    }
}
