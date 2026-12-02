package com.example.envizagephotostudio;

import java.util.Locale;

/** Formats amounts consistently across screens, e.g. 1250 -> "1,250.00". */
public final class Money {
    private Money() { }

    public static String format(double amount) {
        return String.format(Locale.getDefault(), "%,.2f", amount);
    }
}
