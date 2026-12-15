package org.example.finbot.Parsers;

import lombok.extern.slf4j.Slf4j;
import org.example.finbot.TrackingService.Category;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Set;
import java.util.regex.Pattern;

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

    public ParseResult parse(String userText) {
        var regexResult = regexParser.tryParse(userText);
        if (regexResult != null && regexResult.category() != null) {
            log.info("text: " + userText + "parse is successful, parsingType is - Regex");
            return new ParseResult(regexResult.amount(),
                                    regexResult.category(),
                                    Source.REGEX
            );
        }

        String normalizeText = normalizator.NormalizeText(userText);
        var llmResult = llmParser.parse(userText);
        if (llmResult.amount().intValue() > 0) {
            log.info("text: " + userText + "parse is successful, parsingType is - LLM");
            return new ParseResult(
                    llmResult.amount(),
                    llmResult.category(),
                    Source.LLM
            );
        }

        return null;
    }

    public record ParseResult(BigDecimal amount, Category category, Source source) {}

    public enum Source { REGEX, LLM };
}
