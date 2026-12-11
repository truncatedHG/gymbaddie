package com.example.gymbuddy.ui.member;

import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.DrawableRes;

import com.example.gymbuddy.R;
import com.example.gymbuddy.model.Role;
import com.example.gymbuddy.model.User;
import com.example.gymbuddy.ui.Format;

import java.io.File;

/** Member's account details and Log out. */
public class ProfileActivity extends MemberTabActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireRole(Role.MEMBER)) return;
        setContentView(R.layout.activity_profile);
        setupTopBar(getString(R.string.title_profile));
        setupBottomNav(R.id.nav_profile);
        findViewById(R.id.buttonLogout).setOnClickListener(v -> logout());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (session.getRole() != Role.MEMBER) return;
        User member = repo.getUser(session.getUserId());
        if (member == null) {
            logout();
            return;
        }
        ((TextView) findViewById(R.id.textName)).setText(member.fullName);
        ((TextView) findViewById(R.id.textPoints)).setText(Format.points(member.points) + " pts");
        bindRow(R.id.rowUsername, R.drawable.ic_account_circle, "@" + member.username);
        bindRow(R.id.rowPhone, R.drawable.ic_info, member.phone == null ? "—" : member.phone);
        bindRow(R.id.rowAge, R.drawable.ic_person, (member.age == null ? "—" : member.age + " years old")
                + (member.gender == null ? "" : "  •  " + member.gender));
        showPhoto(findViewById(R.id.imageAvatar), member.photoPath);
    }

    private void bindRow(int rowId, @DrawableRes int icon, String text) {
        View row = findViewById(rowId);
        ((ImageView) row.findViewById(R.id.rowIcon)).setImageResource(icon);
        ((TextView) row.findViewById(R.id.rowText)).setText(text);
    }

    /** Shows a saved profile photo, keeping the default person icon if there is none. */
    static void showPhoto(ImageView view, String photoPath) {
        if (photoPath == null || !new File(photoPath).exists()) return;
        view.setImageTintList(null);
        view.setPadding(0, 0, 0, 0);
        view.setImageURI(Uri.fromFile(new File(photoPath)));
    }
}
