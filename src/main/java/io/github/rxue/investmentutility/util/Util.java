package io.github.rxue.investmentutility.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Properties;

public class Util {
    private Util() {}
    private static final Properties PROPS = load();

    private static Properties load() {
        Properties p = new Properties();
        // library defaults
        try (InputStream in = Util.class.getClassLoader().getResourceAsStream("utility.properties")) {
            if (in != null) p.load(in);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to load " + "utility.properties", e);
        }
        return p;
    }
    public static int getBackwardDays() {
        String backwardDays = System.getProperty("utility.backward-days");
        if (backwardDays == null) {
            backwardDays = PROPS.getProperty("utility.backward-days", "4");
        }
        return Integer.parseInt(backwardDays);
    }
    public static String EURO = "EUR";
}
