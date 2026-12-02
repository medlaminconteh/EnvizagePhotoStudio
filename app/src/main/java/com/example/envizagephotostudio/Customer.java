package com.example.envizagephotostudio;

/** A studio customer and their photo session. */
public class Customer {
    public long id;
    public String name;
    public String phone;
    public String sessionType;
    /** Stored as yyyy-MM-dd so it sorts correctly. */
    public String sessionDate;
    public int photos;
    public double totalPrice;
    public double amountPaid;
    public long createdAt;
    public boolean synced;

    public double balance() {
        return Math.max(0, totalPrice - amountPaid);
    }

    public boolean isPaidInFull() {
        return balance() <= 0.0001;
    }

    /** Up to two initials, e.g. "Mariama Kamara" -> "MK". */
    public String initials() {
        if (name == null || name.trim().isEmpty()) return "?";
        String[] parts = name.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length && sb.length() < 2; i++) {
            if (!parts[i].isEmpty()) sb.append(Character.toUpperCase(parts[i].charAt(0)));
        }
        return sb.toString();
    }
}
