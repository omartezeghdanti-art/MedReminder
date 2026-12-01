
package com.example.medreminder;

import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

public class HistoryActivity extends AppCompatActivity {

    private LinearLayout layoutHistory;
    private FirebaseFirestore db;
    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(20, 20, 20, 20);
        root.setBackgroundColor(0xFFF5F6FA);

        TextView title = new TextView(this);
        title.setText("Medicine History");
        title.setTextSize(25);
        title.setTextColor(0xFF171923);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setPadding(0, 0, 0, 20);

        android.widget.ScrollView scrollView =
                new android.widget.ScrollView(this);

        layoutHistory = new LinearLayout(this);
        layoutHistory.setOrientation(LinearLayout.VERTICAL);

        scrollView.addView(layoutHistory);

        root.addView(title);
        root.addView(scrollView);

        setContentView(root);

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        loadHistory();
    }

    private void loadHistory() {

        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "Veuillez vous connecter",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        String uid = auth.getCurrentUser().getUid();

        db.collection("users")
                .document(uid)
                .collection("history")
                .orderBy("createdAt",
                        com.google.firebase.firestore.Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(snapshot -> {

                    layoutHistory.removeAllViews();

                    if (snapshot.isEmpty()) {
                        TextView empty = new TextView(this);
                        empty.setText("No history yet");
                        empty.setTextSize(16);
                        empty.setTextColor(0xFF858A98);
                        empty.setGravity(Gravity.CENTER);
                        empty.setPadding(20, 40, 20, 40);
                        layoutHistory.addView(empty);
                        return;
                    }

                    for (DocumentSnapshot doc : snapshot.getDocuments()) {

                        String name = doc.getString("medicineName");
                        String dosage = doc.getString("dosage");
                        String time = doc.getString("time");
                        String date = doc.getString("date");
                        String status = doc.getString("status");

                        TextView item = new TextView(this);
                        item.setText(
                                "💊 " + safe(name) +
                                        "\nDosage: " + safe(dosage) +
                                        "\nTime: " + safe(time) +
                                        "\nDate: " + safe(date) +
                                        "\nStatus: " + safe(status)
                        );

                        item.setTextSize(15);
                        item.setTextColor(0xFF303440);
                        item.setPadding(18, 18, 18, 18);
                        item.setBackgroundColor(0xFFFFFFFF);

                        LinearLayout.LayoutParams params =
                                new LinearLayout.LayoutParams(
                                        LinearLayout.LayoutParams.MATCH_PARENT,
                                        LinearLayout.LayoutParams.WRAP_CONTENT
                                );

                        params.setMargins(0, 0, 0, 14);
                        item.setLayoutParams(params);

                        layoutHistory.addView(item);
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this,
                                "History error: " + e.getMessage(),
                                Toast.LENGTH_LONG).show()
                );
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }
}
