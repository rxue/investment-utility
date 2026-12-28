package io.github.rxue.investmentutility.cli;

import io.github.rxue.investmentutility.util.Util;
import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Spec;

import java.io.BufferedReader;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.util.concurrent.Callable;
import java.util.function.Function;
import java.util.function.Predicate;

@Command(name = "settlement", description = "Asks for price, share amount and transaction charge one by one and prints the settlement amount",
        mixinStandardHelpOptions = true)
public class SettlementCalculationCommand implements Callable<Integer> {

    @Spec
    private CommandSpec spec;

    @Override
    public Integer call() throws IOException {
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
        PrintWriter out = spec.commandLine().getOut();
        try {
            BigDecimal price = ask(in, "Price per share: ", BigDecimal::new,
                    value -> value.signum() > 0, "a number greater than 0, e.g. 10.10");
            int shareAmount = ask(in, "Share amount (negative when selling): ", Integer::valueOf,
                    value -> value != 0, "a whole number other than 0, e.g. 10 or -10");
            BigDecimal transactionCharge = ask(in, "Transaction charge: ", BigDecimal::new,
                    value -> value.signum() >= 0, "a number not less than 0, e.g. 4.95");

            BigDecimal settlementAmount = Util.calculateSettlementAmount(price, shareAmount, transactionCharge);
            String label = settlementAmount.signum() < 0 ? "Amount to receive: " : "Amount to pay: ";
            out.println(label + settlementAmount.abs().toPlainString());
            return 0;
        } catch (EOFException e) {
            out.println();
            spec.commandLine().getErr().println(e.getMessage());
            return 1;
        }
    }

    /**
     * Repeats the question until the answer is valid
     *
     * @throws EOFException when the input ends before a valid answer is given
     */
    private <T> T ask(BufferedReader in, String question, Function<String, T> parser, Predicate<T> isValid,
                      String expected) throws IOException {
        PrintWriter out = spec.commandLine().getOut();
        while (true) {
            out.print(question);
            out.flush();
            String answer = in.readLine();
            if (answer == null) {
                throw new EOFException("Input ended before all the values were given");
            }
            try {
                T value = parser.apply(answer.trim());
                if (isValid.test(value)) {
                    return value;
                }
            } catch (NumberFormatException e) {
                // falls through to ask again
            }
            out.println("Invalid value, expected " + expected);
        }
    }
}
