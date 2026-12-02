package com.example.envizagephotostudio;

import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager.widget.PagerAdapter;
import androidx.viewpager.widget.ViewPager;

import com.bumptech.glide.Glide;

import java.util.ArrayList;

/** Full-screen photo viewer: swipe left/right between gallery photos. */
public class PhotoViewerActivity extends AppCompatActivity {

    public static final String EXTRA_URIS = "uris";
    public static final String EXTRA_POSITION = "position";

    private ArrayList<String> uris;
    private TextView counter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_photo_viewer);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            getWindow().setStatusBarColor(Color.BLACK);
            getWindow().setNavigationBarColor(Color.BLACK);
        }

        uris = getIntent().getStringArrayListExtra(EXTRA_URIS);
        if (uris == null) uris = new ArrayList<>();
        int start = getIntent().getIntExtra(EXTRA_POSITION, 0);

        counter = findViewById(R.id.counter);
        findViewById(R.id.btnClose).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        ViewPager pager = findViewById(R.id.pager);
        pager.setPageMargin((int) (16 * getResources().getDisplayMetrics().density));
        pager.setAdapter(new PagerAdapter() {
            @Override
            public int getCount() {
                return uris.size();
            }

            @Override
            public boolean isViewFromObject(@NonNull View view, @NonNull Object object) {
                return view == object;
            }

            @NonNull
            @Override
            public Object instantiateItem(@NonNull ViewGroup container, int position) {
                ImageView iv = new ImageView(container.getContext());
                iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
                iv.setContentDescription(getString(R.string.gallery_photo));
                Glide.with(iv).load(uris.get(position)).fitCenter().into(iv);
                container.addView(iv, new ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                return iv;
            }

            @Override
            public void destroyItem(@NonNull ViewGroup container, int position, @NonNull Object object) {
                container.removeView((View) object);
            }
        });
        pager.addOnPageChangeListener(new ViewPager.SimpleOnPageChangeListener() {
            @Override
            public void onPageSelected(int position) {
                updateCounter(position);
            }
        });
        pager.setCurrentItem(start, false);
        updateCounter(start);
    }

    private void updateCounter(int position) {
        counter.setText((position + 1) + " / " + uris.size());
    }
}
