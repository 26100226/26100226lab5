package com.example.lab5;

import android.os.Bundle;
import android.util.Log;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private FirebaseFirestore db;

    private EditText cityInput;
    private Button deleteButton;
    private ListView cityList;

    private ArrayAdapter<String> adapter;

    private final List<String> displayList=new ArrayList<>();
    private final List<String> docIds=new ArrayList<>();

    private ListenerRegistration registration;
    private int selectedPos=-1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars=insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        db=FirebaseFirestore.getInstance();

        cityInput=findViewById(R.id.etCity);
        Button addButton=findViewById(R.id.btnAdd);
        deleteButton=findViewById(R.id.btnDelete);
        cityList=findViewById(R.id.lvCities);

        adapter=new ArrayAdapter<>(this, android.R.layout.simple_list_item_single_choice, displayList);
        cityList.setAdapter(adapter);
        cityList.setChoiceMode(ListView.CHOICE_MODE_SINGLE);

        deleteButton.setEnabled(false);

        startFirestoreListener();

        addButton.setOnClickListener(v -> addCity());

        cityList.setOnItemClickListener((parent, view, position, id) -> {
            selectedPos=position;
            cityList.setItemChecked(position, true);
            deleteButton.setEnabled(true);
        });

        deleteButton.setOnClickListener(v -> {
            if (selectedPos<0 || selectedPos>=docIds.size()) {
                Toast.makeText(this, getString(R.string.toast_select_first), Toast.LENGTH_SHORT).show();
                return;
            }

            String docId=docIds.get(selectedPos);
            String label=displayList.get(selectedPos);

            new AlertDialog.Builder(MainActivity.this)
                    .setTitle(getString(R.string.dialog_delete_title))
                    .setMessage(getString(R.string.dialog_delete_message, label))
                    .setPositiveButton(getString(android.R.string.ok), (dialog, which) -> deleteCity(docId))
                    .setNegativeButton(getString(android.R.string.cancel), null)
                    .show();
        });
    }

    private void startFirestoreListener() {
        registration=db.collection("cities")
                .orderBy("name", Query.Direction.ASCENDING)
                .addSnapshotListener((snaps, e) -> {
                    if (e!=null) {
                        Log.e("LAB5", "Listener error", e);
                        Toast.makeText(this, "Firestore error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (snaps==null) return;

                    displayList.clear();
                    docIds.clear();

                    for (DocumentSnapshot doc:snaps.getDocuments()) {
                        String name=doc.getString("name");
                        String province=doc.getString("province");
                        if (name==null) name="";
                        if (province==null) province="";

                        docIds.add(doc.getId());
                        displayList.add(name + " " + province);
                    }

                    selectedPos=-1;
                    cityList.clearChoices();
                    deleteButton.setEnabled(false);

                    adapter.notifyDataSetChanged();
                });
    }

    private void addCity() {
        String text=cityInput.getText().toString().trim();
        if (text.isEmpty()) return;

        String[] parts=text.split("\\s+");
        if (parts.length<2) {
            Toast.makeText(this, getString(R.string.toast_format_hint), Toast.LENGTH_SHORT).show();
            return;
        }

        String province=parts[parts.length-1];

        StringBuilder nameBuilder=new StringBuilder();
        for (int i=0; i<parts.length-1; i++) {
            if (i>0) nameBuilder.append(" ");
            nameBuilder.append(parts[i]);
        }
        String name=nameBuilder.toString();

        Map<String, Object> data=new HashMap<>();
        data.put("name", name);
        data.put("province", province);

        db.collection("cities")
                .add(data)
                .addOnSuccessListener(ref -> cityInput.setText(""))
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Add failed: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                );
    }

    private void deleteCity(String docId) {
        db.collection("cities")
                .document(docId)
                .delete()
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Delete failed: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                );
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (registration != null) registration.remove();
    }
}