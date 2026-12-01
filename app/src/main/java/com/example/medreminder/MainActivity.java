
package com.example.medreminder;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private LinearLayout layoutMedicines;
    private TextView txtReminderCount, txtProgress, txtPercentage, txtDate;
    private ProgressBar progressSchedule;

    private FirebaseFirestore db;
    private FirebaseAuth auth;
    private String today;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        layoutMedicines = findViewById(R.id.layoutMedicines);
        txtReminderCount = findViewById(R.id.txtReminderCount);
        txtProgress = findViewById(R.id.txtProgress);
        txtPercentage = findViewById(R.id.txtPercentage);
        txtDate = findViewById(R.id.txtDate);
        progressSchedule = findViewById(R.id.progressSchedule);

        MaterialButton btnAddMedicine = findViewById(R.id.btnAddMedicine);
        MaterialButton btnHistory = findViewById(R.id.btnHistory);

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        today = new SimpleDateFormat(
                "yyyy-MM-dd", Locale.US
        ).format(new Date());

        txtDate.setText(new SimpleDateFormat(
                "EEEE, dd MMMM yyyy", Locale.getDefault()
        ).format(new Date()));

        btnAddMedicine.setAllCaps(false);
        btnHistory.setAllCaps(false);

        btnAddMedicine.setOnClickListener(v ->
                startActivity(new Intent(this, AddMedicineActivity.class)));

        btnHistory.setOnClickListener(v ->
                startActivity(new Intent(this, HistoryActivity.class)));

        requestNotificationPermission();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadMedicines();
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(
                        this, Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED) {

            ActivityCompat.requestPermissions(
                    this,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    100
            );
        }
    }

    private void loadMedicines() {

        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "Veuillez vous connecter",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        String uid = auth.getCurrentUser().getUid();

        db.collection("users")
                .document(uid)
                .collection("medicines")
                .get()
                .addOnSuccessListener(snapshot -> {

                    layoutMedicines.removeAllViews();

                    int total = 0;
                    int taken = 0;

                    for (DocumentSnapshot doc : snapshot.getDocuments()) {

                        String start = doc.getString("startDate");
                        String end = doc.getString("endDate");
                        String time = doc.getString("time");
                        String name = doc.getString("name");
                        String dosage = doc.getString("dosage");

                        if (start != null && end != null &&
                                today.compareTo(start) >= 0 &&
                                today.compareTo(end) <= 0) {
                            total++;

                            if (today.equals(doc.getString("takenDate"))) {
                                taken++;
                            }
                        }

                        if (start != null && end != null &&
                                time != null && name != null && dosage != null) {

                            ReminderScheduler.schedule(
                                    this,
                                    doc.getId(),
                                    name,
                                    dosage,
                                    time,
                                    start,
                                    end
                            );
                        }
                    }

                    int percentage = total == 0
                            ? 0 : taken * 100 / total;

                    txtReminderCount.setText(total + " REMINDERS");
                    txtProgress.setText(
                            taken + " of " + total + " doses taken"
                    );
                    txtPercentage.setText(percentage + "% done");
                    progressSchedule.setProgress(percentage);

                    if (snapshot.isEmpty()) {
                        TextView empty = new TextView(this);
                        empty.setText("No medicines yet");
                        empty.setTextSize(15);
                        empty.setTextColor(0xFF858A98);
                        empty.setGravity(Gravity.CENTER);
                        empty.setPadding(20, 35, 20, 35);
                        layoutMedicines.addView(empty);
                        return;
                    }

                    for (DocumentSnapshot doc : snapshot.getDocuments()) {

                        String id = doc.getId();
                        String name = doc.getString("name");
                        String dosage = doc.getString("dosage");
                        String time = doc.getString("time");
                        String frequency = doc.getString("frequency");

                        boolean activeToday =
                                doc.getString("startDate") != null &&
                                        doc.getString("endDate") != null &&
                                        today.compareTo(doc.getString("startDate")) >= 0 &&
                                        today.compareTo(doc.getString("endDate")) <= 0;

                        boolean isTaken = today.equals(
                                doc.getString("takenDate")
                        );

                        addMedicineCard(
                                id, name, dosage, time,
                                frequency, isTaken, activeToday
                        );
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this,
                                "Firebase error: " + e.getMessage(),
                                Toast.LENGTH_LONG).show()
                );
    }

    private void addMedicineCard(
            String id,
            String name,
            String dosage,
            String time,
            String frequency,
            boolean isTaken,
            boolean activeToday) {

        MaterialCardView card = new MaterialCardView(this);

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        cardParams.setMargins(0, 0, 0, 16);

        card.setLayoutParams(cardParams);
        card.setRadius(20);
        card.setCardElevation(4);
        card.setCardBackgroundColor(0xFFFFFFFF);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(18, 18, 18, 18);

        TextView title = new TextView(this);
        title.setText("💊 " + safe(name));
        title.setTextSize(20);
        title.setTextColor(0xFF171923);
        title.setTypeface(null, Typeface.BOLD);

        TextView details = new TextView(this);
        details.setText(
                "Dosage: " + safe(dosage) +
                        "\nTime: " + safe(time) +
                        "\nFrequency: " + safe(frequency)
        );
        details.setTextSize(14);
        details.setTextColor(0xFF747987);
        details.setPadding(0, 10, 0, 10);

        TextView status = new TextView(this);
        status.setText(!activeToday ? "Outside treatment dates" :
                (isTaken ? "✓ Taken" : "○ Not taken"));
        status.setTextSize(14);
        status.setTypeface(null, Typeface.BOLD);
        status.setTextColor(
                isTaken ? 0xFF079B72 : 0xFFD58A13
        );

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);

        MaterialButton btnTaken = new MaterialButton(this);
        btnTaken.setText(isTaken ? "Taken ✓" : "Mark as taken");
        btnTaken.setAllCaps(false);
        btnTaken.setTextSize(11);
        btnTaken.setEnabled(activeToday && !isTaken);
        btnTaken.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(0xFF2864E8)
        );

        MaterialButton btnEdit = new MaterialButton(this);
        btnEdit.setText("Edit");
        btnEdit.setAllCaps(false);
        btnEdit.setTextSize(11);

        MaterialButton btnDelete = new MaterialButton(this);
        btnDelete.setText("Delete");
        btnDelete.setAllCaps(false);
        btnDelete.setTextSize(11);
        btnDelete.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(0xFFE5484D)
        );

        LinearLayout.LayoutParams buttonParams =
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1
                );
        buttonParams.setMargins(3, 0, 3, 0);

        btnTaken.setLayoutParams(buttonParams);
        btnEdit.setLayoutParams(buttonParams);
        btnDelete.setLayoutParams(buttonParams);

        btnTaken.setOnClickListener(v -> {
            if (!isTaken && activeToday) {
                markAsTaken(id, name, dosage, time);
            }
        });

        btnEdit.setOnClickListener(v -> editMedicine(id));

        btnDelete.setOnClickListener(v -> confirmDelete(id, name));

        actions.addView(btnTaken);
        actions.addView(btnEdit);
        actions.addView(btnDelete);

        content.addView(title);
        content.addView(details);
        content.addView(status);
        content.addView(actions);

        card.addView(content);
        layoutMedicines.addView(card);
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private void markAsTaken(
            String id, String name, String dosage, String time) {

        if (auth.getCurrentUser() == null) return;

        String uid = auth.getCurrentUser().getUid();

        Map<String, Object> updates = new HashMap<>();
        updates.put("takenDate", today);
        updates.put("takenAt", FieldValue.serverTimestamp());

        db.collection("users")
                .document(uid)
                .collection("medicines")
                .document(id)
                .update(updates)
                .addOnSuccessListener(unused -> {

                    Map<String, Object> history = new HashMap<>();
                    history.put("medicineId", id);
                    history.put("medicineName", safe(name));
                    history.put("dosage", safe(dosage));
                    history.put("time", safe(time));
                    history.put("date", today);
                    history.put("status", "Taken");
                    history.put("createdAt", FieldValue.serverTimestamp());

                    db.collection("users")
                            .document(uid)
                            .collection("history")
                            .add(history);

                    Toast.makeText(this,
                            "Dose marked as taken!",
                            Toast.LENGTH_SHORT).show();

                    loadMedicines();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, e.getMessage(),
                                Toast.LENGTH_LONG).show()
                );
    }

    private void editMedicine(String id) {

        String uid = auth.getCurrentUser().getUid();

        db.collection("users")
                .document(uid)
                .collection("medicines")
                .document(id)
                .get()
                .addOnSuccessListener(doc -> {

                    if (!doc.exists()) return;

                    Intent intent = new Intent(
                            MainActivity.this,
                            AddMedicineActivity.class
                    );

                    intent.putExtra("medicineId", id);
                    intent.putExtra("name", doc.getString("name"));
                    intent.putExtra("dosage", doc.getString("dosage"));
                    intent.putExtra("time", doc.getString("time"));
                    intent.putExtra("frequency", doc.getString("frequency"));
                    intent.putExtra("startDate", doc.getString("startDate"));
                    intent.putExtra("endDate", doc.getString("endDate"));

                    startActivity(intent);
                });
    }

    private void confirmDelete(String id, String name) {

        new AlertDialog.Builder(this)
                .setTitle("Delete medicine")
                .setMessage("Delete " + safe(name) + "?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> {

                    String uid = auth.getCurrentUser().getUid();

                    db.collection("users")
                            .document(uid)
                            .collection("medicines")
                            .document(id)
                            .delete()
                            .addOnSuccessListener(unused -> {
                                ReminderScheduler.cancel(this, id);

                                Toast.makeText(this,
                                        "Medicine deleted",
                                        Toast.LENGTH_SHORT).show();

                                loadMedicines();
                            })
                            .addOnFailureListener(e ->
                                    Toast.makeText(this,
                                            e.getMessage(),
                                            Toast.LENGTH_LONG).show()
                            );
                })
                .show();
    }
}
