package org.example.finbot.Parsers;

import lombok.extern.slf4j.Slf4j;
import org.example.finbot.TrackingService.Entityes.Category;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Slf4j
@Component
public class ExpenseParserFacade {
    private final GigaChatExpenseParser llmParser;
    private final RegexExpenseParser regexParser;
    private final Normalizator normalizator;

    @Autowired
    public ExpenseParserFacade(GigaChatExpenseParser llmParser,
                               RegexExpenseParser regexParser,
                               Normalizator normalizator) {
        this.llmParser = llmParser;
        this.regexParser = regexParser;
        this.normalizator = normalizator;
    }

    public ParseResult tryRegexParse(String userText){
        var regexResult = regexParser.tryParse(userText);
        if (regexResult != null && regexResult.category() != null) {
            log.info("text: " + userText + "parse is successful, parsingType is - Regex");
            return new ParseResult(regexResult.amount(),
                    regexResult.category(),
                    Source.REGEX
            );
        }else{
            log.info("Regex parser MISS from text: " + userText);
            return null;
        }
    }

    public ParseResult tryLlmParse(String userText) {
        BigDecimal amount = regexParser.getAmount(userText);
        if (amount == null) {
            log.info("Amount is null: " + userText);
            return null;
        }

        String normalizedText = normalizator.NormalizeText(userText);
        if (normalizedText.isBlank()) {
            log.info("userText: " + userText + " is empty before normalizing");
            return null;
        }else{
            log.info("normalizedText: " + normalizedText);
        }

        var llmResult = llmParser.parseCategory(userText, normalizedText);
        if (llmResult != null) {
            log.info("text: " + userText + "parse is successful, parsingType is - LLM");
            return new ParseResult(
                    amount,
                    Category.fromDisplayName(llmResult),
                    Source.LLM
            );
        }else{
            log.info("LLM parser MISS from text: " + userText);
        }
        return null;
    }

    public record ParseResult(BigDecimal amount, Category category, Source source) {}

    public enum Source { REGEX, LLM };
}
