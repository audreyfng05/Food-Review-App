package com.example.miniproject2;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.RatingBar;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.auth.FirebaseAuth;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

// Screen 4: Review Details
public class DetailActivity extends AppCompatActivity {

    private TextView tvItemTitle;
    private TextView tvItemDetail;
    private TextView tvReviewer;
    private TextView tvDate;
    private RatingBar ratingBar;
    private TextView tvReviewText;
    private Button btnBack;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_detail);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            finish();
            return;
        }

        tvItemTitle = findViewById(R.id.tvItemTitle);
        tvItemDetail = findViewById(R.id.tvItemDetail);
        tvReviewer = findViewById(R.id.tvReviewer);
        tvDate = findViewById(R.id.tvDate);
        ratingBar = findViewById(R.id.ratingBar);
        tvReviewText = findViewById(R.id.tvReviewText);
        btnBack = findViewById(R.id.btnBack);

        // review data passed from HomeActivity (already loaded from Firestore)
        Intent intent = getIntent();
        tvItemTitle.setText(intent.getStringExtra("itemTitle"));
        tvItemDetail.setText("Cuisine: " + intent.getStringExtra("itemDetail"));
        tvReviewer.setText("Reviewed by " + intent.getStringExtra("reviewerName"));
        ratingBar.setRating(intent.getIntExtra("rating", 0));
        tvReviewText.setText(intent.getStringExtra("reviewText"));

        long createdAt = intent.getLongExtra("createdAt", -1);
        if (createdAt != -1) {
            SimpleDateFormat dateFormat = new SimpleDateFormat("MMM d, yyyy 'at' h:mm a", Locale.US);
            tvDate.setText(dateFormat.format(new Date(createdAt)));
        }

        // finish() returns to the same HomeActivity, so the My Reviews Only checkbox keeps its state
        btnBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                finish();
            }
        });
    }
}
