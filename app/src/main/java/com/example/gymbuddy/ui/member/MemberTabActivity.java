package com.example.gymbuddy.ui.member;

import android.content.Intent;

import androidx.annotation.IdRes;

import com.example.gymbuddy.R;
import com.example.gymbuddy.ui.BaseActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/**
 * Member screens that show the bottom navigation bar. The back stack is kept as
 * [Dashboard, current tab] so Back from any tab returns Home.
 */
public abstract class MemberTabActivity extends BaseActivity {

    /** Call after setContentView with the id of this screen's tab. */
    protected void setupBottomNav(@IdRes int selectedItem) {
        BottomNavigationView nav = findViewById(R.id.bottomNav);
        nav.setSelectedItemId(selectedItem);
        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == selectedItem) return true;
            openTab(id);
            return false; // the new screen highlights its own tab
        });
    }

    /** Whether this screen is the member's home (root) screen. */
    protected boolean isHome() {
        return false;
    }

    protected void openTab(@IdRes int id) {
        Intent intent;
        if (id == R.id.nav_home) {
            startActivity(new Intent(this, MemberDashboardActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
            return;
        } else if (id == R.id.nav_classes) {
            intent = new Intent(this, ClassBrowseActivity.class);
        } else if (id == R.id.nav_my_classes) {
            intent = MemberClassesActivity.intent(this, false);
        } else if (id == R.id.nav_history) {
            intent = MemberClassesActivity.intent(this, true);
        } else {
            intent = new Intent(this, ProfileActivity.class);
        }
        startActivity(intent);
        if (!isHome()) finish();
    }
}
