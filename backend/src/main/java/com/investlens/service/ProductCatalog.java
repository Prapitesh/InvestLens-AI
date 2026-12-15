package com.investlens.service;

import com.investlens.model.InvestmentProduct;
import com.investlens.model.RiskLevel;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.util.List;

@Service
public class ProductCatalog {
    // Hypothetical scenario data, not verified offers or live rates.
    private final List<InvestmentProduct> products = List.of(
            new InvestmentProduct("rd", "Recurring deposit (illustrative)", RiskLevel.LOW,
                    bd("500"), 6, 120, true, bd("6"), bd("4"), bd("7"),
                    List.of("Bank websites")),
            new InvestmentProduct("debt", "Debt mutual fund SIP (illustrative)", RiskLevel.MEDIUM,
                    bd("500"), 12, 360, true, bd("6"), bd("-5"), bd("9"),
                    List.of("Groww", "Zerodha Coin", "ET Money")),
            new InvestmentProduct("hybrid", "Hybrid mutual fund SIP (illustrative)", RiskLevel.MEDIUM,
                    bd("500"), 36, 360, true, bd("8"), bd("-12"), bd("14"),
                    List.of("Groww", "Zerodha Coin", "ET Money")),
            new InvestmentProduct("equity", "Equity mutual fund SIP (illustrative)", RiskLevel.HIGH,
                    bd("500"), 60, 360, true, bd("10"), bd("-20"), bd("18"),
                    List.of("Groww", "Zerodha Coin", "ET Money"))
    );
    public List<InvestmentProduct> list() { return products; }
    private static BigDecimal bd(String value) { return new BigDecimal(value); }
}
