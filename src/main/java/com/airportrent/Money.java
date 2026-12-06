package com.airportrent;
import java.math.BigDecimal;
import java.math.RoundingMode;
public final class Money {
    private Money() {}
    public static BigDecimal eur(long cents){return BigDecimal.valueOf(cents,2).setScale(2,RoundingMode.HALF_UP);}
    public static int percent(int cents, int percentage){return (int)Math.round(cents*percentage/100.0);}
}
