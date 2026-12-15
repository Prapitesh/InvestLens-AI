package com.investlens.service;

import com.investlens.dto.SimulationRequest;
import com.investlens.dto.SimulationResult;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.Random;

@Service
public class MonteCarloService {

    private static final int PATHS = 2_000;
    private static final long DEFAULT_SEED = 42L;
    private static final int MONTHS_PER_YEAR = 12;

    public SimulationResult simulate(SimulationRequest request) {
        long seed = request.seed() == null ? DEFAULT_SEED : request.seed();
        Random random = new Random(seed);
        double amount = request.amount().doubleValue();
        double annualReturn = request.expectedAnnualReturn().movePointLeft(2).doubleValue();
        double volatility = request.annualVolatility().movePointLeft(2).doubleValue();
        double inflation = request.annualInflation().movePointLeft(2).doubleValue();
        double monthlyDrift = (Math.log1p(annualReturn) - volatility * volatility / 2) / MONTHS_PER_YEAR;
        double monthlyVolatility = volatility / Math.sqrt(MONTHS_PER_YEAR);
        double invested = request.lumpSum() ? amount : amount * request.months();
        double inflationFactor = Math.pow(1 + inflation, (double) request.months() / MONTHS_PER_YEAR);
        double futureGoal = request.goalInTodaysMoney().doubleValue() * inflationFactor;

        double[] outcomes = new double[PATHS];
        int losses = 0;
        int goalsReached = 0;

        for (int path = 0; path < PATHS; path++) {
            double value = request.lumpSum() ? amount : 0.0;
            for (int month = 0; month < request.months(); month++) {
                double factor = Math.exp(monthlyDrift + monthlyVolatility * random.nextGaussian());
                value *= factor;
                if (!request.lumpSum()) {
                    value += amount;
                }
            }
            outcomes[path] = value;
            if (money(value).compareTo(money(invested)) < 0) {
                losses++;
            }
            if (money(value).compareTo(money(futureGoal)) >= 0) {
                goalsReached++;
            }
        }

        Arrays.sort(outcomes);
        double median = percentile(outcomes, 0.5);
        return new SimulationResult(PATHS, seed, money(invested),
                money(percentile(outcomes, 0.1)), money(median),
                money(percentile(outcomes, 0.9)), money(median / inflationFactor),
                money(futureGoal), percentage(losses), percentage(goalsReached),
                "Illustrative lognormal monthly returns with independent shocks and fixed volatility. "
                        + "Probabilities depend on user assumptions, not historical calibration or forecasts. "
                        + "Taxes, fees, defaults and liquidity constraints are not modeled.");
    }

    private double percentile(double[] values, double quantile) {
        double position = quantile * (values.length - 1);
        int lower = (int) Math.floor(position);
        int upper = (int) Math.ceil(position);
        return values[lower] + (position - lower) * (values[upper] - values[lower]);
    }

    private BigDecimal percentage(int count) {
        return money(100.0 * count / PATHS);
    }

    private BigDecimal money(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }
}