package com.example.gymbuddy.ui;

import android.content.Context;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;

import androidx.core.content.ContextCompat;

import com.example.gymbuddy.R;

import java.text.DateFormat;
import java.util.Date;
import java.util.Locale;

/** Small text helpers shared by the screens. */
public final class Format {

    private Format() {
    }

    public static String points(int points) {
        return String.format(Locale.getDefault(), "%,d", points);
    }

    public static String dateTime(long millis) {
        return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(new Date(millis));
    }

    public static String trainer(String trainerName) {
        return trainerName == null ? "Unassigned" : trainerName;
    }

    /** Colors every occurrence of {@code token} in {@code text} with the brand cyan. */
    public static CharSequence highlight(Context context, String text, String token) {
        SpannableString spannable = new SpannableString(text);
        if (token.isEmpty()) return spannable;
        int color = ContextCompat.getColor(context, R.color.gb_cyan);
        for (int i = text.indexOf(token); i >= 0; i = text.indexOf(token, i + token.length())) {
            spannable.setSpan(new ForegroundColorSpan(color), i, i + token.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return spannable;
    }
}
