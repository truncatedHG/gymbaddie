package com.example.gymbuddy.ui.member;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.example.gymbuddy.R;
import com.example.gymbuddy.model.Enrollment;
import com.example.gymbuddy.model.GymRules;
import com.example.gymbuddy.ui.ClassArt;
import com.example.gymbuddy.ui.Format;
import com.google.android.material.progressindicator.LinearProgressIndicator;

/** Inflates and binds {@code item_enrollment.xml}. */
final class EnrollmentCards {

    private EnrollmentCards() {
    }

    static View create(ViewGroup parent, Enrollment e, boolean showDetails) {
        View card = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_enrollment, parent, false);

        ClassArt.apply(card.findViewById(R.id.imageClass), e.classType);
        ((TextView) card.findViewById(R.id.textClassName)).setText(e.className);
        ClassArt.styleStatusChip(card.findViewById(R.id.textStatus), e.classStatus);
        ((TextView) card.findViewById(R.id.textProgress)).setText(parent.getContext().getString(
                R.string.progress_value, e.classSessionsCompleted, GymRules.SESSIONS_PER_CLASS));

        LinearProgressIndicator progress = card.findViewById(R.id.progressClass);
        progress.setMax(GymRules.SESSIONS_PER_CLASS);
        progress.setProgress(e.classSessionsCompleted);

        if (showDetails) {
            TextView subtitle = card.findViewById(R.id.textSubtitle);
            subtitle.setText("Attended " + e.sessionsAttended + " session"
                    + (e.sessionsAttended == 1 ? "" : "s") + "  •  Trainer: " + Format.trainer(e.trainerName));
            subtitle.setVisibility(View.VISIBLE);
        }
        return card;
    }
}
