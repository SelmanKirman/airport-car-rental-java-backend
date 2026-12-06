package com.airportrent;
import java.util.*;
/** Standalone regression tests runnable with javac/java (no JUnit dependency). */
public final class RentalServiceTest {
  static int passes=0;
  public static void main(String[] args){
    testValidQuote();testFlightDelayMovesPickup();testAgeValidation();testCapacityValidation();testOverlaps();testAdjacentBookings();testWeekendAndAfterHours();testJsonCodec();
    System.out.println("PASS: "+passes+" backend test groups");
  }
  static Map<String,Object> request(){Map<String,Object> m=new LinkedHashMap<>();m.put("vehicleId","FRA-COM-02");m.put("pickupAt","2027-01-04T10:00:00");m.put("returnAt","2027-01-06T10:00:00");m.put("driverAge",30);m.put("passengers",2);m.put("luggage",2);m.put("insurance","BASIC");m.put("extras",List.of());return m;}
  static void check(boolean b,String label){if(!b)throw new AssertionError(label);}
  static void expectedFailure(Runnable r){boolean thrown=false;try{r.run();}catch(BadRequest e){thrown=true;}check(thrown,"Expected BadRequest");}
  static void testValidQuote(){Map<String,Object> q=new RentalService().quote(request());check(q.get("rentalDays").equals(2),"2 days");check(q.get("totalEur").toString().equals("160.65"),"total calculation with airport fee + 19% VAT");passes++;}
  static void testFlightDelayMovesPickup(){Map<String,Object> m=request();m.put("flightNumber","ET706");m.put("flightScheduledArrival","2027-01-04T08:00:00");m.put("flightEstimatedArrival","2027-01-04T11:30:00");Map<String,Object> q=new RentalService().quote(m);check(q.get("effectivePickupAt").equals("2027-01-04T12:15"),"arrival plus 45m");check(q.get("reportedFlightDelayMinutes").equals(210L),"210min delay");passes++;}
  static void testAgeValidation(){Map<String,Object> m=request();m.put("driverAge",20);expectedFailure(()->new RentalService().quote(m));passes++;}
  static void testCapacityValidation(){Map<String,Object> m=request();m.put("luggage",99);expectedFailure(()->new RentalService().quote(m));passes++;}
  static void testOverlaps(){RentalService s=new RentalService();Map<String,Object> m=request();m.put("customerName","Demo User");m.put("customerEmail","demo@example.com");Map<String,Object> r=s.reserve(m);check(r.get("status").equals("CONFIRMED_DEMO"),"reservation status");check(!s.quote(m).get("available").equals(true),"not available");boolean conflict=false;try{s.reserve(m);}catch(RentalService.Conflict e){conflict=true;}check(conflict,"overlapping booking rejected");passes++;}
  static void testAdjacentBookings(){RentalService s=new RentalService();Map<String,Object> m=request();m.put("customerName","Demo User");m.put("customerEmail","demo@example.com");s.reserve(m);Map<String,Object> second=new LinkedHashMap<>(m);second.put("pickupAt","2027-01-06T10:00:00");second.put("returnAt","2027-01-07T10:00:00");check(s.quote(second).get("available").equals(true),"adjacent periods allowed");passes++;}
  static void testWeekendAndAfterHours(){Map<String,Object> m=request();m.put("pickupAt","2027-01-02T23:00:00");m.put("returnAt","2027-01-03T23:00:00");Map<String,Object> q=new RentalService().quote(m);@SuppressWarnings("unchecked") Map<String,Object> charges=(Map<String,Object>)q.get("chargesEur");check(charges.get("weekendSurcharge").toString().equals("5.50"),"weekend surcharge");check(charges.get("afterHoursFee").toString().equals("35.00"),"after-hours surcharge");passes++;}
  static void testJsonCodec(){String input="{\"a\":[1,true,null,\"hello\\nworld\"],\"b\":{\"x\":2.50}}";check(Json.stringify(Json.parse(input)).contains("hello\\nworld"),"json escaping");passes++;}
}
