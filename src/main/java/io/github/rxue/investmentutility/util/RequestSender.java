package io.github.rxue.investmentutility.util;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public final class RequestSender {
    // Yahoo answers 429 to the default Java user agent, and to Linux browser user agents as well
    private static final String USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/140.0.0.0 Safari/537.36";
    private final HttpClient httpClient;
    private final int requestTimeoutInSecond;
    public RequestSender(HttpClient httpClient, int requestTimeoutInSecond) {
        this.httpClient = httpClient;
        this.requestTimeoutInSecond = requestTimeoutInSecond;
    }
    public HttpResponse<String> send(URI uri) throws InterruptedException, IOException {
        HttpRequest request = HttpRequest.newBuilder(uri)
                .header("User-Agent", USER_AGENT)
                .timeout(Duration.ofSeconds(requestTimeoutInSecond))
                .GET()
                .build();
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
