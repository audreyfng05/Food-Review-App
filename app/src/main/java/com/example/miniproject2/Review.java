package com.example.miniproject2;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.Date;

// holds one review document loaded from Firestore
public class Review {

    private String id;
    private String userId;
    private String reviewerName;
    private String itemTitle;
    private String itemDetail;
    private String reviewText;
    private int rating;
    private Date createdAt;

    public Review(DocumentSnapshot doc) {
        id = doc.getId();
        userId = doc.getString("userId");
        reviewerName = doc.getString("reviewerName");
        itemTitle = doc.getString("itemTitle");
        itemDetail = doc.getString("itemDetail");
        reviewText = doc.getString("reviewText");

        Long ratingValue = doc.getLong("rating");   // Firestore stores numbers as Long
        if (ratingValue != null) {
            rating = ratingValue.intValue();
        }

        Timestamp timestamp = doc.getTimestamp("createdAt");
        if (timestamp != null) {
            createdAt = timestamp.toDate();
        }
    }

    public String getId() {
        return id;
    }

    public String getUserId() {
        return userId;
    }

    public String getReviewerName() {
        return reviewerName;
    }

    public String getItemTitle() {
        return itemTitle;
    }

    public String getItemDetail() {
        return itemDetail;
    }

    public String getReviewText() {
        return reviewText;
    }

    public int getRating() {
        return rating;
    }

    public Date getCreatedAt() {
        return createdAt;
    }
}
