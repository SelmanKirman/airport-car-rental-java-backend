package com.airportrent;

import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** In-memory rental engine: deterministic quotes; no live airline feeds, payment, or database. */
public final class RentalService {
    public final Map<String,Vehicle> fleet = new LinkedHashMap<>();
    private final Map<String,Reservation> reservations = new ConcurrentHashMap<>();
    private int nextReservation = 1001;

    public RentalService() {
        add(new Vehicle("FRA-ECO-01","VW Polo","Economy","FRA",5,2,"Manual",3900,25000));
        add(new Vehicle("FRA-COM-02","VW Golf","Compact","FRA",5,3,"Automatic",5500,35000));
        add(new Vehicle("FRA-SUV-03","Skoda Karoq","SUV","FRA",5,4,"Automatic",7900,45000));
        add(new Vehicle("FRA-VAN-04","VW Touran","Family","FRA",7,5,"Automatic",9900,50000));
        add(new Vehicle("BER-ECO-05","Opel Corsa","Economy","BER",5,2,"Automatic",4200,25000));
        add(new Vehicle("BER-COM-06","VW Golf","Compact","BER",5,3,"Automatic",5600,35000));
    }
    private void add(Vehicle v){fleet.put(v.id(),v);}
    public List<Map<String,Object>> vehicles(String airport) {
        return fleet.values().stream().filter(v->airport==null||airport.isBlank()||v.airport().equalsIgnoreCase(airport)).map(Vehicle::toMap).toList();
    }
    private static String required(Map<String,Object> m,String key){Object val=m.get(key);if(!(val instanceof String s)||s.isBlank()) throw new BadRequest("Missing or invalid field: "+key);return s.trim();}
    private static int integer(Map<String,Object> m,String key,int fallback){Object o=m.get(key);if(o==null)return fallback;if(!(o instanceof Number n))throw new BadRequest(key+" must be a number");try{return new java.math.BigDecimal(n.toString()).intValueExact();}catch(ArithmeticException e){throw new BadRequest(key+" must be an integer");}}
    private static LocalDateTime datetime(String s,String name){try{return LocalDateTime.parse(s);}catch(Exception e){throw new BadRequest(name+" must be ISO local datetime, e.g. 2027-01-02T10:00:00");}}
    private static String optionalString(Map<String,Object> m,String key){Object o=m.get(key);if(o==null)return "";if(!(o instanceof String))throw new BadRequest(key+" must be a string");return ((String)o).trim();}
    private static List<String> extras(Map<String,Object> m){Object value=m.getOrDefault("extras",List.of());if(!(value instanceof List<?> list))throw new BadRequest("extras must be an array");List<String> e=new ArrayList<>();for(Object o:list){if(!(o instanceof String s)||!Set.of("GPS","CHILD_SEAT").contains(s))throw new BadRequest("Allowed extras: GPS, CHILD_SEAT");if(e.contains(s))throw new BadRequest("Duplicate extra: "+s);e.add(s);}return e;}

