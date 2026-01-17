package com.example.emergencyalertsystem;

import android.content.Intent;
import android.os.Bundle;
import android.text.Html;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.viewpager.widget.ViewPager;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class NavigationActivity extends AppCompatActivity {
    ViewPager slideViewPager;
    LinearLayout dotIndicator;
    ViewPagerAdapter viewPagerAdapter;
    Button skipButton, nextButton;
    TextView[] dots;
    FirebaseAuth auth;
    FirebaseFirestore db;

    ViewPager.OnPageChangeListener viewPagerListener = new ViewPager.OnPageChangeListener() {

        @Override
        public void onPageScrolled(int position, float positionOffset, int positionOffsetPixels) { }

        @Override
        public void onPageSelected(int position) {
            setDotIndicator(position);
            if (position == 2) {
                nextButton.setText("Finish");
            } else {
                nextButton.setText("Next");
            }
        }

        @Override
        public void onPageScrollStateChanged(int state) { }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_navigation);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        slideViewPager = findViewById(R.id.slideViewPager);
        dotIndicator = findViewById(R.id.dotIndicator);
        nextButton = findViewById(R.id.nextButton);
        skipButton = findViewById(R.id.skipButton);

        viewPagerAdapter = new ViewPagerAdapter(this);
        slideViewPager.setAdapter(viewPagerAdapter);

        setDotIndicator(0);
        slideViewPager.addOnPageChangeListener(viewPagerListener);

        nextButton.setOnClickListener(v -> {
            int current = slideViewPager.getCurrentItem();
            if (current < viewPagerAdapter.getCount() - 1) {
                slideViewPager.setCurrentItem(current + 1, true);
            } else {
                goNextAfterOnboarding();
            }
        });

        skipButton.setOnClickListener(v -> {
            goNextAfterOnboarding();
        });
    }

    private void goNextAfterOnboarding() {
        FirebaseUser currentUser = auth.getCurrentUser();
        if (currentUser == null) {
            startActivity(new Intent(NavigationActivity.this, LoginActivity.class));
            finish();
            return;
        }

        String uid = currentUser.getUid();

        db.collection("Users").document(uid)
                .get()
                .addOnSuccessListener(userSnap -> {
                    if (!userSnap.exists()) {
                        goToMain();
                        return;
                    }

                    Boolean first = userSnap.getBoolean("isFirstLaunch");
                    boolean isFirstLaunch = (first == null) || first;

                    if (isFirstLaunch) {
                        db.collection("Users").document(uid)
                                .update("isFirstLaunch", false);
                    }
                    checkPersonalInfoAndRoute(uid);
                })
                .addOnFailureListener(e -> goToMain());
    }

    private void checkPersonalInfoAndRoute(String uid) {
        db.collection("PersonalInfo").document(uid)
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        startActivity(new Intent(NavigationActivity.this, MainUserActivity.class));
                    } else {
                        startActivity(new Intent(NavigationActivity.this, InfoStartActivity.class));
                    }
                    finish();
                })
                .addOnFailureListener(e -> goToMain());
    }

    private void goToMain() {
        startActivity(new Intent(NavigationActivity.this, MainUserActivity.class));
        finish();
    }

    public void setDotIndicator(int position) {
        dots = new TextView[3];
        dotIndicator.removeAllViews();

        for (int i = 0; i < dots.length; i++) {
            dots[i] = new TextView(this);
            dots[i].setText(Html.fromHtml("&#8226", Html.FROM_HTML_MODE_LEGACY));
            dots[i].setTextSize(30);
            dots[i].setTextColor(getResources().getColor(
                    R.color.off_white, getApplicationContext().getTheme()));
            dotIndicator.addView(dots[i]);
        }

        if (position >= 0 && position < dots.length) {
            dots[position].setTextColor(getResources().getColor(
                    R.color.dark_red, getApplicationContext().getTheme()));
        }
    }

    private int getItem(int i) {
        return slideViewPager.getCurrentItem() + i;
    }
}
