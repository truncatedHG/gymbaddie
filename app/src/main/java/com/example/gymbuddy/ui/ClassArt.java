package com.example.gymbuddy.ui;

import android.content.res.ColorStateList;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.core.content.ContextCompat;

import com.example.gymbuddy.R;
import com.example.gymbuddy.model.ClassStatus;
import com.example.gymbuddy.model.ClassType;

/** Artwork and colors for class types and statuses. */
public final class ClassArt {

    private ClassArt() {
    }

    @DrawableRes
    public static int icon(ClassType type) {
        switch (type) {
            case BOXING:
                return R.drawable.ic_class_boxing;
            case ZUMBA:
                return R.drawable.ic_class_zumba;
            default:
                return R.drawable.ic_class_yoga;
        }
    }

    /** Photo shown for a class type. */
    @DrawableRes
    public static int photo(ClassType type) {
        switch (type) {
            case BOXING:
                return R.drawable.boxing;
            case ZUMBA:
                return R.drawable.zumba;
            default:
                return R.drawable.yoga;
        }
    }

    /** Bright accent for a class type's icon on dark surfaces (admin lists). */
    @ColorRes
    public static int accentColor(ClassType type) {
        switch (type) {
            case BOXING:
                return R.color.gb_text;
            case ZUMBA:
                return R.color.art_neon_bottom;
            default:
                return R.color.art_sun_bottom;
        }
    }

    /** Class type icon tinted with its accent color. */
    public static void applyIcon(ImageView image, ClassType type) {
        image.setBackground(null);
        image.setImageResource(icon(type));
        image.setImageTintList(ColorStateList.valueOf(
                ContextCompat.getColor(image.getContext(), accentColor(type))));
    }

    /** Shows the class type's photo, cropped to fill the view. */
    public static void apply(ImageView image, ClassType type) {
        image.setBackground(null);
        image.setImageTintList(null);
        image.setPadding(0, 0, 0, 0);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        image.setImageResource(photo(type));
    }

    @ColorRes
    public static int statusColor(ClassStatus status) {
        switch (status) {
            case STARTED:
                return R.color.gb_status_started;
            case COMPLETED:
                return R.color.gb_status_completed;
            case CANCELLED:
                return R.color.gb_status_cancelled;
            default:
                return R.color.gb_status_not_started;
        }
    }

    /** Colors a TextView using {@code bg_chip} as a pill for {@code status}. */
    public static void styleStatusChip(TextView chip, ClassStatus status) {
        chip.setText(status.label);
        chip.setBackgroundTintList(ColorStateList.valueOf(
                ContextCompat.getColor(chip.getContext(), statusColor(status))));
        chip.setTextColor(ContextCompat.getColor(chip.getContext(), R.color.gb_on_cyan));
    }
}
