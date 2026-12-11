package com.example.gymbuddy.ui;

import android.net.Uri;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;

import com.example.gymbuddy.R;
import com.example.gymbuddy.data.PhotoStore;

import java.io.File;

/** Common form behaviour for member registration and Add Trainer (incl. optional photo). */
public abstract class AccountFormActivity extends BaseActivity {

    protected EditText fullName;
    protected EditText username;
    protected EditText password;
    protected Button submit;
    protected String photoPath;
    private ImageView photo;

    private final ActivityResultLauncher<PickVisualMediaRequest> pickPhoto =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), this::onPhotoPicked);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_account_form);
        fullName = findViewById(R.id.inputFullName);
        username = findViewById(R.id.inputUsername);
        password = findViewById(R.id.inputPassword);
        submit = findViewById(R.id.buttonSubmit);
        photo = findViewById(R.id.imagePhoto);

        findViewById(R.id.buttonPhoto).setOnClickListener(v -> pickPhoto.launch(
                new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build()));
        submit.setOnClickListener(v -> onSubmit());
    }

    protected abstract void onSubmit();

    private void onPhotoPicked(Uri uri) {
        if (uri == null) return;
        String saved = PhotoStore.save(this, uri);
        if (saved == null) {
            toast("Couldn't load that photo.");
            return;
        }
        photoPath = saved;
        photo.setImageTintList(null);
        photo.setPadding(0, 0, 0, 0);
        photo.setImageURI(Uri.fromFile(new File(saved)));
    }

    protected static void bindSpinner(Spinner spinner, String[] values) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(spinner.getContext(),
                android.R.layout.simple_spinner_item, values);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
    }

    protected static String text(EditText input) {
        return input.getText().toString();
    }
}
