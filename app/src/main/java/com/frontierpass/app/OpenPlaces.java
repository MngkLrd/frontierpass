package com.frontierpass.app;
import android.net.Uri;
import org.json.*;
import java.util.*;
import java.net.*;
import java.io.*;

final class OpenPlaces {
 static final String OSM="https://nominatim.openstreetmap.org", MANGROVE="https://api.mangrove.reviews";
 private static final Map<String,String> cache=new LinkedHashMap<>();
 private static long lastOsm;
 static String enc(String s){return Uri.encode(s);}
 private static String get(String url,boolean osm)throws Exception{
  synchronized(cache){if(osm&&cache.containsKey(url))return cache.get(url);}
  if(osm)synchronized(OpenPlaces.class){long wait=1100-(System.currentTimeMillis()-lastOsm);if(wait>0)Thread.sleep(wait);lastOsm=System.currentTimeMillis();}
  HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
  try{
   c.setConnectTimeout(12000);c.setReadTimeout(18000);c.setInstanceFollowRedirects(false);
   c.setRequestProperty("User-Agent","FrontierPass/0.3.0 (Android; https://github.com/MngkLrd/frontierpass)");
   c.setRequestProperty("Accept","application/json");
   int status=c.getResponseCode();if(status!=200)throw new IOException("HTTP "+status);
   ByteArrayOutputStream out=new ByteArrayOutputStream();
   try(InputStream in=c.getInputStream()){byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1){if(out.size()+n>5000000)throw new IOException("Response too large");out.write(b,0,n);}}
   String body=out.toString("UTF-8");
   if(osm)synchronized(cache){if(cache.size()>=40)cache.remove(cache.keySet().iterator().next());cache.put(url,body);}
   return body;
  }finally{c.disconnect();}
 }
 static JSONArray search(String q,String geocoder)throws Exception{
  JSONArray arr=new JSONArray(get(geocoder+"/search?format=jsonv2&addressdetails=1&namedetails=1&limit=15&accept-language=ru,en&q="+enc(q),true)),out=new JSONArray();
  for(int i=0;i<arr.length();i++){
   JSONObject x=arr.getJSONObject(i);String name=x.optString("name","").trim();
   String kind=x.optString("category",x.optString("class",""));
   if(name.isEmpty()||!Arrays.asList("amenity","shop","tourism","leisure","craft","office","healthcare").contains(kind))continue;
   JSONObject names=x.optJSONObject("namedetails");String original=names==null?name:names.optString("name",name);
   double lat=x.optDouble("lat",Double.NaN),lon=x.optDouble("lon",Double.NaN);
   if(!Double.isFinite(lat)||!Double.isFinite(lon)||Math.abs(lat)>90||Math.abs(lon)>180)continue;
   String sub=String.format(Locale.US,"geo:%.7f,%.7f;u=30?q=%s",lat,lon,enc(original));
   out.put(new JSONObject().put("id","osm-"+x.optString("osm_type")+"-"+x.optString("osm_id")).put("name",name).put("address",x.optString("display_name")).put("category",category(x.optString("type"))).put("subject",sub).put("osm",true));
  }return out;
 }
 static String category(String x){switch(x){case "restaurant":return "Ресторан";case "cafe":return "Кафе";case "fast_food":return "Фастфуд";case "bar":case "pub":return "Бар";case "hotel":return "Отель";case "clinic":return "Клиника";default:return "Заведение";}}
 static String name(String sub){int i=sub.indexOf('?');if(i<0)return "";for(String p:sub.substring(i+1).split("&"))if(p.startsWith("q="))return Uri.decode(p.substring(2)).trim();return "";}
 static String coords(String sub){return sub.startsWith("geo:")?sub.substring(4).split("[;?]",2)[0]:"";}
 static boolean valid(String sub){try{String[] a=coords(sub).split(",");double lat=Double.parseDouble(a[0]),lon=Double.parseDouble(a[1]);return Double.isFinite(lat)&&Double.isFinite(lon)&&Math.abs(lat)<=90&&Math.abs(lon)<=180;}catch(Exception e){return false;}}
 static JSONArray reviewed(String q)throws Exception{
  JSONArray arr=new JSONObject(get(MANGROVE+"/reviews?scheme=geo&opinionated=true&limit=60"+(q.isEmpty()?"":"&q="+enc(q)),false)).getJSONArray("reviews");
  Map<String,JSONObject> places=new LinkedHashMap<>();
  for(int i=0;i<arr.length();i++){
   JSONObject row=arr.optJSONObject(i);if(row==null)continue;JSONObject payload=row.optJSONObject("payload");if(payload==null)continue;
   String sub=row.optString("original_sub","");if(sub.isEmpty()||sub.equals("null"))sub=payload.optString("sub","");
   String name=name(sub);if(name.isEmpty()||!valid(sub))continue;
   JSONObject r=review(row);if(r==null)continue;
   JSONObject p=places.get(sub);if(p==null){if(places.size()>=25)continue;p=new JSONObject().put("id","mangrove-"+sub).put("name",name).put("address",coords(sub)).put("category","Место с отзывами").put("subject",sub).put("reviews",new JSONArray());places.put(sub,p);}
   p.getJSONArray("reviews").put(r);
  }
  JSONArray out=new JSONArray();for(JSONObject p:places.values())out.put(p);return out;
 }
 static JSONArray reviews(String sub)throws Exception{
  JSONArray arr=new JSONObject(get(MANGROVE+"/reviews?sub="+enc(sub)+"&limit=100",false)).getJSONArray("reviews"),out=new JSONArray();
  for(int i=0;i<arr.length();i++){JSONObject row=arr.optJSONObject(i);if(row==null)continue;JSONObject r=review(row);if(r!=null)out.put(r);}return out;
 }
 static JSONObject review(JSONObject row)throws JSONException{
  JSONObject p=row.optJSONObject("payload");if(p==null)return null;
  String opinion=p.isNull("opinion")?"":p.optString("opinion","").trim();if(opinion.isEmpty())return null;
  double rating=p.optDouble("rating",Double.NaN);double stars=Double.isFinite(rating)&&rating>=0&&rating<=100?1+4*rating/100:0;
  JSONObject meta=p.optJSONObject("metadata");String author=meta==null?"":meta.optString("nickname","");
  String sig=row.optString("signature","");
  return new JSONObject().put("source","Mangrove").put("text",opinion).put("rating",stars).put("author",author).put("url",sig.isEmpty()?"https://mangrove.reviews/":MANGROVE+"/review/"+enc(sig));
 }
}
