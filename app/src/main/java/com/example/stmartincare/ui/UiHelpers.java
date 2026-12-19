package com.example.stmartincare.ui;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.text.InputType;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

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

    public static Button makeActionButton(Context ctx, String label, Runnable onClick) {
        Button btn = new Button(ctx);
        btn.setText(label);
        btn.setAllCaps(false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(ctx, 8);
        btn.setLayoutParams(lp);
        btn.setOnClickListener(v -> onClick.run());
        return btn;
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
