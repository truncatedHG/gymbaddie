package com.example.gymbuddy.ui.member;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.gymbuddy.R;
import com.example.gymbuddy.model.GymClass;
import com.example.gymbuddy.model.Role;
import com.example.gymbuddy.ui.ClassArt;
import com.example.gymbuddy.ui.Format;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Class catalog: one card per available class, with a name filter behind the search icon. */
public class ClassBrowseActivity extends MemberTabActivity {

    private LinearLayout container;
    private TextView empty;
    private View searchLayout;
    private EditText search;
    private List<GymClass> classes = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireRole(Role.MEMBER)) return;
        setContentView(R.layout.activity_classes);
        setupTopBar(getString(R.string.title_classes));
        setTopBarEnd(R.drawable.ic_search, getString(R.string.action_search), v -> toggleSearch());
        setupBottomNav(R.id.nav_classes);

        container = findViewById(R.id.classContainer);
        empty = findViewById(R.id.textEmpty);
        searchLayout = findViewById(R.id.searchLayout);
        search = findViewById(R.id.inputSearch);
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                render();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (session.getRole() != Role.MEMBER) return;
        classes = repo.getAvailableClasses();
        render();
    }

    private void toggleSearch() {
        InputMethodManager imm = getSystemService(InputMethodManager.class);
        if (searchLayout.getVisibility() == View.VISIBLE) {
            search.setText("");
            searchLayout.setVisibility(View.GONE);
            imm.hideSoftInputFromWindow(search.getWindowToken(), 0);
        } else {
            searchLayout.setVisibility(View.VISIBLE);
            search.requestFocus();
            imm.showSoftInput(search, InputMethodManager.SHOW_IMPLICIT);
        }
    }

    private void render() {
        String query = search.getText().toString().trim().toLowerCase(Locale.getDefault());
        container.removeAllViews();
        LayoutInflater inflater = getLayoutInflater();
        for (GymClass c : classes) {
            if (!query.isEmpty()
                    && !c.name.toLowerCase(Locale.getDefault()).contains(query)
                    && !c.type.displayName.toLowerCase(Locale.getDefault()).contains(query)) {
                continue;
            }
            View card = inflater.inflate(R.layout.item_class, container, false);
            ClassArt.apply(card.findViewById(R.id.imageClass), c.type);
            ((TextView) card.findViewById(R.id.textClassName)).setText(c.name);
            ((TextView) card.findViewById(R.id.textDescription)).setText(c.description);
            ((TextView) card.findViewById(R.id.textPoints)).setText(
                    getString(R.string.points_value, Format.points(c.cost())));
            View.OnClickListener open = v -> startActivity(ClassDetailsActivity.intent(this, c.id));
            card.findViewById(R.id.buttonDetails).setOnClickListener(open);
            card.setOnClickListener(open);
            container.addView(card);
        }
        empty.setVisibility(container.getChildCount() == 0 ? View.VISIBLE : View.GONE);
    }
}
