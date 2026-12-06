package com.airportrent;
import java.util.Map;
public record Vehicle(String id, String model, String category, String airport, int seats, int bags, String transmission, int dailyRateCents, int depositCents) {
    public Map<String,Object> toMap(){return Map.of("id",id,"model",model,"category",category,"airport",airport,"seats",seats,"bags",bags,"transmission",transmission,"dailyRateEur",Money.eur(dailyRateCents),"depositEur",Money.eur(depositCents));}
}
