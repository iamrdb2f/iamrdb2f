import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;
import java.util.UUID;

/**
 * Run with java CountryDuplicateTest.java against a disposable local copy
 * of iamrdb2f/REST-SOAP-WEBAPP. No test framework or external service required.
 */
public class CountryDuplicateTest {
    private static final URI COUNTRIES = URI.create("http://127.0.0.1:3000/api/pays");
    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .build();

    public static void main(String[] args) throws IOException, InterruptedException {
        String name = "Testland-" + UUID.randomUUID();
        String alias = name.toUpperCase(Locale.ROOT);
        URI original = URI.create(COUNTRIES + "/" + name);
        URI alternate = URI.create(COUNTRIES + "/" + alias);

        if (!"[]".equals(check(get(COUNTRIES), 200))) {
            throw new IllegalStateException("Use a fresh, empty local dataset for this test");
        }
        check(get(original), 404);
        check(create(name, "North"), 201);
        try {
            String before = check(get(original), 200);
            if (!before.contains("\"North\"") || !before.contains("\"" + name + "\"")) {
                throw new AssertionError("The first read did not return the created country");
            }

            String collection = check(get(COUNTRIES), 200);
            check(create(alias, "South"), 409);
            String after = check(get(alternate), 200);
            // Both reads use the same server and deterministic JSON serialization.
            if (!before.equals(after) || !collection.equals(check(get(COUNTRIES), 200))) {
                throw new AssertionError("A rejected duplicate changed the stored country");
            }
        } finally {
            check(request(original).DELETE().build(), 200);
        }

        check(get(alternate), 404);
        if (!"[]".equals(check(get(COUNTRIES), 200))) {
            throw new AssertionError("The dataset was not empty after cleanup");
        }
        System.out.println("PASS: the duplicate was rejected and the original record was preserved.");
    }

    private static HttpRequest.Builder request(URI uri) {
        return HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(5));
    }

    private static HttpRequest get(URI uri) {
        return request(uri).GET().build();
    }

    private static HttpRequest create(String name, String capital) {
        String json = """
                {"name":"%s","capital":"%s","region":"Test","population":1000,"area":50}
                """.formatted(name, capital);
        return request(COUNTRIES).header("Content-Type", "application/json")
                .POST(BodyPublishers.ofString(json)).build();
    }

    private static String check(HttpRequest req, int expected) throws IOException, InterruptedException {
        var res = CLIENT.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() != expected) {
            throw new AssertionError("%s %s expected HTTP %d but got %d".formatted(
                    req.method(), req.uri().getPath(), expected, res.statusCode()));
        }
        return res.body();
    }
}
