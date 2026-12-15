package com.investlens.service;

import com.investlens.dto.ProviderInfo;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

@Service
public class ProviderDirectory {

    private static final LocalDate CHECKED_ON = LocalDate.of(2026, 12, 15);
    private static final String FUND_CAVEAT = "Check the selected scheme's current documents, riskometer, "
            + "expense ratio, minimum contribution and exit load. The platform does not determine scheme returns.";
    private static final String DEPOSIT_CAVEAT = "Check current bank rates, eligibility, tenure, "
            + "premature closure terms and applicable deposit insurance.";

    private final List<ProviderInfo> providers = List.of(
            new ProviderInfo("groww", "Groww", "MUTUAL_FUNDS", List.of("debt", "hybrid", "equity"),
                    "Direct mutual fund discovery and SIP setup.",
                    "https://groww.in/mutual-funds/start-sip", CHECKED_ON, FUND_CAVEAT),
            new ProviderInfo("coin", "Zerodha Coin", "MUTUAL_FUNDS", List.of("debt", "hybrid", "equity"),
                    "Direct mutual fund platform with SIP management.",
                    "https://support.zerodha.com/category/mutual-funds/understanding-mutual-funds/about-coin/articles/what-is-coin",
                    CHECKED_ON, FUND_CAVEAT),
            new ProviderInfo("etmoney", "ET Money", "MUTUAL_FUNDS", List.of("debt", "hybrid", "equity"),
                    "Mutual fund exploration and systematic investment options.",
                    "https://www.etmoney.com/mutual-funds/explore", CHECKED_ON, FUND_CAVEAT),
            new ProviderInfo("hdfc-rd", "HDFC Bank", "BANK_DEPOSIT", List.of("rd"),
                    "Recurring deposit account information and booking options.",
                    "https://www.hdfc.bank.in/recurring-deposit", CHECKED_ON, DEPOSIT_CAVEAT),
            new ProviderInfo("icici-rd", "ICICI Bank", "BANK_DEPOSIT", List.of("rd"),
                    "Recurring deposit information and applicable account terms.",
                    "https://www.icici.bank.in/personal-banking/deposits/recurring-deposits/recurring-deposit-faqs",
                    CHECKED_ON, DEPOSIT_CAVEAT)
    );

    public List<ProviderInfo> list(String productId) {
        if (productId == null || productId.isBlank()) {
            return providers;
        }
        String normalized = productId.trim().toLowerCase(Locale.ROOT);
        return providers.stream().filter(provider -> provider.modeledProductIds().contains(normalized)).toList();
    }
}