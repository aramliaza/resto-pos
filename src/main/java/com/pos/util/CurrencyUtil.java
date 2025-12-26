package com.pos.util;

import java.text.NumberFormat;
import java.util.Locale;

public class CurrencyUtil {
    public static String formatRp(double number) {
        Locale indonesia = new Locale("id", "ID");
        NumberFormat formater = NumberFormat.getCurrencyInstance(indonesia);
        return formater.format(number);
    }
}