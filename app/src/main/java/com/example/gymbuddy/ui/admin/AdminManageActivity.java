package com.example.gymbuddy.ui.admin;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.example.gymbuddy.R;
import com.example.gymbuddy.model.ClassStatus;
import com.example.gymbuddy.model.ClassType;
import com.example.gymbuddy.model.GymClass;
import com.example.gymbuddy.model.Result;
import com.example.gymbuddy.model.Role;
import com.example.gymbuddy.model.User;
import com.example.gymbuddy.ui.BaseActivity;
import com.example.gymbuddy.ui.ClassArt;
import com.example.gymbuddy.ui.Format;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.tabs.TabLayout;

/** Classes tab (add / edit / cancel) and Trainers tab (add / activate / deactivate). */
public class AdminManageActivity extends BaseActivity {

    private static final String STATE_TAB = "tab";

    private TabLayout tabs;
    private LinearLayout container;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireRole(Role.ADMIN)) return;
        setContentView(R.layout.activity_admin_manage);
        setupTopBar(getString(R.string.title_manage));

        container = findViewById(R.id.rowContainer);
        tabs = findViewById(R.id.tabs);
        if (savedInstanceState != null) {
            TabLayout.Tab tab = tabs.getTabAt(savedInstanceState.getInt(STATE_TAB, 0));
            if (tab != null) tab.select();
        }
        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                refresh();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });

        findViewById(R.id.buttonAddTrainer).setOnClickListener(
                v -> startActivity(new Intent(this, AddTrainerActivity.class)));
        findViewById(R.id.buttonAddClass).setOnClickListener(v -> showClassForm(null));
        findViewById(R.id.buttonCancel).setOnClickListener(v -> finish());
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (tabs != null) outState.putInt(STATE_TAB, tabs.getSelectedTabPosition());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (session.getRole() != Role.ADMIN) return;
        refresh();
    }

    private void refresh() {
        container.removeAllViews();
        if (tabs.getSelectedTabPosition() == 1) {
            showTrainers();
        } else {
            showClasses();
        }
        if (container.getChildCount() == 0) {
            TextView empty = new TextView(this);
            empty.setTextAppearance(R.style.TextAppearance_GymBuddy_Body);
            empty.setText(R.string.empty_list);
            container.addView(empty);
        }
    }

    // ---------------------------------------------------------------------------------
    // Classes
    // ---------------------------------------------------------------------------------

    private void showClasses() {
        for (GymClass c : repo.getAllClasses()) {
            View row = inflateRow(c.name, c.status.label + "  •  " + Format.trainer(c.trainerName)
                    + "  •  " + c.enrolledCount + " members");
            ClassArt.applyIcon(row.findViewById(R.id.rowIcon), c.type);

            boolean editable = c.status != ClassStatus.CANCELLED && c.status != ClassStatus.COMPLETED;
            Button edit = row.findViewById(R.id.buttonEdit);
            Button deactivate = row.findViewById(R.id.buttonToggle);
            edit.setVisibility(editable ? View.VISIBLE : View.GONE);
            deactivate.setVisibility(editable ? View.VISIBLE : View.GONE);
            edit.setOnClickListener(v -> showClassForm(c));
            deactivate.setOnClickListener(v -> confirmCancelClass(c));
        }
    }

    private void confirmCancelClass(GymClass gymClass) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.action_cancel_class)
                .setMessage("Cancel " + gymClass.name + "? This can't be undone. Active members will be "
                        + "refunded their " + Format.points(gymClass.cost()) + "-point enrollment fee.")
                .setPositiveButton(R.string.action_cancel_class, (d, w) -> {
                    Result<Void> result = repo.cancelClass(gymClass.id);
                    toast(result.isOk() ? "Class cancelled." : result.error);
                    refresh();
                })
                .setNegativeButton(R.string.action_close, null)
                .show();
    }

    /** @param existing null to add a new class. */
    private void showClassForm(GymClass existing) {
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

    // ---------------------------------------------------------------------------------
    // Trainers
    // ---------------------------------------------------------------------------------

    private void showTrainers() {
        for (User t : repo.getTrainers()) {
            View row = inflateRow(t.fullName, t.specialty.specialty + "  •  " + Format.points(t.points)
                    + " pts" + (t.active ? "" : "  •  DEACTIVATED"));
            ImageView icon = row.findViewById(R.id.rowIcon);
            icon.setImageResource(R.drawable.ic_person);
            icon.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(this,
                    t.active ? R.color.gb_cyan : R.color.gb_text_disabled)));

            row.findViewById(R.id.buttonEdit).setVisibility(View.GONE);
            MaterialButton toggle = row.findViewById(R.id.buttonToggle);
            toggle.setText(t.active ? R.string.action_deactivate : R.string.action_activate);
            int color = ContextCompat.getColor(this, t.active ? R.color.gb_error : R.color.gb_cyan);
            toggle.setTextColor(color);
            toggle.setStrokeColor(ColorStateList.valueOf(color));
            toggle.setOnClickListener(v -> confirmToggleTrainer(t));
        }
    }

    private void confirmToggleTrainer(User trainer) {
        boolean activate = !trainer.active;
        String message = activate
                ? "Reactivate " + trainer.fullName + "? They will be able to log in again."
                : "Deactivate " + trainer.fullName + "? They won't be able to log in, and their running "
                + "classes will be reassigned to another " + trainer.specialty.specialty + " trainer if one exists.";
        new AlertDialog.Builder(this)
                .setTitle(activate ? R.string.action_activate : R.string.action_deactivate)
                .setMessage(message)
                .setPositiveButton(activate ? R.string.action_activate : R.string.action_deactivate, (d, w) -> {
                    Result<Void> result = repo.setTrainerActive(trainer.id, activate);
                    if (!result.isOk()) toast(result.error);
                    refresh();
                })
                .setNegativeButton(R.string.action_close, null)
                .show();
    }

    // ---------------------------------------------------------------------------------

    private View inflateRow(String title, String subtitle) {
        View row = getLayoutInflater().inflate(R.layout.item_manage_row, container, false);
        ((TextView) row.findViewById(R.id.rowTitle)).setText(title);
        ((TextView) row.findViewById(R.id.rowSubtitle)).setText(subtitle);
        container.addView(row);
        return row;
    }
}
