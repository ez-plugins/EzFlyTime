package com.ezflytime.util;

public final class MoneyFormatter {

    private MoneyFormatter() {}

    public static double parse(String input) throws NumberFormatException {
        if (input == null) throw new NumberFormatException("null");
        String s = input.trim().toLowerCase().replace(",", "");
        if (s.isEmpty()) throw new NumberFormatException("empty");

        char last = s.charAt(s.length() - 1);
        double multiplier = 1.0;
        if (last == 'k' || last == 'm' || last == 'b' || last == 't') {
            String num = s.substring(0, s.length() - 1).trim();
            if (num.isEmpty()) throw new NumberFormatException(input);
            switch (last) {
                case 'k': multiplier = 1_000d; break;
                case 'm': multiplier = 1_000_000d; break;
                case 'b': multiplier = 1_000_000_000d; break;
                case 't': multiplier = 1_000_000_000_000d; break;
            }
            return Double.parseDouble(num) * multiplier;
        }

        return Double.parseDouble(s);
    }

    /** Default compact formatting; see {@link MoneySettings} for the configurable variant. */
    public static String format(double value) {
        return MoneySettings.defaults().format(value);
    }
}
