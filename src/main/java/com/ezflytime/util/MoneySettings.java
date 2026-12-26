package com.ezflytime.util;

import com.ezflytime.economy.EconomyAccess;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** How prices and balances are shown, read from the {@code money-format} section of config.yml. */
public final class MoneySettings {

    /**
     * {@code AUTO} lets the trail menu use the economy plugin's format and vouchers the compact one;
     * the other styles apply everywhere.
     */
    public enum Style { AUTO, COMPACT, FULL, VAULT }

    private static final String[] SUFFIX_KEYS = {"thousand", "million", "billion", "trillion"};

    private Style style = Style.AUTO;
    private String pattern = "{amount}";
    private int decimals = 2;
    private int compactDecimals = 1;
    private boolean alwaysShowDecimals = false;
    private String thousandsSeparator = ",";
    private String decimalSeparator = ".";
    private final String[] suffixes = {"k", "m", "b", "t"};

    public static MoneySettings defaults() {
        return new MoneySettings();
    }

    public static MoneySettings from(FileConfiguration config) {
        return of(config == null ? null : config.getConfigurationSection("money-format"));
    }

    static MoneySettings of(ConfigurationSection section) {
        MoneySettings settings = new MoneySettings();
        if (section == null) return settings;
        settings.style = parseStyle(text(section, "style", "auto"));
        settings.pattern = text(section, "pattern", settings.pattern);
        settings.decimals = number(section, "decimals", settings.decimals);
        settings.compactDecimals = number(section, "compact-decimals", settings.compactDecimals);
        Object always = section.get("always-show-decimals");
        if (always instanceof Boolean) settings.alwaysShowDecimals = (Boolean) always;
        settings.thousandsSeparator = text(section, "thousands-separator", settings.thousandsSeparator);
        settings.decimalSeparator = text(section, "decimal-separator", settings.decimalSeparator);
        for (int i = 0; i < SUFFIX_KEYS.length; i++) {
            settings.suffixes[i] = text(section, "suffixes." + SUFFIX_KEYS[i], settings.suffixes[i]);
        }
        return settings;
    }

    public Style getStyle() { return style; }

    /** Price for a voucher message or menu. */
    public String formatVoucher(double value, EconomyAccess economy) {
        if (usesEconomyFormat(economy)) return economy.format(value);
        return format(value);
    }

    /** Price or balance in the trail menu. */
    public String formatShop(double value, EconomyAccess economy) {
        if (economy != null && (style == Style.AUTO || style == Style.VAULT)) return economy.format(value);
        return format(value);
    }

    /**
     * Fills {@code {price}} and {@code {currency}} in a voucher text. The economy plugin's format
     * already names the currency, so {@code {currency}} is dropped in that case.
     */
    public String applyVoucherPrice(String template, double value, EconomyAccess economy) {
        String currency = "";
        if (usesEconomyFormat(economy)) {
            template = template.replace(" {currency}", "");
        } else if (economy != null && economy.currencyNamePlural() != null) {
            currency = economy.currencyNamePlural();
        }
        return template.replace("{price}", formatVoucher(value, economy)).replace("{currency}", currency);
    }

    private boolean usesEconomyFormat(EconomyAccess economy) {
        return style == Style.VAULT && economy != null;
    }

    /** Formats without the economy plugin, in the compact style unless {@code full} is configured. */
    public String format(double value) {
        if (Double.isInfinite(value) || Double.isNaN(value)) return String.valueOf(value);
        return pattern.replace("{amount}", style == Style.FULL ? full(value) : compact(value));
    }

    private String full(double value) {
        return decimalFormat(decimals, true).format(value);
    }

    private String compact(double value) {
        double scaled = Math.abs(value);
        int tier = 0;
        double factor = Math.pow(10, compactDecimals);
        // round before comparing so 999999 becomes 1m rather than 1000k
        while (tier < suffixes.length && (scaled >= 1000
                || (tier > 0 && Math.round(scaled * factor) / factor >= 1000))) {
            scaled /= 1000;
            tier++;
        }
        if (tier == 0) return decimalFormat(decimals, false).format(value);
        DecimalFormat format = decimalFormat(compactDecimals, false);
        format.setMinimumFractionDigits(0);
        return format.format(Math.copySign(scaled, value)) + suffixes[tier - 1];
    }

    private DecimalFormat decimalFormat(int maxDecimals, boolean grouped) {
        DecimalFormatSymbols symbols = DecimalFormatSymbols.getInstance(Locale.ROOT);
        if (!decimalSeparator.isEmpty()) symbols.setDecimalSeparator(decimalSeparator.charAt(0));
        if (!thousandsSeparator.isEmpty()) symbols.setGroupingSeparator(thousandsSeparator.charAt(0));
        DecimalFormat format = new DecimalFormat("#,##0", symbols);
        format.setRoundingMode(RoundingMode.HALF_UP);
        format.setGroupingUsed(grouped && !thousandsSeparator.isEmpty());
        format.setMaximumFractionDigits(maxDecimals);
        format.setMinimumFractionDigits(alwaysShowDecimals ? maxDecimals : 0);
        return format;
    }

    private static Style parseStyle(String name) {
        try {
            return Style.valueOf(name.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return Style.AUTO;
        }
    }

    private static String text(ConfigurationSection section, String path, String def) {
        Object value = section.get(path);
        return value instanceof String ? (String) value : def;
    }

    private static int number(ConfigurationSection section, String path, int def) {
        Object value = section.get(path);
        return value instanceof Number ? Math.max(0, Math.min(8, ((Number) value).intValue())) : def;
    }
}
