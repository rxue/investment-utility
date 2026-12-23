package io.github.rxue.investmentutility.util;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public final class RequestSender {
    // Yahoo answers 429 to the default Java user agent, and to Linux browser user agents as well
    private static final String USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/140.0.0.0 Safari/537.36";
    private final HttpClient httpClient;
    private final int requestTimeoutInSecond;
    private final Map<String,String> extraHeaders;
    public RequestSender(HttpClient httpClient, int requestTimeoutInSecond) {
        this(httpClient, requestTimeoutInSecond, Map.of());
    }
    public RequestSender(HttpClient httpClient, int requestTimeoutInSecond, Map<String,String> extraHeaders) {
        this.httpClient = httpClient;
        this.requestTimeoutInSecond = requestTimeoutInSecond;
        this.extraHeaders = Collections.unmodifiableMap(new HashMap<>(extraHeaders));
    }
    public HttpResponse<String> send(URI uri) throws InterruptedException, IOException {
        HttpRequest.Builder requestBuilder = HttpRequest.newBuilder(uri)
                .header("User-Agent", USER_AGENT)
                .timeout(Duration.ofSeconds(requestTimeoutInSecond))
                .GET();
        extraHeaders.forEach(requestBuilder::setHeader);
        return httpClient.send(requestBuilder.build(), HttpResponse.BodyHandlers.ofString());
    }
}
