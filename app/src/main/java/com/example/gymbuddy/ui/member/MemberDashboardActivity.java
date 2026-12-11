package com.example.gymbuddy.ui.member;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.IdRes;
import androidx.annotation.StringRes;

import com.example.gymbuddy.R;
import com.example.gymbuddy.model.Enrollment;
import com.example.gymbuddy.model.Role;
import com.example.gymbuddy.model.User;
import com.example.gymbuddy.ui.Format;

/** Greeting, points balance, quick actions and current (active) enrollments. */
public class MemberDashboardActivity extends MemberTabActivity {

    private TextView greeting;
    private TextView points;
    private LinearLayout enrollmentContainer;
    private View emptyEnrollments;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireRole(Role.MEMBER)) return;
        setContentView(R.layout.activity_member_home);

        setupDashboardTopBar("");
        setTopBarEnd(R.drawable.ic_account_circle, getString(R.string.action_profile),
                v -> openTab(R.id.nav_profile));
        setupBottomNav(R.id.nav_home);

        greeting = findViewById(R.id.textGreeting);
        points = findViewById(R.id.textPoints);
        enrollmentContainer = findViewById(R.id.enrollmentContainer);
        emptyEnrollments = findViewById(R.id.emptyEnrollments);

        bindQuickAction(R.id.quickViewClasses, R.drawable.ic_fitness_center, R.string.quick_view_classes,
                R.id.nav_classes);
        bindQuickAction(R.id.quickEnroll, R.drawable.ic_add, R.string.quick_enroll, R.id.nav_classes);
        bindQuickAction(R.id.quickProgress, R.drawable.ic_bar_chart, R.string.quick_progress,
                R.id.nav_my_classes);
        bindQuickAction(R.id.quickHistory, R.drawable.ic_history, R.string.quick_history, R.id.nav_history);
        findViewById(R.id.buttonBrowse).setOnClickListener(v -> openTab(R.id.nav_classes));
    }

    @Override
    protected boolean isHome() {
        return true;
    }

    private void bindQuickAction(@IdRes int tileId, @DrawableRes int icon, @StringRes int label, @IdRes int tab) {
        View tile = findViewById(tileId);
        ((ImageView) tile.findViewById(R.id.quickIcon)).setImageResource(icon);
        ((TextView) tile.findViewById(R.id.quickLabel)).setText(label);
        tile.setContentDescription(getString(label).replace('\n', ' '));
        tile.setOnClickListener(v -> openTab(tab));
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
        greeting.setText(getString(R.string.greeting, firstName(member.fullName)));
        points.setText(Format.points(member.points));

        enrollmentContainer.removeAllViews();
        for (Enrollment e : repo.getMemberEnrollments(member.id)) {
            if (e.status != Enrollment.Status.ACTIVE) continue;
            View card = EnrollmentCards.create(enrollmentContainer, e, false);
            card.setOnClickListener(v -> openTab(R.id.nav_my_classes));
            enrollmentContainer.addView(card);
        }
        emptyEnrollments.setVisibility(enrollmentContainer.getChildCount() == 0 ? View.VISIBLE : View.GONE);
    }

    private static String firstName(String fullName) {
        String trimmed = fullName == null ? "" : fullName.trim();
        int space = trimmed.indexOf(' ');
        return space > 0 ? trimmed.substring(0, space) : trimmed;
    }
}
