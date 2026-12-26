package com.ezflytime.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MoneyFormatterTest {

    @Test
    void parseSimpleNumber() {
        assertEquals(123.0, MoneyFormatter.parse("123"), 0.0001);
    }

    @Test
    void parseWithSuffixes() {
        assertEquals(1_500.0, MoneyFormatter.parse("1.5k"), 0.0001);
        assertEquals(2_000_000.0, MoneyFormatter.parse("2m"), 0.0001);
        assertEquals(3_000_000_000.0, MoneyFormatter.parse("3b"), 0.0001);
    }

    @Test
    void formatSmallAndLargeValues() {
        assertEquals("123", MoneyFormatter.format(123));
        assertEquals("1.5k", MoneyFormatter.format(1500));
        assertEquals("2m", MoneyFormatter.format(2_000_000));
        assertEquals("1.2b", MoneyFormatter.format(1_200_000_000));
    }

    @Test
    void parseNullThrows() {
        assertThrows(NumberFormatException.class, () -> MoneyFormatter.parse(null));
    }

    private static MoneySettings settings(String... keyValues) {
        org.bukkit.configuration.MemoryConfiguration section = new org.bukkit.configuration.MemoryConfiguration();
        for (int i = 0; i < keyValues.length; i += 2) section.set(keyValues[i], keyValues[i + 1]);
        return MoneySettings.of(section);
    }

    @Test
    void compactRollsOverToTheNextSuffix() {
        assertEquals("1m", MoneyFormatter.format(999_999));
        assertEquals("-1.5k", MoneyFormatter.format(-1500));
    }

    @Test
    void fullStyleUsesSeparatorsAndPattern() {
        MoneySettings settings = settings("style", "full", "pattern", "${amount}",
                "thousands-separator", ".", "decimal-separator", ",");
        assertEquals("$1.234.567,5", settings.format(1_234_567.5));
    }

    @Test
    void vaultStyleDropsTheCurrencyName() {
        com.ezflytime.economy.EconomyAccess economy =
                org.mockito.Mockito.mock(com.ezflytime.economy.EconomyAccess.class);
        org.mockito.Mockito.when(economy.format(5)).thenReturn("$5.00");
        org.mockito.Mockito.when(economy.currencyNamePlural()).thenReturn("Dollars");

        assertEquals("for $5.00.", settings("style", "vault").applyVoucherPrice("for {price} {currency}.", 5, economy));
        assertEquals("for 5 Dollars.", settings().applyVoucherPrice("for {price} {currency}.", 5, economy));
    }
}

