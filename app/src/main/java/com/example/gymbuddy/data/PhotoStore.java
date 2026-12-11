package com.example.gymbuddy.data;

import android.content.Context;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.UUID;

/** Copies picked profile photos into app-private storage so the saved path stays valid. */
public final class PhotoStore {

    private PhotoStore() {
    }

    /** @return absolute path of the copy, or null if the copy failed. */
    public static String save(Context context, Uri source) {
        File dir = new File(context.getFilesDir(), "photos");
        if (!dir.exists() && !dir.mkdirs()) return null;
        File target = new File(dir, UUID.randomUUID() + ".jpg");
        try (InputStream in = context.getContentResolver().openInputStream(source);
             OutputStream out = new FileOutputStream(target)) {
            if (in == null) return null;
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) out.write(buffer, 0, read);
            return target.getAbsolutePath();
        } catch (IOException e) {
            return null;
        }
    }
}
