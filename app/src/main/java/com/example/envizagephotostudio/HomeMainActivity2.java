package com.example.envizagephotostudio;

import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

public class HomeMainActivity2 extends AppCompatActivity {
    View inputDetail, admin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home_main2);

        // Match the status bar to the top of the header gradient
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            getWindow().setStatusBarColor(Color.parseColor("#4A2C63"));
        }

        // The whole card is tappable, not just the icon
        inputDetail = findViewById(R.id.cardInput);
        admin = findViewById(R.id.cardAdmin);

        inputDetail.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent mainIntent1 = new Intent(HomeMainActivity2.this, webViewActivity.class);
                HomeMainActivity2.this.startActivity(mainIntent1);
            }
        });
        findViewById(R.id.cardGallery).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                startActivity(new Intent(HomeMainActivity2.this, GalleryActivity.class));
            }
        });
        admin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent int1 = new Intent(HomeMainActivity2.this, adminLogin.class);
                HomeMainActivity2.this.startActivity(int1);
            }
        });
    }
}
