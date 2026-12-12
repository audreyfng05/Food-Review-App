package com.example.miniproject2;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Locale;

// Screen 2: Home (profile + browse reviews)
public class HomeActivity extends AppCompatActivity {

    private ImageView ivProfilePhoto;
    private TextView tvName;
    private TextView tvEmail;
    private TextView tvFavorite;
    private Button btnAddReview;
    private Button btnLogout;
    private CheckBox cbMyReviews;
    private LinearLayout reviewContainer;
    private TextView tvEmpty;
    private ProgressBar progressBar;

    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private FirebaseUser user;

    private String reviewerName;
    private ArrayList<Review> allReviews = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_home);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        user = auth.getCurrentUser();

        // not logged in, go back to login screen
        if (user == null) {
            logout();
            return;
        }

        ivProfilePhoto = findViewById(R.id.ivProfilePhoto);
        tvName = findViewById(R.id.tvName);
        tvEmail = findViewById(R.id.tvEmail);
        tvFavorite = findViewById(R.id.tvFavorite);
        btnAddReview = findViewById(R.id.btnAddReview);
        btnLogout = findViewById(R.id.btnLogout);
        cbMyReviews = findViewById(R.id.cbMyReviews);
        reviewContainer = findViewById(R.id.reviewContainer);
        tvEmpty = findViewById(R.id.tvEmpty);
        progressBar = findViewById(R.id.progressBar);

        // can't add a review until we know reviewer's name
        btnAddReview.setEnabled(false);

        btnAddReview.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(HomeActivity.this, ReviewActivity.class);
                intent.putExtra("reviewerName", reviewerName);
                startActivity(intent);
            }
        });

        btnLogout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                logout();
            }
        });

        // re-filter the already loaded list right away when toggled
        cbMyReviews.setOnCheckedChangeListener((buttonView, isChecked) -> showReviews());

        loadProfile();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // runs on first open and every time we come back (ex. after saving a review)
        if (user != null) {
            loadReviews();
        }
    }

    private void loadProfile() {
        // profile document ID is the user's UID
        db.collection("users").document(user.getUid()).get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) {
                        tvName.setText("Profile not found");
                        tvEmail.setText(user.getEmail());
                        return;
                    }

                    reviewerName = doc.getString("name");
                    tvName.setText(reviewerName);
                    tvEmail.setText(doc.getString("email"));
                    tvFavorite.setText("Favorite cuisine: " + doc.getString("favoriteCuisine"));

                    // photo field holds the name of an image in res/drawable
                    String photoName = doc.getString("photo");
                    int photoId = 0;
                    if (photoName != null) {
                        photoId = getResources().getIdentifier(photoName, "drawable", getPackageName());
                    }
                    if (photoId != 0) {
                        ivProfilePhoto.setImageResource(photoId);
                    }

                    btnAddReview.setEnabled(true);
                })
                .addOnFailureListener(e -> {
                    Log.w("HomeActivity", "Error loading profile", e);
                    tvName.setText("Could not load profile");
                    Toast.makeText(this, "Profile error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void loadReviews() {
        progressBar.setVisibility(View.VISIBLE);

        // newest first
        db.collection("reviews")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    progressBar.setVisibility(View.GONE);
                    allReviews.clear();
                    for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                        allReviews.add(new Review(doc));
                    }
                    showReviews();
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    Log.w("HomeActivity", "Error loading reviews", e);
                    Toast.makeText(this, "Could not load reviews", Toast.LENGTH_SHORT).show();
                });
    }

    // filters the loaded reviews locally and adds one row per review
    private void showReviews() {
        reviewContainer.removeAllViews();
        boolean myReviewsOnly = cbMyReviews.isChecked();
        LayoutInflater inflater = LayoutInflater.from(this);
        SimpleDateFormat dateFormat = new SimpleDateFormat("MMM d, yyyy", Locale.US);
        int count = 0;

        for (Review review : allReviews) {
            if (myReviewsOnly && !user.getUid().equals(review.getUserId())) {
                continue;
            }

            View row = inflater.inflate(R.layout.item_review, reviewContainer, false);
            TextView tvItemTitle = row.findViewById(R.id.tvItemTitle);
            TextView tvReviewer = row.findViewById(R.id.tvReviewer);
            RatingBar ratingBar = row.findViewById(R.id.ratingBar);
            TextView tvDate = row.findViewById(R.id.tvDate);

            tvItemTitle.setText(review.getItemTitle());
            tvReviewer.setText("by " + review.getReviewerName());
            ratingBar.setRating(review.getRating());
            if (review.getCreatedAt() != null) {
                tvDate.setText(dateFormat.format(review.getCreatedAt()));
            }

            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    openDetails(review);
                }
            });

            reviewContainer.addView(row);
            count++;
        }

        // empty state
        if (count == 0) {
            if (myReviewsOnly) {
                tvEmpty.setText("You haven't written any reviews yet.");
            } else {
                tvEmpty.setText("No reviews yet. Tap Add Review to write your first one.");
            }
            tvEmpty.setVisibility(View.VISIBLE);
        } else {
            tvEmpty.setVisibility(View.GONE);
        }
    }

    private void openDetails(Review review) {
        Intent intent = new Intent(this, DetailActivity.class);
        intent.putExtra("itemTitle", review.getItemTitle());
        intent.putExtra("itemDetail", review.getItemDetail());
        intent.putExtra("reviewerName", review.getReviewerName());
        intent.putExtra("reviewText", review.getReviewText());
        intent.putExtra("rating", review.getRating());
        if (review.getCreatedAt() != null) {
            intent.putExtra("createdAt", review.getCreatedAt().getTime());
        }
        startActivity(intent);
    }

    private void logout() {
        auth.signOut();
        Intent intent = new Intent(this, MainActivity.class);
        // clears the back stack so Back can't reopen Home after logout
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
