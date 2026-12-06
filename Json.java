package com.airportrent;

import java.util.*;

/** Small JSON codec with no external dependencies; sufficient for a self-contained Java 21 demo. */
public final class Json {
    private Json() {}
    public static Object parse(String text) { Parser p = new Parser(text); Object value = p.value(); p.ws(); if (p.i != text.length()) throw new IllegalArgumentException("Trailing JSON content"); return value; }
    public static Map<String,Object> object(String text) { Object v=parse(text); if (!(v instanceof Map<?,?> m)) throw new IllegalArgumentException("Expected a JSON object"); @SuppressWarnings("unchecked") Map<String,Object> obj=(Map<String,Object>)m; return obj; }
    public static String stringify(Object value) {
        if (value==null) return "null";
        if (value instanceof String s) return "\""+escape(s)+"\"";
        if (value instanceof Number || value instanceof Boolean) return value.toString();
        if (value instanceof Map<?,?> m) { StringJoiner j=new StringJoiner(",","{","}"); for(var e:m.entrySet()) j.add(stringify(e.getKey().toString())+":"+stringify(e.getValue())); return j.toString(); }
        if (value instanceof Collection<?> c) { StringJoiner j=new StringJoiner(",","[","]"); for (Object x:c) j.add(stringify(x)); return j.toString(); }
        throw new IllegalArgumentException("Cannot serialize "+value.getClass());
    }
    private static String escape(String s) { StringBuilder b=new StringBuilder(); for(char c:s.toCharArray()) { switch(c) { case '\"' -> b.append("\\\""); case '\\' -> b.append("\\\\"); case '\n' -> b.append("\\n"); case '\r' -> b.append("\\r"); case '\t' -> b.append("\\t"); default -> { if(c<32) b.append(String.format("\\u%04x",(int)c)); else b.append(c); } } } return b.toString(); }
    private static final class Parser {
        final String s; int i=0;
        Parser(String s) {this.s=s;}
        void ws(){while(i<s.length()&&Character.isWhitespace(s.charAt(i))) i++;}
        boolean take(char c){ws();if(i<s.length()&&s.charAt(i)==c){i++;return true;}return false;}
        void expect(char c){if(!take(c))throw error("Expected '"+c+"'");}
        RuntimeException error(String msg){return new IllegalArgumentException(msg+" at index "+i);}
        Object value(){ws();if(i>=s.length())throw error("Unexpected end"); char c=s.charAt(i);
            if(c=='\"')return str(); if(c=='{')return obj(); if(c=='[')return arr();
            if(s.startsWith("true",i)){i+=4;return true;} if(s.startsWith("false",i)){i+=5;return false;} if(s.startsWith("null",i)){i+=4;return null;}
            if(c=='-'||Character.isDigit(c))return number(); throw error("Unexpected character");
        }
        String str(){expect('"');StringBuilder b=new StringBuilder();while(i<s.length()){char c=s.charAt(i++);if(c=='"')return b.toString();if(c=='\\'){if(i>=s.length())throw error("Invalid escape");char e=s.charAt(i++);switch(e){case '"' -> b.append('"');case '\\' -> b.append('\\');case '/' -> b.append('/');case 'b' -> b.append('\b');case 'f' -> b.append('\f');case 'n' -> b.append('\n');case 'r' -> b.append('\r');case 't' -> b.append('\t');case 'u' -> {if(i+4>s.length())throw error("Invalid Unicode escape");try{b.append((char)Integer.parseInt(s.substring(i,i+4),16));}catch(NumberFormatException ex){throw error("Invalid Unicode escape");}i+=4;}default -> throw error("Unknown escape");}}else{if(c<32)throw error("Unescaped control character");b.append(c);}}throw error("Unterminated string");}
        Map<String,Object> obj(){expect('{');Map<String,Object> m=new LinkedHashMap<>();if(take('}'))return m;do{ws();if(i>=s.length()||s.charAt(i)!='"')throw error("Expected object key");String k=str();expect(':');m.put(k,value());}while(take(','));expect('}');return m;}
        List<Object> arr(){expect('[');List<Object> a=new ArrayList<>();if(take(']'))return a;do{a.add(value());}while(take(','));expect(']');return a;}
        Number number(){int start=i; if(s.charAt(i)=='-')i++;if(i>=s.length())throw error("Invalid number"); if(s.charAt(i)=='0')i++;else{if(!Character.isDigit(s.charAt(i)))throw error("Invalid number");while(i<s.length()&&Character.isDigit(s.charAt(i)))i++;}if(i<s.length()&&s.charAt(i)=='.'){i++;if(i>=s.length()||!Character.isDigit(s.charAt(i)))throw error("Invalid fraction");while(i<s.length()&&Character.isDigit(s.charAt(i)))i++;}if(i<s.length()&&(s.charAt(i)=='e'||s.charAt(i)=='E')){i++;if(i<s.length()&&(s.charAt(i)=='+'||s.charAt(i)=='-'))i++;if(i>=s.length()||!Character.isDigit(s.charAt(i)))throw error("Invalid exponent");while(i<s.length()&&Character.isDigit(s.charAt(i)))i++;}try{return new java.math.BigDecimal(s.substring(start,i));}catch(NumberFormatException ex){throw error("Invalid number");}}
    }
}
