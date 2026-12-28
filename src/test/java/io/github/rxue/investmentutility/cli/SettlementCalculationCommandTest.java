package io.github.rxue.investmentutility.cli;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import picocli.CommandLine;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettlementCalculationCommandTest {
    private final InputStream originalIn = System.in;
    private final StringWriter out = new StringWriter();
    private final StringWriter err = new StringWriter();

    @AfterEach
    void restoreSystemIn() {
        System.setIn(originalIn);
    }

    @Test
    void buy() {
        assertEquals(0, executeWithInput("10.10\n10\n4.95\n"));
        assertTrue(out.toString().contains("Amount to pay: 105.95"), out.toString());
    }

    @Test
    void sell() {
        assertEquals(0, executeWithInput("10.10\n-10\n4.95\n"));
        assertTrue(out.toString().contains("Amount to receive: 96.05"), out.toString());
    }

    @Test
    void invalidAnswersAreAskedAgain() {
        assertEquals(0, executeWithInput("abc\n-1\n10.10\n0\n1.5\n10\n-1\n4.95\n"));
        assertEquals(5, out.toString().split("Invalid value", -1).length - 1);
        assertTrue(out.toString().contains("Amount to pay: 105.95"), out.toString());
    }

    @Test
    void inputEndsEarly() {
        assertEquals(1, executeWithInput("10.10\n"));
        assertTrue(err.toString().contains("Input ended"), err.toString());
    }

    private int executeWithInput(String input) {
        System.setIn(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)));
        return new CommandLine(new SettlementCalculationCommand())
                .setOut(new PrintWriter(out, true))
                .setErr(new PrintWriter(err, true))
                .execute();
    }
}