    public Map<String,Object> quote(Map<String,Object> input){return calculate(input).payload;}
    private QuoteResult calculate(Map<String,Object> input){
        Vehicle v=fleet.get(required(input,"vehicleId"));if(v==null)throw new BadRequest("Unknown vehicleId");
        LocalDateTime requestedPickup=datetime(required(input,"pickupAt"),"pickupAt");
        LocalDateTime returnAt=datetime(required(input,"returnAt"),"returnAt");
        int age=integer(input,"driverAge",30);if(age<21)throw new BadRequest("Minimum driver age is 21");if(age>100)throw new BadRequest("Invalid driver age");
        int passengers=integer(input,"passengers",1); int luggage=integer(input,"luggage",0);
        if(passengers<1||passengers>v.seats())throw new BadRequest("Passenger count exceeds vehicle seating or is invalid");
        if(luggage<0||luggage>v.bags())throw new BadRequest("Luggage count exceeds vehicle capacity or is invalid");
        String flightNumber=optionalString(input,"flightNumber");
        String estimatedText=optionalString(input,"flightEstimatedArrival");
        String scheduledText=optionalString(input,"flightScheduledArrival");
        if(!estimatedText.isEmpty()&&flightNumber.isEmpty())throw new BadRequest("flightNumber required with estimated flight arrival");
        if(!scheduledText.isEmpty()&&flightNumber.isEmpty())throw new BadRequest("flightNumber required with scheduled flight arrival");
        LocalDateTime effectivePickup=requestedPickup;
        long delayMinutes=0;
        if(!estimatedText.isEmpty()){
            LocalDateTime estimated=datetime(estimatedText,"flightEstimatedArrival");
            // Fixed 45-minute baggage/arrival buffer for airport pickup; manual update, not live API.
            effectivePickup=max(requestedPickup,estimated.plusMinutes(45));
            if(!scheduledText.isEmpty()){
                LocalDateTime scheduled=datetime(scheduledText,"flightScheduledArrival");
                delayMinutes=Math.max(0,ChronoUnit.MINUTES.between(scheduled,estimated));
            }
        }
        long durationMinutes=ChronoUnit.MINUTES.between(effectivePickup,returnAt);
        if(durationMinutes<=0)throw new BadRequest("returnAt must be after the effective pickup time");
        if(durationMinutes>60L*24*365)throw new BadRequest("Maximum rental duration is 365 days");
        int days=(int)Math.max(1,(durationMinutes+1439)/1440);
        String insurance=optionalString(input,"insurance").toUpperCase(Locale.ROOT);
        if(insurance.isEmpty())insurance="BASIC";
        if(!Set.of("BASIC","PREMIUM").contains(insurance))throw new BadRequest("insurance must be BASIC or PREMIUM");
        List<String> extras=extras(input);
        int base=v.dailyRateCents()*days;
        int insuranceCents=insurance.equals("PREMIUM")?1900*days:0;
        int extrasCents=(extras.contains("GPS")?600*days:0)+(extras.contains("CHILD_SEAT")?800*days:0);
        int youngDriver=(age<=24)?1800*days:0;
        int airportFee=2500;
        int afterHours=(effectivePickup.getHour()<7||effectivePickup.getHour()>=22)?3500:0;
        int weekend=(effectivePickup.getDayOfWeek()==DayOfWeek.SATURDAY||effectivePickup.getDayOfWeek()==DayOfWeek.SUNDAY)?Money.percent(base,10):0;
        int subtotal=base+insuranceCents+extrasCents+youngDriver+airportFee+afterHours+weekend;
        int vat=Money.percent(subtotal,19);
        int total=subtotal+vat;
        Map<String,Object> charges=new LinkedHashMap<>();
        charges.put("rental",Money.eur(base));charges.put("insurance",Money.eur(insuranceCents));charges.put("extras",Money.eur(extrasCents));charges.put("youngDriverFee",Money.eur(youngDriver));charges.put("airportPickupFee",Money.eur(airportFee));charges.put("afterHoursFee",Money.eur(afterHours));charges.put("weekendSurcharge",Money.eur(weekend));charges.put("subtotal",Money.eur(subtotal));charges.put("vat19Percent",Money.eur(vat));
        Map<String,Object> payload=new LinkedHashMap<>();
        payload.put("vehicle",v.toMap());payload.put("requestedPickupAt",requestedPickup.toString());payload.put("effectivePickupAt",effectivePickup.toString());payload.put("returnAt",returnAt.toString());payload.put("flightNumber",flightNumber.isEmpty()?null:flightNumber);payload.put("reportedFlightDelayMinutes",delayMinutes);payload.put("rentalDays",days);payload.put("insurance",insurance);payload.put("extras",extras);payload.put("chargesEur",charges);payload.put("totalEur",Money.eur(total));payload.put("refundableDepositEur",Money.eur(v.depositCents()));payload.put("currency","EUR");payload.put("available",available(v.id(),effectivePickup,returnAt));payload.put("disclaimer","Demo rules; arrival updates are entered manually. No airline integration, live inventory, card charging or legal entitlement determination.");
        return new QuoteResult(payload,v.id(),effectivePickup,returnAt);
    }
    private static LocalDateTime max(LocalDateTime a, LocalDateTime b){return a.isAfter(b)?a:b;}
    public boolean available(String vehicleId, LocalDateTime pickup, LocalDateTime returnAt){return reservations.values().stream().filter(r->r.vehicleId.equals(vehicleId)).noneMatch(r->pickup.isBefore(r.returnAt)&&returnAt.isAfter(r.pickupAt));}
    public synchronized Map<String,Object> reserve(Map<String,Object> input){
        QuoteResult q=calculate(input);
        if(!available(q.vehicleId,q.pickupAt,q.returnAt))throw new Conflict("Vehicle already booked for overlapping dates");
        String customer=required(input,"customerName"); if(customer.length()>100)throw new BadRequest("customerName is too long");
        String email=required(input,"customerEmail");if(email.length()>150||!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"))throw new BadRequest("Invalid customerEmail");
        String id="RES-"+(nextReservation++);
        Reservation r=new Reservation(id,q.vehicleId,q.pickupAt,q.returnAt,customer,email,q.payload);
        reservations.put(id,r);
        Map<String,Object> response=new LinkedHashMap<>(q.payload);
        response.put("reservationId",id);response.put("status","CONFIRMED_DEMO");
        response.put("customerName",customer);response.put("message","Demo reservation created in memory; no payment and no real vehicle reserved.");
        return response;
    }
    public Map<String,Object> reservation(String id){Reservation r=reservations.get(id);if(r==null)return null;Map<String,Object> response=new LinkedHashMap<>(r.quote);response.put("reservationId",id);response.put("status","CONFIRMED_DEMO");response.put("customerName",r.customerName);return response;}
    private record QuoteResult(Map<String,Object> payload,String vehicleId,LocalDateTime pickupAt,LocalDateTime returnAt) {}
    private record Reservation(String id,String vehicleId,LocalDateTime pickupAt,LocalDateTime returnAt,String customerName,String customerEmail,Map<String,Object> quote) {}
    public static final class Conflict extends RuntimeException {public Conflict(String m){super(m);}}
}
