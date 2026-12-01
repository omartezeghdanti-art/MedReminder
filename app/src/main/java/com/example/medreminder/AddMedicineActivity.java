
package com.example.medreminder;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class AddMedicineActivity extends AppCompatActivity {

    EditText etName, etDosage, etTime;
    EditText etStartDate, etEndDate, etFrequency;
    Button btnSave;

    FirebaseFirestore db;
    FirebaseAuth auth;

    String medicineId;
    TextView txtFormTitle;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_medicine);

        etName = findViewById(R.id.etMedicineName);
        etDosage = findViewById(R.id.etDosage);
        etTime = findViewById(R.id.etTime);
        etStartDate = findViewById(R.id.etStartDate);
        etEndDate = findViewById(R.id.etEndDate);
        etFrequency = findViewById(R.id.etFrequency);
        btnSave = findViewById(R.id.btnSaveMedicine);
        txtFormTitle = findViewById(R.id.txtFormTitle);

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        medicineId = getIntent().getStringExtra("medicineId");

        if (medicineId != null) {
            txtFormTitle.setText("Modifier le médicament 💊");
            etName.setText(getIntent().getStringExtra("name"));
            etDosage.setText(getIntent().getStringExtra("dosage"));
            etTime.setText(getIntent().getStringExtra("time"));
            etStartDate.setText(getIntent().getStringExtra("startDate"));
            etEndDate.setText(getIntent().getStringExtra("endDate"));
            etFrequency.setText(getIntent().getStringExtra("frequency"));
        }

        btnSave.setOnClickListener(v -> saveMedicine());
    }

    private void saveMedicine() {

        String name = etName.getText().toString().trim();
        String dosage = etDosage.getText().toString().trim();
        String time = etTime.getText().toString().trim();
        String start = etStartDate.getText().toString().trim();
        String end = etEndDate.getText().toString().trim();
        String frequency = etFrequency.getText().toString().trim();

        if (name.isEmpty() || dosage.isEmpty() || time.isEmpty()
                || start.isEmpty() || end.isEmpty() || frequency.isEmpty()) {
            Toast.makeText(this, "Remplissez tous les champs",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (!isValidDate(start) || !isValidDate(end) || !isValidTime(time)) {
            Toast.makeText(this,
                    "Date: yyyy-MM-dd et heure: HH:mm",
                    Toast.LENGTH_LONG).show();
            return;
        }

        if (end.compareTo(start) < 0) {
            Toast.makeText(this,
                    "La date de fin doit être après la date de début",
                    Toast.LENGTH_LONG).show();
            return;
        }

        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "Veuillez vous connecter",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        String uid = auth.getCurrentUser().getUid();

        Map<String, Object> medicine = new HashMap<>();
        medicine.put("name", name);
        medicine.put("dosage", dosage);
        medicine.put("time", time);
        medicine.put("startDate", start);
        medicine.put("endDate", end);
        medicine.put("frequency", frequency);

        btnSave.setEnabled(false);

        if (medicineId == null) {
            db.collection("users")
                    .document(uid)
                    .collection("medicines")
                    .add(medicine)
                    .addOnSuccessListener(document -> {
                        scheduleReminder(
                                document.getId(), name, dosage,
                                time, start, end
                        );
                        Toast.makeText(this,
                                "Médicament enregistré avec succès !",
                                Toast.LENGTH_LONG).show();
                        finish();
                    })
                    .addOnFailureListener(e -> showError(e));

        } else {
            db.collection("users")
                    .document(uid)
                    .collection("medicines")
                    .document(medicineId)
                    .update(medicine)
                    .addOnSuccessListener(unused -> {
                        ReminderScheduler.cancel(this, medicineId);
                        scheduleReminder(
                                medicineId, name, dosage,
                                time, start, end
                        );
                        Toast.makeText(this,
                                "Médicament modifié avec succès !",
                                Toast.LENGTH_LONG).show();
                        finish();
                    })
                    .addOnFailureListener(e -> showError(e));
        }
    }

    private void scheduleReminder(
            String id, String name, String dosage,
            String time, String start, String end) {

        ReminderScheduler.schedule(
                this, id, name, dosage, time, start, end
        );
    }

    private boolean isValidDate(String value) {
        try {
            SimpleDateFormat format =
                    new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            format.setLenient(false);
            Date date = format.parse(value);
            return date != null && format.format(date).equals(value);
        } catch (Exception e) {
            return false;
        }
    }

    private boolean isValidTime(String value) {
        try {
            SimpleDateFormat format =
                    new SimpleDateFormat("HH:mm", Locale.US);
            format.setLenient(false);
            Date date = format.parse(value);
            return date != null && format.format(date).equals(value);
        } catch (Exception e) {
            return false;
        }
    }

    private void showError(Exception e) {
        btnSave.setEnabled(true);
        Toast.makeText(this,
                "Erreur Firebase : " + e.getMessage(),
                Toast.LENGTH_LONG).show();
    }
}
