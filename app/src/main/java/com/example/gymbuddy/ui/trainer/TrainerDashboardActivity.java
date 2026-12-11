package com.example.gymbuddy.ui.trainer;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.gymbuddy.R;
import com.example.gymbuddy.model.GymClass;
import com.example.gymbuddy.model.GymRules;
import com.example.gymbuddy.model.Role;
import com.example.gymbuddy.model.User;
import com.example.gymbuddy.ui.BaseActivity;
import com.example.gymbuddy.ui.ClassArt;
import com.example.gymbuddy.ui.Format;

import java.io.File;

/** Trainer Panel: profile with earned points and the trainer's auto-assigned classes. */
public class TrainerDashboardActivity extends BaseActivity {

    private LinearLayout container;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireRole(Role.TRAINER)) return;
        setContentView(R.layout.activity_trainer_dashboard);
        setupDashboardTopBar(getString(R.string.title_trainer_panel));
        container = findViewById(R.id.classContainer);

        String points = String.valueOf(GymRules.POINTS_PER_SESSION);
        ((TextView) findViewById(R.id.infoNote).findViewById(R.id.noteText)).setText(Format.highlight(this,
                getString(R.string.note_trainer_points, GymRules.POINTS_PER_SESSION), points));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (session.getRole() != Role.TRAINER) return;
        User trainer = repo.getUser(session.getUserId());
        if (trainer == null || !trainer.active) {
            toast("This account is no longer active.");
            logout();
            return;
        }
        ((TextView) findViewById(R.id.textName)).setText(trainer.fullName);
        ((TextView) findViewById(R.id.textPoints)).setText(Format.points(trainer.points) + " pts");
        ((TextView) findViewById(R.id.textSpecialty)).setText(trainer.specialty.specialty + " trainer");
        showPhoto(findViewById(R.id.imageAvatar), trainer.photoPath);

        container.removeAllViews();
        LayoutInflater inflater = getLayoutInflater();
        for (GymClass c : repo.getTrainerClasses(trainer.id)) {
            View row = inflater.inflate(R.layout.item_assigned_class, container, false);
            ClassArt.apply(row.findViewById(R.id.imageClass), c.type);
            ((TextView) row.findViewById(R.id.textClassName)).setText(c.name);
            ((TextView) row.findViewById(R.id.textMembers)).setText(
                    getString(R.string.enrolled_value, c.enrolledCount));
            ClassArt.styleStatusChip(row.findViewById(R.id.textStatus), c.status);
            row.setOnClickListener(v -> startActivity(new Intent(this, TrainerClassActivity.class)
                    .putExtra(TrainerClassActivity.EXTRA_CLASS_ID, c.id)));
            container.addView(row);
        }
        findViewById(R.id.textEmpty).setVisibility(container.getChildCount() == 0 ? View.VISIBLE : View.GONE);
    }

    private static void showPhoto(ImageView view, String photoPath) {
        if (photoPath == null || !new File(photoPath).exists()) return;
        view.setImageTintList(null);
        view.setPadding(0, 0, 0, 0);
        view.setImageURI(Uri.fromFile(new File(photoPath)));
    }
}
