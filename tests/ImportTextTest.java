package com.frontierpass.app;
public class ImportTextTest{
 public static void main(String[] args){
  if(!ImportText.source("https://2gis.ru/abc").equals("2ГИС"))throw new AssertionError("source");
  var rs=ImportText.parse("5|Вкусная еда\nВежливый персонал\n\n2|Долго ждали","Яндекс Карты",false);
  if(rs.size()!=2||rs.get(0).rating!=5||!rs.get(0).text.contains("Вежливый")||rs.get(1).rating!=2)throw new AssertionError("blocks");
  if(!ImportText.parse("https://google.com/maps","Google Maps",false).isEmpty())throw new AssertionError("link only");
  if(ImportText.parse("one\ntwo","Test",true).size()!=2)throw new AssertionError("lines");
  System.out.println("Import parser passed");
 }
}
