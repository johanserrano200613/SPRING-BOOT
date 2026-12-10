package com.campus.CampusTechHub.util;

import java.util.Locale;

public final class EmailAddress {
    private EmailAddress() {}

    public static String canonicalize(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
