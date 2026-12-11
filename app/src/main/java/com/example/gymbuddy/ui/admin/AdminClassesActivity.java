package com.example.gymbuddy.ui.admin;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;

import androidx.appcompat.app.AlertDialog;

import com.example.gymbuddy.R;
import com.example.gymbuddy.model.ClassStatus;
import com.example.gymbuddy.model.ClassType;
import com.example.gymbuddy.model.GymClass;
import com.example.gymbuddy.model.Result;
import com.example.gymbuddy.model.Role;
import com.example.gymbuddy.ui.BaseListActivity;
import com.example.gymbuddy.ui.Format;

import java.util.ArrayList;
import java.util.List;

/** Add, edit and cancel classes. */
public class AdminClassesActivity extends BaseListActivity {

    private List<GymClass> classes = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireRole(Role.ADMIN)) return;
        setPrimaryButton(getString(R.string.action_add_class), v -> showForm(null));
        setListTitle("All classes (tap to edit or cancel)");
        list.setOnItemClickListener((parent, view, position, id) -> showActions(classes.get(position)));
        refresh();
    }

    private void refresh() {
        classes = repo.getAllClasses();
        header.setText("Total classes: " + classes.size()
                + "\nTrainers are auto-assigned by specialty. Costs are fixed per class type.");
        List<String> rows = new ArrayList<>();
        for (GymClass c : classes) rows.add(Format.classSummary(c));
        showRows(rows);
    }

    private void showActions(GymClass gymClass) {
        boolean editable = gymClass.status != ClassStatus.CANCELLED && gymClass.status != ClassStatus.COMPLETED;
        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle(gymClass.name)
                .setMessage(Format.classSummary(gymClass))
                .setNeutralButton(R.string.action_close, null);
        if (editable) {
            builder.setPositiveButton(R.string.action_edit, (d, w) -> showForm(gymClass));
            builder.setNegativeButton(R.string.action_cancel_class, (d, w) -> confirmCancel(gymClass));
        }
        builder.show();
    }

    private void confirmCancel(GymClass gymClass) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.action_cancel_class)
                .setMessage("Cancel " + gymClass.name + "? Active members will be refunded their "
                        + Format.points(gymClass.cost()) + "-point enrollment fee.")
                .setPositiveButton(R.string.action_cancel_class, (d, w) -> {
                    Result<Void> result = repo.cancelClass(gymClass.id);
                    toast(result.isOk() ? "Class cancelled." : result.error);
                    refresh();
                })
                .setNegativeButton(R.string.action_close, null)
                .show();
    }

    /** @param existing null to add a new class. */
    private void showForm(GymClass existing) {
        View form = getLayoutInflater().inflate(R.layout.dialog_class_form, null);
        EditText name = form.findViewById(R.id.inputClassName);
        EditText description = form.findViewById(R.id.inputDescription);
        Spinner type = form.findViewById(R.id.spinnerClassType);

        String[] labels = new String[ClassType.values().length];
        for (ClassType t : ClassType.values()) {
            labels[t.ordinal()] = t.displayName + " — " + Format.points(t.enrollmentCost) + " pts";
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, labels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        type.setAdapter(adapter);

        if (existing != null) {
            name.setText(existing.name);
            description.setText(existing.description);
            type.setSelection(existing.type.ordinal());
        }

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(existing == null ? "Add class" : "Edit class")
                .setView(form)
                .setPositiveButton(R.string.action_save, null)
                .setNegativeButton(R.string.action_close, null)
                .create();
        // Override the positive button so validation errors keep the dialog open.
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            ClassType selected = ClassType.values()[type.getSelectedItemPosition()];
            String nameText = name.getText().toString();
            String descText = description.getText().toString();
            String error = existing == null
                    ? repo.addClass(nameText, selected, descText).error
                    : repo.updateClass(existing.id, nameText, selected, descText).error;
            if (error != null) {
                toast(error);
                return;
            }
            dialog.dismiss();
            refresh();
        }));
        dialog.show();
    }
}
