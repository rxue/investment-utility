package io.github.rxue.investmentutility.marketquote.yahoofinance.quotesummary;

import io.github.rxue.investmentutility.util.RequestSender;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.TreeSet;

import static io.github.rxue.investmentutility.util.Util.OK;

/**
 * Note its strong statfulness: the crumb is only valid together with the A3 cookie held by the cookie handler of the
 * given HTTP client, so the crumb is fetched and used only through that client.
 */
class SummaryRequestSender {
    private static final String COOKIE_URL = "https://fc.yahoo.com";
    private static final String CRUMB_URL = "https://query2.finance.yahoo.com/v1/test/getcrumb";
    private static final String QUOTE_SUMMARY_URL = "https://query2.finance.yahoo.com/v10/finance/quoteSummary/";
    private static final int UNAUTHORIZED = 401;
    private static final int TOO_MANY_REQUESTS = 429;
    private final RequestSender requestSender;
    private volatile String crumb;
    SummaryRequestSender(HttpClient httpClient, int requestTimeoutSeconds) {
        this.requestSender = new RequestSender(httpClient, requestTimeoutSeconds);
    }

    String getCrumb() throws IOException, InterruptedException {
        if (crumb == null) {
            synchronized(this) {
                if (crumb == null)
                    return crumb = doGetCrumb();
            }
        }
        return crumb;
    }
    HttpResponse<String> send(String yahooTickerSymbol, Set<String> modules) throws IOException, InterruptedException {
        // sorted so that the same modules always give the same URL
        String uriWithoutCrumb = QUOTE_SUMMARY_URL + encode(yahooTickerSymbol)
                + "?modules=" + encode(String.join(",", new TreeSet<>(modules)));
            String usedCrumb = getCrumb();
            HttpResponse<String> response = requestSender.send(urlWithCrumb(uriWithoutCrumb, usedCrumb));
            int statusCode = response.statusCode();
            if (statusCode == UNAUTHORIZED || statusCode == TOO_MANY_REQUESTS) {
                resetCrumb(usedCrumb);
                return requestSender.send(urlWithCrumb(uriWithoutCrumb, crumb));
            }
            return response;
    }

    private static URI urlWithCrumb(String uriWithoutCrumb, String crumb) {
        return URI.create(uriWithoutCrumb + "&crumb=" + encode(crumb));
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private void resetCrumb(String crumbToUpdate) throws IOException, InterruptedException {
        if (crumbToUpdate == crumb) {
            synchronized (this) {
                if (crumbToUpdate == crumb)
                    crumb = doGetCrumb();
            }
        }
    }
    private String doGetCrumb() throws IOException, InterruptedException {
        requestSender.send(URI.create(COOKIE_URL));
        HttpResponse<String> response = requestSender.send(URI.create(CRUMB_URL));
        if (response.statusCode() != OK || response.body().isBlank()) {
            throw new IllegalStateException("Failed to get the Yahoo Finance crumb, status " + response.statusCode() + ": " + response.body());
        }
        return response.body();
    }

}
