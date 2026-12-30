package io.github.rxue.investmentutility.marketquote.yahoofinance.search;

import io.github.rxue.investmentutility.util.RequestSender;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Optional;
import java.util.SequencedMap;
import java.util.SequencedSet;

import static io.github.rxue.investmentutility.util.Util.OK;
import static io.github.rxue.investmentutility.util.Util.getRequestTimeoutSeconds;

public class YahooTickerSymbolFetcher {
    private static final String URL_PREFIX = "https://query1.finance.yahoo.com/v1/finance/search?newsCount=0&q=";

    private final RequestSender requestSender;
    private final ObjectMapper objectMapper;

    public YahooTickerSymbolFetcher(HttpClient httpClient, ObjectMapper objectMapper) {
        this.requestSender = new RequestSender(httpClient, getRequestTimeoutSeconds());
        this.objectMapper = objectMapper;
    }

    /**
     * @param isin e.g. "FI0009000681"
     * @return the Yahoo ticker symbol, e.g. "NOKIA.HE", or empty if Yahoo finds no security with the ISIN. If the
     * security is listed on several exchanges, it is the listing that Yahoo ranks first
     * @throws UncheckedIOException if the request fails or Yahoo answers with a non-success HTTP status
     */
    public Optional<String> fetch(String isin) {
        URI uri = URI.create(URL_PREFIX + URLEncoder.encode(isin, StandardCharsets.UTF_8));
        try {
            HttpResponse<String> response = requestSender.send(uri);
            if (response.statusCode() != OK) {
                throw new IOException("Yahoo Finance search failed for " + isin + ", status "
                        + response.statusCode() + ": " + response.body());
            }
            return firstSymbol(response.body());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Fetches the symbols one by one. Yahoo also accepts comma delimited ISINs in one request, but its response does
     * not tell which ISIN a quote belongs to, so an unknown ISIN could not be recognized.
     *
     * @param isinCodes e.g. "FI0009000681" and "US0378331005"
     * @return the Yahoo ticker symbols by ISIN, e.g. "FI0009000681" to "NOKIA.HE", in the order of the given ISINs. The
     * value is null for an ISIN that Yahoo finds no security with
     * @throws UncheckedIOException if any of the requests fails or Yahoo answers with a non-success HTTP status
     */
    public SequencedMap<String,String> fetch(SequencedSet<String> isinCodes) {
        SequencedMap<String,String> symbolsByIsin = new LinkedHashMap<>();
        for (String isin : isinCodes) {
            symbolsByIsin.put(isin, fetch(isin).orElse(null));
        }
        return symbolsByIsin;
    }

    private Optional<String> firstSymbol(String searchResponseJson) {
        return objectMapper.readTree(searchResponseJson).path("quotes").valueStream()
                // a match that is not on Yahoo Finance has no symbol
                .map(quote -> quote.path("symbol").asString(""))
                .filter(symbol -> !symbol.isEmpty())
                .findFirst();
    }
}
