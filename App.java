package com.airportrent;

import com.sun.net.httpserver.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.Executors;

/** Java 21 REST server with an optional browser UI. Runs without Maven or dependencies. */
public final class App {
    private static final RentalService SERVICE=new RentalService();
    public static void main(String[] args) throws Exception {
        int port=Integer.parseInt(System.getenv().getOrDefault("PORT","8080"));
        HttpServer server=HttpServer.create(new InetSocketAddress("127.0.0.1",port),0);
        server.createContext("/api/health",ex->handle(ex,()->{requireMethod(ex,"GET");return Map.of("status","ok","application","AirportRent","mode","demo");}));
        server.createContext("/api/vehicles",ex->handle(ex,()->{requireMethod(ex,"GET");String airport=query(ex.getRequestURI().getRawQuery(),"airport");return Map.of("vehicles",SERVICE.vehicles(airport),"count",SERVICE.vehicles(airport).size());}));
        server.createContext("/api/quotes",ex->handle(ex,()->{requireMethod(ex,"POST");return SERVICE.quote(body(ex));}));
        server.createContext("/api/reservations",ex->handle(ex,()->{
            String suffix=ex.getRequestURI().getPath().substring("/api/reservations".length());
            if(suffix.isEmpty()||suffix.equals("/")){requireMethod(ex,"POST");ex.getResponseHeaders().set("X-Demo-Only","true");return new WithStatus(201,SERVICE.reserve(body(ex)));}
            requireMethod(ex,"GET");if(!suffix.matches("/RES-[0-9]+"))throw new HttpFailure(404,"Reservation not found");
            Map<String,Object> r=SERVICE.reservation(suffix.substring(1));if(r==null)throw new HttpFailure(404,"Reservation not found");return r;
        }));
        server.createContext("/",ex->{
            String path=ex.getRequestURI().getPath();
            if(path.equals("/")||path.equals("/index.html")){byte[] b=Files.readAllBytes(Path.of("web/index.html"));send(ex,200,b,"text/html; charset=utf-8");}
            else if(path.equals("/style.css")){send(ex,200,Files.readAllBytes(Path.of("web/style.css")),"text/css; charset=utf-8");}
            else if(path.equals("/app.js")){send(ex,200,Files.readAllBytes(Path.of("web/app.js")),"text/javascript; charset=utf-8");}
            else sendJson(ex,404,Map.of("error","Not found"));
        });
        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();System.out.println("AirportRent running at http://localhost:"+port);System.out.println("Try GET /api/health, GET /api/vehicles, POST /api/quotes");
    }
    private interface Request {Object run() throws Exception;}
    private record WithStatus(int status,Object data) {}
    private static final class HttpFailure extends RuntimeException{final int status;HttpFailure(int status,String message){super(message);this.status=status;}}
    private static void handle(HttpExchange ex,Request r) throws IOException {
        try {Object response=r.run();if(response instanceof WithStatus s)sendJson(ex,s.status,s.data);else sendJson(ex,200,response);}
        catch(RentalService.Conflict e){sendJson(ex,409,Map.of("error",e.getMessage()));}
        catch(BadRequest|IllegalArgumentException e){sendJson(ex,400,Map.of("error",e.getMessage()));}
        catch(HttpFailure e){sendJson(ex,e.status,Map.of("error",e.getMessage()));}
        catch(Exception e){e.printStackTrace();sendJson(ex,500,Map.of("error","Internal server error"));}
    }
    private static void requireMethod(HttpExchange ex,String method){if(!ex.getRequestMethod().equals(method))throw new HttpFailure(405,"Use "+method);}
    private static Map<String,Object> body(HttpExchange ex) throws IOException{
        String type=ex.getRequestHeaders().getFirst("Content-Type");if(type==null||!type.toLowerCase(Locale.ROOT).startsWith("application/json"))throw new BadRequest("Set Content-Type: application/json");
        byte[] bytes=ex.getRequestBody().readNBytes(65537);if(bytes.length>65536)throw new BadRequest("JSON payload too large");return Json.object(new String(bytes,StandardCharsets.UTF_8));
    }
    private static String query(String raw,String key){if(raw==null)return null;for(String p:raw.split("&")){String[] parts=p.split("=",2);if(URLDecoder.decode(parts[0],StandardCharsets.UTF_8).equals(key))return parts.length>1?URLDecoder.decode(parts[1],StandardCharsets.UTF_8):"";}return null;}
    private static void sendJson(HttpExchange ex,int status,Object payload) throws IOException {send(ex,status,Json.stringify(payload).getBytes(StandardCharsets.UTF_8),"application/json; charset=utf-8");}
    private static void send(HttpExchange ex,int status,byte[] content,String contentType) throws IOException{ex.getResponseHeaders().set("Content-Type",contentType);ex.getResponseHeaders().set("Cache-Control","no-store");ex.getResponseHeaders().set("X-Content-Type-Options","nosniff");ex.sendResponseHeaders(status,content.length);try(OutputStream out=ex.getResponseBody()){out.write(content);}}
}
