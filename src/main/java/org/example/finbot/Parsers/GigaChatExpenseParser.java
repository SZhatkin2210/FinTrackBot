package org.example.finbot.Parsers;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.example.finbot.TrackingService.Category;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import java.math.BigDecimal;
import java.net.http.HttpClient;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

@Slf4j
@Service
public class GigaChatExpenseParser {

    private final String chatUrl;
    private final String scope;
    private final String authorizationKey;
    private final String model;
    private final RestClient authClient;
    private final RestClient chatClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private final AtomicReference<String> accessToken = new AtomicReference<>();
    private volatile long tokenExpiresAt = 0;

    private static final String SYSTEM_PROMPT = """
            Ты парсер финансовых трат. Извлеки сумму и категорию из текста.
            Категории: Еда, Транспорт, Развлечения, Здоровье, Одежда, Дом, Подписки, Образование, Подарки, Другое.
            Ответь СТРОГО валидным JSON без пояснений и без markdown:
            {"amount": число, "category": "категория"}
            Примеры:
            "хлеб 300" -> {"amount": 300, "category": "Еда"}
            "такси 150 рублей" -> {"amount": 150, "category": "Транспорт"}
            "купил кофе за 200" -> {"amount": 200, "category": "Еда"}
            Если суммы нет или это не трата -> {"amount": 0, "category": "Другое"}
            """;

    public GigaChatExpenseParser(
            @Value("${gigachat.auth-url}") String authUrl,
            @Value("${gigachat.chat-url}") String chatUrl,
            @Value("${gigachat.scope}") String scope,
            @Value("${gigachat.authorization-key}") String authorizationKey,
            @Value("${gigachat.model}") String model
    ) {
        this.chatUrl = chatUrl;
        this.scope = scope;
        this.authorizationKey = authorizationKey;
        this.model = model;

        // Создаём HttpClient, который игнорирует SSL-валидацию
        HttpClient insecureHttpClient = createInsecureHttpClient();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(insecureHttpClient);

        this.authClient = RestClient.builder()
                .baseUrl(authUrl)
                .requestFactory(requestFactory)
                .build();
        this.chatClient = RestClient.builder()
                .requestFactory(requestFactory)
                .build();

        log.info("GigaChat parser initialized | model={}", model);
    }

    /**
     * Создаёт HttpClient, который доверяет ЛЮБЫМ SSL-сертификатам.
     * ⚠️ ТОЛЬКО для разработки! В продакшене нужно импортировать сертификат Сбера в truststore.
     */
    private HttpClient createInsecureHttpClient() {
        try {
            TrustManager[] trustAllCerts = new TrustManager[]{
                    new X509TrustManager() {
                        public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; }
                        public void checkClientTrusted(X509Certificate[] certs, String authType) {}
                        public void checkServerTrusted(X509Certificate[] certs, String authType) {}
                    }
            };

            SSLContext sslContext = SSLContext.getInstance("TLS");
            sslContext.init(null, trustAllCerts, new SecureRandom());

            return HttpClient.newBuilder()
                    .sslContext(sslContext)
                    .build();

        } catch (Exception e) {
            throw new RuntimeException("Failed to create insecure HttpClient", e);
        }
    }

    private String getAccessToken() {
        long now = System.currentTimeMillis(); // ← миллисекунды, не секунды!
        if (accessToken.get() != null && now < tokenExpiresAt - 300_000) { // 5 минут в мс
            return accessToken.get();
        }
        try {
            String response = authClient.post()
                    .uri("")
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .header("Accept", "application/json")
                    .header("RqUID", UUID.randomUUID().toString())
                    .header("Authorization", "Basic " + authorizationKey)
                    .body("scope=" + scope)
                    .retrieve()
                    .body(String.class);

            log.info("GigaChat auth response: {}", response);

            JsonNode json = objectMapper.readTree(response);

            // ✅ Сбер возвращает "access_token", а не "tok"
            if (!json.has("access_token")) {
                log.error("GigaChat returned error: {}", response);
                throw new RuntimeException("GigaChat auth failed: " + response);
            }

            String token = json.get("access_token").asText(); // ← ИСПРАВЛЕНО

            // expires_at в миллисекундах (13 цифр)
            long expiresAt = json.has("expires_at")
                    ? json.get("expires_at").asLong()
                    : now + 1_800_000;

            accessToken.set(token);
            tokenExpiresAt = expiresAt;
            log.info("GigaChat token obtained, expires at {}", expiresAt);
            return token;
        } catch (Exception e) {
            log.error("Failed to get GigaChat token", e);
            throw new RuntimeException("GigaChat authentication failed", e);
        }
    }

    public ExpenseResult parse(String userText) {
        try {
            String token = getAccessToken();

            Map<String, Object> body = Map.of(
                    "model", model,
                    "messages", List.of(
                            Map.of("role", "system", "content", SYSTEM_PROMPT),
                            Map.of("role", "user", "content", userText)
                    ),
                    "temperature", 0.1
            );

            String response = chatClient.post()
                    .uri(chatUrl)
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .header("Authorization", "Bearer " + token)
                    .body(body)
                    .retrieve()
                    .body(String.class);

            return extractResult(response);
        } catch (Exception e) {
            log.error("GigaChat parse error for '{}'", userText, e);
            return new ExpenseResult(BigDecimal.valueOf(0), Category.OTHER);
        }
    }

    private ExpenseResult extractResult(String response) {
        try {
            JsonNode root = objectMapper.readTree(response);
            String content = root.path("choices").path(0).path("message").path("content").asText();
            content = content.replace("```json", "").replace("```", "").trim();

            // Логируем сырой JSON для отладки
            log.info("GigaChat raw JSON: {}", content);

            JsonNode json = objectMapper.readTree(content);

            // ✅ Универсальный парсинг: работает и с числом, и со строкой
            BigDecimal amount = parseAmountFromJson(json);
            String category = json.path("category").asText("Другое");

            log.info("Parsed: amount={}, category={}", amount, category);
            return new ExpenseResult(amount, Category.fromDisplayName(category));
        } catch (Exception e) {
            log.error("Failed to parse GigaChat response: {}", response, e);
            return new ExpenseResult(BigDecimal.ZERO, Category.OTHER);
        }
    }

    /**
     * Универсальный парсер amount.
     * Работает с: 130, "130", "130.5", "130,5", "130 рублей"
     */
    private BigDecimal parseAmountFromJson(JsonNode json) {
        JsonNode amountNode = json.path("amount");

        // Если это число (без кавычек): {"amount": 130}
        if (amountNode.isNumber()) {
            return amountNode.decimalValue();
        }

        // Если это строка (в кавычках): {"amount": "130"}
        if (amountNode.isTextual()) {
            String text = amountNode.asText().trim()
                    .replace(",", ".")              // "130,5" → "130.5"
                    .replaceAll("[^0-9.]", "");     // убираем всё кроме цифр и точки

            try {
                return new BigDecimal(text);
            } catch (NumberFormatException e) {
                log.warn("Failed to parse amount string: '{}'", amountNode.asText());
                return BigDecimal.ZERO;
            }
        }

        return BigDecimal.ZERO;
    }

    public record ExpenseResult(BigDecimal amount, Category category) {}
}