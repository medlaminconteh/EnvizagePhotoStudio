package com.example.envizagephotostudio;

import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class adminDashboardActivity extends AppCompatActivity {

    public static final String EXTRA_USERNAME = "username";

    /** Avatar background + initials colour, picked per customer so the list is easy to scan. */
    private static final int[] AVATAR_BG = {
            R.drawable.bg_icon_purple, R.drawable.bg_icon_teal,
            R.drawable.bg_icon_orange, R.drawable.bg_icon_pink};
    private static final String[] AVATAR_FG = {"#6B3FA0", "#148A7E", "#D9772B", "#C2417A"};

    private LinearLayout customerList;
    private View emptyState;
    private TextView statCustomers, statPhotos, statDue, customerCount;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_dashboard);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            getWindow().setStatusBarColor(Color.parseColor("#4A2C63"));
        }

        String user = getIntent().getStringExtra(EXTRA_USERNAME);
        if (user == null || user.isEmpty()) {
            user = "Admin";
        }
        ((TextView) findViewById(R.id.dashGreeting)).setText(getString(R.string.dash_greeting, user));
        ((TextView) findViewById(R.id.dashDate)).setText(
                new SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(new Date()));

        customerList = findViewById(R.id.customerList);
        emptyState = findViewById(R.id.emptyState);
        statCustomers = findViewById(R.id.statCustomers);
        statPhotos = findViewById(R.id.statPhotos);
        statDue = findViewById(R.id.statDue);
        customerCount = findViewById(R.id.customerCount);

        findViewById(R.id.rowAddCustomer).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(adminDashboardActivity.this, AddItem.class));
            }
        });

        comingSoon(R.id.rowBookings, R.string.dash_bookings_title);
        findViewById(R.id.rowGallery).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(adminDashboardActivity.this, GalleryActivity.class);
                i.putExtra(GalleryActivity.EXTRA_ADMIN, true);
                startActivity(i);
            }
        });

        View.OnClickListener logout = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                signOut();
            }
        };
        findViewById(R.id.btnLogout).setOnClickListener(logout);
        findViewById(R.id.btnLogoutTop).setOnClickListener(logout);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Reload every time we come back, e.g. right after saving a new customer
        loadCustomers();
    }

    private void loadCustomers() {
        List<Customer> customers;
        try {
            customers = CustomerDbHelper.getInstance(this).getAll();
        } catch (Exception e) {
            customers = new ArrayList<>();
            Toast.makeText(this, R.string.err_load, Toast.LENGTH_LONG).show();
        }

        int photos = 0;
        double due = 0;
        for (Customer c : customers) {
            photos += c.photos;
            due += c.balance();
        }
        statCustomers.setText(String.valueOf(customers.size()));
        statPhotos.setText(String.valueOf(photos));
        statDue.setText(Money.format(due));
        statDue.setTextColor(ContextCompat.getColor(this, due > 0.0001 ? R.color.dueOrange : R.color.cardTitle));
        customerCount.setText(getString(R.string.customers_total, customers.size()));

        customerList.removeAllViews();
        emptyState.setVisibility(customers.isEmpty() ? View.VISIBLE : View.GONE);
        LayoutInflater inflater = LayoutInflater.from(this);
        for (Customer c : customers) {
            customerList.addView(bindRow(inflater, customerList, c));
        }
    }

    private View bindRow(LayoutInflater inflater, ViewGroup parent, Customer c) {
        View row = inflater.inflate(R.layout.item_customer, parent, false);

        int slot = (int) (Math.abs(c.id) % AVATAR_BG.length);
        TextView avatar = row.findViewById(R.id.avatar);
        avatar.setText(c.initials());
        avatar.setBackgroundResource(AVATAR_BG[slot]);
        avatar.setTextColor(Color.parseColor(AVATAR_FG[slot]));

        ((TextView) row.findViewById(R.id.name)).setText(c.name);

        String type = c.sessionType == null || c.sessionType.isEmpty() ? "" : c.sessionType + " · ";
        ((TextView) row.findViewById(R.id.session)).setText(type + displayDate(c.sessionDate));

        String photos = getResources().getQuantityString(R.plurals.photos_count, c.photos, c.photos);
        ((TextView) row.findViewById(R.id.details)).setText(photos + " · " + c.phone);

        TextView status = row.findViewById(R.id.status);
        if (c.isPaidInFull()) {
            status.setText(R.string.status_paid);
            status.setBackgroundResource(R.drawable.bg_pill_paid);
            status.setTextColor(ContextCompat.getColor(this, R.color.paidGreen));
        } else {
            status.setText(getString(R.string.status_due, Money.format(c.balance())));
            status.setBackgroundResource(R.drawable.bg_pill_due);
            status.setTextColor(ContextCompat.getColor(this, R.color.dueOrange));
        }
        ((TextView) row.findViewById(R.id.total)).setText(getString(R.string.of_total, Money.format(c.totalPrice)));
        return row;
    }

    private static String displayDate(String isoDate) {
        if (isoDate == null) return "";
        try {
            Date d = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(isoDate);
            return new SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(d);
        } catch (ParseException e) {
            return isoDate;
        }
    }

    private void comingSoon(int viewId, final int titleRes) {
        findViewById(viewId).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Toast.makeText(adminDashboardActivity.this,
                        getString(R.string.coming_soon, getString(titleRes)),
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void signOut() {
        Toast.makeText(this, R.string.signed_out, Toast.LENGTH_SHORT).show();
        Intent home = new Intent(this, HomeMainActivity2.class);
        home.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(home);
        finish();
    }
}
