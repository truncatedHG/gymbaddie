package com.example.gymbuddy.ui.member;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.example.gymbuddy.R;
import com.example.gymbuddy.model.GymClass;
import com.example.gymbuddy.model.GymRules;
import com.example.gymbuddy.model.Result;
import com.example.gymbuddy.model.Role;
import com.example.gymbuddy.model.User;
import com.example.gymbuddy.ui.BaseActivity;
import com.example.gymbuddy.ui.ClassArt;
import com.example.gymbuddy.ui.Format;

/** Full class info with an Enroll button and the member's balance after enrolling. */
public class ClassDetailsActivity extends BaseActivity {

    private static final String EXTRA_CLASS_ID = "class_id";

    public static Intent intent(Context context, long classId) {
        return new Intent(context, ClassDetailsActivity.class).putExtra(EXTRA_CLASS_ID, classId);
    }

    private long classId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireRole(Role.MEMBER)) return;
        setContentView(R.layout.activity_class_details);
        setupTopBar(getString(R.string.title_class_details));
        classId = getIntent().getLongExtra(EXTRA_CLASS_ID, -1);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (session.getRole() != Role.MEMBER) return;
        GymClass gymClass = repo.getClass(classId);
        User member = repo.getUser(session.getUserId());
        if (gymClass == null || member == null) {
            toast("Class not found.");
            finish();
            return;
        }

        ClassArt.apply(findViewById(R.id.imageHero), gymClass.type);
        ((TextView) findViewById(R.id.textClassName)).setText(gymClass.name);
        ClassArt.styleStatusChip(findViewById(R.id.textStatus), gymClass.status);
        ((TextView) findViewById(R.id.textDescription)).setText(gymClass.description);
        ((TextView) findViewById(R.id.textPoints)).setText(
                getString(R.string.points_value, Format.points(gymClass.cost())));

        bindRow(R.id.rowTrainer, R.drawable.ic_person,
                getString(R.string.trainer_value, Format.trainer(gymClass.trainerName)));
        bindRow(R.id.rowSessions, R.drawable.ic_event,
                getString(R.string.sessions_value, GymRules.SESSIONS_PER_CLASS));
        bindRow(R.id.rowMembers, R.drawable.ic_group,
                getString(R.string.min_members_value, GymRules.MIN_MEMBERS_TO_START)
                        + "  (" + gymClass.enrolledCount + " enrolled)");

        int after = member.points - gymClass.cost();
        TextView balance = findViewById(R.id.textBalanceAfter);
        balance.setText(after >= 0
                ? getString(R.string.points_value, Format.points(after))
                : "Not enough points (" + Format.points(member.points) + " available)");
        balance.setTextColor(ContextCompat.getColor(this, after >= 0 ? R.color.gb_cyan : R.color.gb_error));

        Button enroll = findViewById(R.id.buttonEnroll);
        enroll.setEnabled(after >= 0);
        enroll.setOnClickListener(v -> confirmEnroll(gymClass));
    }

    private void bindRow(int rowId, @DrawableRes int icon, String text) {
        View row = findViewById(rowId);
        ((ImageView) row.findViewById(R.id.rowIcon)).setImageResource(icon);
        ((TextView) row.findViewById(R.id.rowText)).setText(text);
    }

    private void confirmEnroll(GymClass gymClass) {
        new AlertDialog.Builder(this)
                .setTitle("Enroll in " + gymClass.name + "?")
                .setMessage(Format.points(gymClass.cost()) + " points will be deducted from your balance.")
                .setPositiveButton(R.string.action_enroll, (d, w) -> enroll(gymClass))
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void enroll(GymClass gymClass) {
        Result<Integer> result = repo.enroll(session.getUserId(), gymClass.id);
        if (!result.isOk()) {
            toast(result.error);
            return;
        }
        toast("Enrolled in " + gymClass.name + ". New balance: " + Format.points(result.value) + " points.");
        finish();
    }
}
