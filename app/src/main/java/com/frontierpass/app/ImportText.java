package com.frontierpass.app;
import java.util.*;
import java.util.regex.*;
final class ImportText {
 static String source(String text){
  if(text==null)return "";
  String v=text.toLowerCase(Locale.ROOT);
  if(v.contains("yandex.ru/maps")||v.contains("yandex.com/maps")||v.contains("maps.yandex.ru"))return "Яндекс Карты";
  if(v.contains("google.com/maps")||v.contains("maps.app.goo.gl")||v.contains("goo.gl/maps"))return "Google Maps";
  if(v.contains("2gis.ru")||v.contains("2gis.kz")||v.contains("2gis.com"))return "2ГИС";
  if(v.contains("flamp.ru"))return "Flamp";if(v.contains("zoon.ru"))return "Zoon";
  if(v.contains("tripadvisor."))return "Tripadvisor";if(v.contains("otzovik.com"))return "Отзовик";
  if(v.contains("irecommend.ru"))return "IRecommend";return "";
 }
 static List<Analyzer.Review> parse(String body,String source,boolean perLine){
  List<Analyzer.Review> result=new ArrayList<>();
  String cleaned=body.replace("\r\n","\n").replace('\r','\n').trim();
  String[] chunks=cleaned.split(perLine?"\\n+":"\\n[ \\t]*\\n+");
  Pattern rating=Pattern.compile("^([1-5](?:[.,]\\d+)?)\\s*\\|\\s*");
  for(String block:chunks){
   String t=block.trim();double value=0;Matcher m=rating.matcher(t);
   if(m.find()){try{double n=Double.parseDouble(m.group(1).replace(',','.'));if(n>=1&&n<=5){value=n;t=t.substring(m.end()).trim();}}catch(NumberFormatException ignored){}}
   StringBuilder b=new StringBuilder();for(String line:t.split("\\n")){String ln=line.trim();if(ln.matches("(?i)https?://\\S+"))continue;if(!ln.isEmpty()){if(b.length()>0)b.append(' ');b.append(ln);}}
   String text=b.toString();if(!Analyzer.normalize(text).isEmpty())result.add(new Analyzer.Review(source,text,value,""));
   if(result.size()>=1000)break;
  }return result;
 }
}
