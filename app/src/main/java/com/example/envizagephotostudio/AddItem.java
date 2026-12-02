package com.example.envizagephotostudio;

import android.app.DatePickerDialog;
import android.content.Context;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.android.volley.DefaultRetryPolicy;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import com.google.android.material.textfield.TextInputLayout;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class AddItem extends AppCompatActivity {

    /** Google Apps Script web app that appends rows to the studio's sheet. */
    private static final String SHEET_URL =
            "https://script.google.com/macros/s/AKfycbx2L7doOX-k2zAiL1f4nPiw1JKiR7UzU8nXFnM3_ypDJN8YPUsF/exec";

    private TextInputLayout tilName, tilPhone, tilTotal, tilPaid;
    private EditText etName, etPhone, etDate, etPhotos, etTotal, etPaid;
    private RadioGroup rgSessionType;
    private View balanceBox;
    private TextView tvBalanceLabel, tvBalanceValue;

    private final Calendar sessionDate = Calendar.getInstance();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.add_item);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            getWindow().setStatusBarColor(Color.parseColor("#4A2C63"));
        }

        tilName = findViewById(R.id.tilName);
        tilPhone = findViewById(R.id.tilPhone);
        tilTotal = findViewById(R.id.tilTotal);
        tilPaid = findViewById(R.id.tilPaid);
        etName = findViewById(R.id.etName);
        etPhone = findViewById(R.id.etPhone);
        etDate = findViewById(R.id.etDate);
        etPhotos = findViewById(R.id.etPhotos);
        etTotal = findViewById(R.id.etTotal);
        etPaid = findViewById(R.id.etPaid);
        rgSessionType = findViewById(R.id.rgSessionType);
        balanceBox = findViewById(R.id.balanceBox);
        tvBalanceLabel = findViewById(R.id.tvBalanceLabel);
        tvBalanceValue = findViewById(R.id.tvBalanceValue);

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        updateDateField();
        etDate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickDate();
            }
        });

        TextWatcher recalc = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) {
                tilTotal.setError(null);
                tilPaid.setError(null);
                updateBalance();
            }
        };
        etTotal.addTextChangedListener(recalc);
        etPaid.addTextChangedListener(recalc);
        updateBalance();

        findViewById(R.id.btnSave).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                save();
            }
        });
    }

    private void pickDate() {
        new DatePickerDialog(this, new DatePickerDialog.OnDateSetListener() {
            @Override
            public void onDateSet(DatePicker view, int year, int month, int day) {
                sessionDate.set(year, month, day);
                updateDateField();
            }
        }, sessionDate.get(Calendar.YEAR), sessionDate.get(Calendar.MONTH),
                sessionDate.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void updateDateField() {
        etDate.setText(new SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault())
                .format(sessionDate.getTime()));
    }

    private static double parse(EditText et) {
        String s = et.getText().toString().trim();
        if (s.isEmpty()) return 0;
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void updateBalance() {
        double total = parse(etTotal);
        double paid = parse(etPaid);
        if (total <= 0) {
            balanceBox.setBackgroundResource(R.drawable.bg_summary_neutral);
            tvBalanceLabel.setText(R.string.balance_due);
            tvBalanceValue.setText(R.string.dash);
            tvBalanceValue.setTextColor(ContextCompat.getColor(this, R.color.cardTitle));
            return;
        }
        double balance = total - paid;
        if (balance <= 0.0001) {
            balanceBox.setBackgroundResource(R.drawable.bg_summary_paid);
            tvBalanceLabel.setText(R.string.paid_in_full);
            tvBalanceValue.setText(Money.format(total));
            tvBalanceValue.setTextColor(ContextCompat.getColor(this, R.color.paidGreen));
        } else {
            balanceBox.setBackgroundResource(R.drawable.bg_summary_due);
            tvBalanceLabel.setText(R.string.balance_due);
            tvBalanceValue.setText(Money.format(balance));
            tvBalanceValue.setTextColor(ContextCompat.getColor(this, R.color.dueOrange));
        }
    }

    private void save() {
        tilName.setError(null);
        tilPhone.setError(null);
        tilTotal.setError(null);
        tilPaid.setError(null);

        String name = etName.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        double total = parse(etTotal);
        double paid = parse(etPaid);

        boolean ok = true;
        if (name.isEmpty()) {
            tilName.setError(getString(R.string.err_name));
            ok = false;
        }
        if (phone.replaceAll("[^0-9]", "").length() < 6) {
            tilPhone.setError(getString(R.string.err_phone));
            ok = false;
        }
        if (total <= 0) {
            tilTotal.setError(getString(R.string.err_total));
            ok = false;
        } else if (paid > total) {
            tilPaid.setError(getString(R.string.err_paid));
            ok = false;
        }
        if (!ok) return;

        Customer c = new Customer();
        c.name = name;
        c.phone = phone;
        RadioButton checked = findViewById(rgSessionType.getCheckedRadioButtonId());
        c.sessionType = checked != null ? checked.getText().toString() : "";
        c.sessionDate = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(sessionDate.getTime());
        c.photos = (int) parse(etPhotos);
        c.totalPrice = total;
        c.amountPaid = paid;
        c.createdAt = System.currentTimeMillis();

        long id = CustomerDbHelper.getInstance(this).insert(c);
        if (id == -1) {
            Toast.makeText(this, R.string.err_save, Toast.LENGTH_LONG).show();
            return;
        }
        c.id = id;
        syncToSheet(c);

        hideKeyboard();
        Toast.makeText(this, getString(R.string.saved_customer, name), Toast.LENGTH_SHORT).show();
        finish(); // back to the dashboard, which reloads the list
    }

    /**
     * Best-effort copy of the record to the Google Sheet, using the same fields the
     * original script expects. The record is already saved locally, so a failure
     * here only means it stays marked as not synced.
     */
    private void syncToSheet(final Customer c) {
        final Context app = getApplicationContext();
        StringRequest request = new StringRequest(Request.Method.POST, SHEET_URL,
                new Response.Listener<String>() {
                    @Override
                    public void onResponse(String response) {
                        CustomerDbHelper.getInstance(app).markSynced(c.id);
                    }
                },
                new Response.ErrorListener() {
                    @Override
                    public void onErrorResponse(VolleyError error) {
                        // Left unsynced; nothing else to do.
                    }
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> p = new HashMap<>();
                p.put("action", "addItem");
                p.put("itemName", c.name);
                p.put("brand", c.phone);
                p.put("noPics", String.valueOf(c.photos));
                p.put("mAmount", String.valueOf(c.amountPaid));
                p.put("mBalance", String.valueOf(c.balance()));
                p.put("mdob", new SimpleDateFormat("d/M/yyyy", Locale.US).format(sessionDate.getTime()));
                return p;
            }
        };
        request.setRetryPolicy(new DefaultRetryPolicy(30000, 0, DefaultRetryPolicy.DEFAULT_BACKOFF_MULT));
        RequestQueue queue = Volley.newRequestQueue(app);
        queue.add(request);
    }

    private void hideKeyboard() {
        View focus = getCurrentFocus();
        if (focus != null) {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.hideSoftInputFromWindow(focus.getWindowToken(), 0);
        }
    }
}
