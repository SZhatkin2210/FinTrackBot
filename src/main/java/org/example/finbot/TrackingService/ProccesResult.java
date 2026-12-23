package org.example.finbot.TrackingService;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.example.finbot.Parsers.ExpenseParserFacade;
import org.example.finbot.TrackingService.Entityes.Category;

import java.math.BigDecimal;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class ProccesResult {
    private boolean success;
    private Long transactionId;
    private Category category;
    private BigDecimal amount;
    private ExpenseParserFacade.Source source;

    public static ProccesResult success(Long transactionId, ExpenseParserFacade.ParseResult parseResult) {
        return new ProccesResult(
                true,
                transactionId,
                parseResult.category(),
                parseResult.amount(),
                parseResult.source());
    }

    public static ProccesResult failed() {
        return new ProccesResult(false, null, null, null, null);
    }
}
