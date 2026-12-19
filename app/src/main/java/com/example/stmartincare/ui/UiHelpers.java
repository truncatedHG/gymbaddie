package com.example.stmartincare.ui;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.example.stmartincare.R;

import com.example.stmartincare.data.SessionManager;
import com.example.stmartincare.model.HospitalRules;
import com.example.stmartincare.model.Role;
import com.example.stmartincare.service.BookingAssistant;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Shared dialog, navigation, and formatting helpers for the user-testing UI. */
public final class UiHelpers {

    private UiHelpers() {
    }

    public static void configureAuthScreen(AppCompatActivity activity, View root) {
        if (activity.getSupportActionBar() != null) {
            activity.getSupportActionBar().hide();
        }
        WindowCompat.setDecorFitsSystemWindows(activity.getWindow(), false);

        int initialLeft = root.getPaddingLeft();
        int initialTop = root.getPaddingTop();
        int initialRight = root.getPaddingRight();
        int initialBottom = root.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            Insets systemBars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets ime = windowInsets.getInsets(WindowInsetsCompat.Type.ime());
            view.setPadding(initialLeft + systemBars.left, initialTop + systemBars.top,
                    initialRight + systemBars.right,
                    initialBottom + Math.max(systemBars.bottom, ime.bottom));
            return windowInsets;
        });

        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(activity.getWindow(), root);
        controller.setAppearanceLightStatusBars(true);
        controller.setAppearanceLightNavigationBars(true);
    }

    public static String todayIso() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    public static void toast(Context ctx, String msg) {
        Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show();
    }

    public static void alert(Context ctx, String title, String message) {
        new AlertDialog.Builder(ctx)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("OK", null)
                .show();
    }

    public static void showEmergencyAlert(Context ctx, String message) {
        new AlertDialog.Builder(ctx)
                .setTitle("EMERGENCY ROOM (ER) NOTICE")
                .setMessage(message + "\n\n" + HospitalRules.ASSISTANT_DISCLAIMER)
                .setPositiveButton("Understood", null)
                .show();
    }

    /** Shows the 6-step booking guide + interactive symptom/reason screening assistant. */
    public static void showBookingGuideDialog(Context ctx) {
        StringBuilder sb = new StringBuilder();
        for (BookingAssistant.GuideStep step : BookingAssistant.getStepByStepGuide()) {
            sb.append(step.stepNumber).append(". ").append(step.title).append("\n")
                    .append(step.instruction).append("\n")
                    .append("Tip: ").append(step.tip).append("\n\n");
        }
        sb.append(HospitalRules.ASSISTANT_DISCLAIMER);

        new AlertDialog.Builder(ctx)
                .setTitle("Booking Guide & ER Check")
                .setMessage(sb.toString())
                .setPositiveButton("Check Symptoms / Reason", (d, w) -> showAssistantCheckDialog(ctx))
                .setNegativeButton("Close", null)
                .show();
    }

    public static void showAssistantCheckDialog(Context ctx) {
        EditText input = makeEditText(ctx, "Describe reason or symptoms...", InputType.TYPE_CLASS_TEXT);
        new AlertDialog.Builder(ctx)
                .setTitle("Rule-Based Assistant Screening")
                .setView(wrapPadding(ctx, input))
                .setPositiveButton("Check", (d, w) -> {
                    BookingAssistant.AssistantResponse resp =
                            BookingAssistant.screenInput(input.getText().toString());
                    if (resp.isEmergency) {
                        showEmergencyAlert(ctx, resp.message);
                    } else {
                        String msg = resp.message
                                + (resp.suggestedService != null ? "\n\nSuggested: " + resp.suggestedService : "")
                                + "\n\nNext: " + resp.nextStepHint
                                + "\n\n" + resp.disclaimer;
                        alert(ctx, "Assistant Guidance", msg);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    public interface TextCallback {
        void onSubmit(String value);
    }

    public static void promptText(Context ctx, String title, String hint, String prefill, TextCallback cb) {
        EditText et = makeEditText(ctx, hint, InputType.TYPE_CLASS_TEXT);
        if (prefill != null) et.setText(prefill);
        new AlertDialog.Builder(ctx)
                .setTitle(title)
                .setView(wrapPadding(ctx, et))
                .setPositiveButton("OK", (d, w) -> cb.onSubmit(et.getText().toString()))
                .setNegativeButton("Cancel", null)
                .show();
    }

    public static LinearLayout makeForm(Context ctx) {
        LinearLayout form = new LinearLayout(ctx);
        form.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(ctx, 16);
        form.setPadding(pad, pad / 2, pad, pad / 2);
        return form;
    }

    public static ScrollView scrollWrap(Context ctx, LinearLayout content) {
        ScrollView sv = new ScrollView(ctx);
        sv.addView(content);
        return sv;
    }

    public static EditText makeEditText(Context ctx, String hint, int inputType) {
        EditText et = new EditText(ctx);
        et.setHint(hint);
        et.setInputType(inputType);
        return et;
    }

    public static TextView makeLabel(Context ctx, String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setPadding(0, dp(ctx, 8), 0, dp(ctx, 2));
        return tv;
    }

    public static Spinner makeSpinner(Context ctx, List<String> items) {
        Spinner spinner = new Spinner(ctx);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                ctx, android.R.layout.simple_spinner_dropdown_item, items);
        spinner.setAdapter(adapter);
        return spinner;
    }

    public static View makeActionButton(Context ctx, String label, Runnable onClick) {
        MaterialCardView card = new MaterialCardView(ctx);
        card.setCardBackgroundColor(ctx.getColor(R.color.surface_white));
        card.setRadius(dp(ctx, 14));
        card.setStrokeColor(ctx.getColor(R.color.green_stroke));
        card.setStrokeWidth(dp(ctx, 1));
        card.setCardElevation(dp(ctx, 2));
        card.setClickable(true);
        card.setFocusable(true);
        card.setOnClickListener(v -> onClick.run());

        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(dp(ctx, 10), dp(ctx, 12), dp(ctx, 10), dp(ctx, 12));

        RelativeLayout iconCircle = new RelativeLayout(ctx);
        int circleSize = dp(ctx, 44);
        LinearLayout.LayoutParams circleLp = new LinearLayout.LayoutParams(circleSize, circleSize);
        circleLp.gravity = Gravity.CENTER_HORIZONTAL;
        iconCircle.setLayoutParams(circleLp);

        GradientDrawable circleBg = new GradientDrawable();
        circleBg.setShape(GradientDrawable.OVAL);
        circleBg.setColor(ctx.getColor(R.color.green_container));
        iconCircle.setBackground(circleBg);

        ImageView iconView = new ImageView(ctx);
        int iconDrawableId = R.drawable.ic_stethoscope;
        String lower = label.toLowerCase(Locale.US);
        if (lower.contains("book") || lower.contains("request") || lower.contains("submit")) {
            iconDrawableId = R.drawable.ic_calendar_add;
        } else if (lower.contains("track") || lower.contains("queue")) {
            iconDrawableId = R.drawable.ic_queue_track;
        } else if (lower.contains("my appointment") || lower.contains("patient list") || lower.contains("appointments")) {
            iconDrawableId = R.drawable.ic_calendar_check;
        } else if (lower.contains("notification")) {
            iconDrawableId = R.drawable.ic_bell;
        } else if (lower.contains("guide") || lower.contains("assistant") || lower.contains("screening") || lower.contains("check")) {
            iconDrawableId = R.drawable.ic_robot_assistant;
        } else if (lower.contains("service")) {
            iconDrawableId = R.drawable.ic_stethoscope;
        }

        iconView.setImageResource(iconDrawableId);
        int iconSize = dp(ctx, 24);
        RelativeLayout.LayoutParams iconLp = new RelativeLayout.LayoutParams(iconSize, iconSize);
        iconLp.addRule(RelativeLayout.CENTER_IN_PARENT);
        iconView.setLayoutParams(iconLp);
        iconCircle.addView(iconView);

        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextColor(ctx.getColor(R.color.text_primary));
        tv.setTextSize(12f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tvLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        tvLp.topMargin = dp(ctx, 8);
        tv.setLayoutParams(tvLp);

        box.addView(iconCircle);
        box.addView(tv);
        card.addView(box);

        GridLayout.LayoutParams glp = new GridLayout.LayoutParams();
        glp.width = 0;
        glp.height = GridLayout.LayoutParams.WRAP_CONTENT;
        glp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
        glp.setMargins(dp(ctx, 4), dp(ctx, 4), dp(ctx, 4), dp(ctx, 4));
        card.setLayoutParams(glp);

        return card;
    }

    public static LinearLayout wrapPadding(Context ctx, android.view.View child) {
        LinearLayout box = makeForm(ctx);
        box.addView(child);
        return box;
    }

    public static int dp(Context ctx, int value) {
        return Math.round(value * ctx.getResources().getDisplayMetrics().density);
    }

    public static void routeByRole(Context ctx, Role role) {
        Class<?> target;
        switch (role) {
            case ADMIN:
                target = AdminDashboardActivity.class;
                break;
            case STAFF:
                target = StaffDashboardActivity.class;
                break;
            case DOCTOR:
                target = DoctorDashboardActivity.class;
                break;
            case PATIENT:
            default:
                target = PatientDashboardActivity.class;
                break;
        }
        Intent intent = new Intent(ctx, target);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        ctx.startActivity(intent);
    }

    public static void logout(Context ctx) {
        new SessionManager(ctx).logout();
        Intent intent = new Intent(ctx, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        ctx.startActivity(intent);
    }
}
