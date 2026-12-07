package io.github.rxue.investmentutility.v2.marketquote.yahoofinance.quotesummary;

import io.github.rxue.investmentutility.v2.util.ErrorResult.ResponseErrorResult;
import io.github.rxue.investmentutility.v2.util.ErrorResult.TechnicalErrorResult;
import io.github.rxue.investmentutility.v2.util.Result;
import io.github.rxue.investmentutility.v2.util.Result.Success;

import java.net.http.HttpClient;
import java.net.http.HttpResponse;
import java.util.Set;

/**
 * Fetches the v10 quoteSummary of one ticker symbol. The cookie and the crumb the endpoint requires are handled by
 * the given {@link SummaryRequestSender}.
 */
class V10QuoteSummaryFetcher {
    private final SummaryRequestSender summaryRequestSender;
    private V10QuoteSummaryFetcher(SummaryRequestSender summaryRequestSender) {
        this.summaryRequestSender = summaryRequestSender;
    }
    V10QuoteSummaryFetcher(HttpClient httpClient) {
        this(new SummaryRequestSender(httpClient));
    }

    /**
     * @param yahooTickerSymbol a single symbol; quoteSummary answers 404 to a comma separated list
     * @param modules           the quoteSummary modules to request, such as {@code price}
     * @return the requested modules; a response error with Yahoo's error code and description, or the plain text
     * body, for a response Yahoo rejected, such as an unknown symbol (404), an invalid crumb (401) or too many
     * requests (429); a technical error if the network fails or Yahoo gives no crumb
     */
    Result<String> fetch(String yahooTickerSymbol, Set<String> modules) {
        return switch (summaryRequestSender.send(yahooTickerSymbol, modules)) {
            case Success<HttpResponse<String>>(HttpResponse<String> response) -> new Success<>(response.body());
            case ResponseErrorResult<HttpResponse<String>>(int statusCode, String body) ->
                    new ResponseErrorResult<>(statusCode, body);
            case TechnicalErrorResult<HttpResponse<String>>(String description, Throwable cause) ->
                    new TechnicalErrorResult<>(description, cause);
        };
    }
}
