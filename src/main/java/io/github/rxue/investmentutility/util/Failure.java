package io.github.rxue.investmentutility.util;

public sealed interface Failure<T> extends Result<T> {
    /**
     * The remote service answered, but with a non-success HTTP status.
     * <p>
     * Cases observed with Yahoo Finance quoteSummary (undocumented API, may change):
     * <ul>
     *     <li>404, JSON: unknown symbol, {@code quoteSummary.error.description} = "Quote not found for symbol: ..."</li>
     *     <li>404, JSON: symbol exists but requested module has no data,
     *         "No fundamentals data found for symbol: ..." (so 404 does not always mean unknown symbol)</li>
     *     <li>400, JSON: missing or invalid {@code modules} parameter, {@code quoteSummary.error.code} = "Bad Request"</li>
     *     <li>401, JSON: missing/invalid crumb or cookie, {@code finance.error.description} = "Invalid Crumb"
     *         (note root key {@code finance}, not {@code quoteSummary})</li>
     *     <li>429, NOT JSON: rate limit hit, plain-text body such as "Too Many Requests"</li>
     *     <li>5xx: backend error, body may or may not be JSON</li>
     * </ul>
     *
     * @param statusCode the HTTP status code
     * @param description     the error description from the JSON body if present, otherwise the raw body
     */
    record ResponseError<T>(int statusCode, String description) implements Failure<T> {
    }
    record TechnicalError<T>(String description, Throwable cause) implements Failure<T> {
    }
}
