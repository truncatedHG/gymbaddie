package com.example.gymbuddy.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;

import com.example.gymbuddy.R;

import java.util.List;

/** Basic screen backed by {@code activity_list.xml}: header text, two buttons, and a list. */
public abstract class BaseListActivity extends BaseActivity {

    protected TextView header;
    protected TextView listTitle;
    protected Button primaryButton;
    protected Button secondaryButton;
    protected ListView list;
    private TextView empty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_list);
        header = findViewById(R.id.textHeader);
        listTitle = findViewById(R.id.textListTitle);
        primaryButton = findViewById(R.id.buttonPrimary);
        secondaryButton = findViewById(R.id.buttonSecondary);
        list = findViewById(R.id.list);
        empty = findViewById(R.id.textEmpty);
        list.setEmptyView(empty);
    }

    protected void setPrimaryButton(String label, View.OnClickListener onClick) {
        primaryButton.setText(label);
        primaryButton.setOnClickListener(onClick);
        primaryButton.setVisibility(View.VISIBLE);
    }

    protected void setSecondaryButton(String label, View.OnClickListener onClick) {
        secondaryButton.setText(label);
        secondaryButton.setOnClickListener(onClick);
        secondaryButton.setVisibility(View.VISIBLE);
    }

    protected void setListTitle(String title) {
        listTitle.setText(title);
        listTitle.setVisibility(View.VISIBLE);
    }

    protected void showRows(List<String> rows) {
        list.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, rows));
    }
}
