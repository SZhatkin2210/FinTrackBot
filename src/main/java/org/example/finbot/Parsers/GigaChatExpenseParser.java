package org.example.finbot.Parsers;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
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

    // ✅ Промт изменён — просим только категорию, без amount
    private static final String SYSTEM_PROMPT = """
            Определи категорию траты. Категории: Еда, Транспорт, Жильё, Здоровье, Красота, Одежда, Развлечения, Подписки, Связь, Образование, Подарки, Семья и дети, Животные, Маркетплейсы, Переводы, Кредиты и займы, Долги, Другое.
            Ответь JSON: {"category": "категория"}
            Примеры:
            "хлеб 300" -> {"category": "Еда"}
            "такси 150" -> {"category": "Транспорт"}
            "аренда 25000" -> {"category": "Жильё"}
            "стрижка 1500" -> {"category": "Красота"}
            "ozon 700" -> {"category": "Маркетплейсы"}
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

        HttpClient insecureHttpClient = createInsecureHttpClient();
        JdkClientHttpRequestFactory insecureFactory = new JdkClientHttpRequestFactory(insecureHttpClient);

        this.authClient = RestClient.builder()
                .baseUrl(authUrl)
                .requestFactory(insecureFactory)
                .build();
        this.chatClient = RestClient.builder()
                .requestFactory(insecureFactory)
                .build();

        log.info("GigaChat parser initialized | model={}", model);
    }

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
        long now = System.currentTimeMillis();
        if (accessToken.get() != null && now < tokenExpiresAt - 300_000) {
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

            if (!json.has("access_token")) {
                log.error("GigaChat returned error: {}", response);
                throw new RuntimeException("GigaChat auth failed: " + response);
            }

            String token = json.get("access_token").asText();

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

    /**
     * Парсит только категорию через LLM.
     * Сумма извлекается regex'ом из исходного текста (в ExpenseParserFacade).
     *
     * @param userText       Оригинальный текст от пользователя
     * @param normalizedText Нормализованный текст (ключ кэша)
     * @return Название категории на русском языке, или null если не удалось определить
     */
    @Cacheable(
            value = "llm_categories",
            key = "#normalizedText",
            unless = "#result == null"
    )
    public String parseCategory(String userText, String normalizedText) {
        log.info("Cache miss from normalizedText={}", normalizedText);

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

            return extractCategory(response);
        } catch (Exception e) {
            log.error("GigaChat parse error for '{}'", userText, e);
            return null; // Возвращаем null при ошибке — не кэшируется
        }
    }

    /**
     * Извлекает только категорию из ответа LLM.
     */
    private String extractCategory(String response) {
        try {
            JsonNode root = objectMapper.readTree(response);
            String content = root.path("choices").path(0).path("message").path("content").asText();
            content = content.replace("```json", "").replace("```", "").trim();

            log.info("GigaChat raw JSON: {}", content);

            JsonNode json = objectMapper.readTree(content);
            String category = json.path("category").asText(null);

            if (category == null || category.isBlank()) {
                log.warn("GigaChat returned empty category");
                return "Другое";
            }

            log.info("Parsed category: {}", category);
            return category;
        } catch (Exception e) {
            log.error("Failed to parse GigaChat response: {}", response, e);
            return null;
        }
    }
}