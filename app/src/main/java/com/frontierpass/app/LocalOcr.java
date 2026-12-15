package com.frontierpass.app;
import android.content.Context;
import android.graphics.*;
import android.net.Uri;
import com.googlecode.tesseract.android.TessBaseAPI;
import java.io.*;
import java.nio.charset.StandardCharsets;

final class LocalOcr {
 static String readText(Context c,Uri uri)throws IOException{
  try(InputStream in=c.getContentResolver().openInputStream(uri)){
   if(in==null)throw new IOException("No input");
   ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[8192];int n;
   while((n=in.read(b))!=-1){if(out.size()+n>800000)throw new IOException("File too large");out.write(b,0,n);}
   String s=new String(out.toByteArray(),StandardCharsets.UTF_8);if(s.indexOf('\0')>=0)throw new IOException("Not text");return s.replace("\ufeff","");
  }
 }
 private static synchronized File models(Context c)throws IOException{
  File root=new File(c.getFilesDir(),"ocr-4.1.0"),dir=new File(root,"tessdata");
  if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("Cannot create OCR data directory");
  for(String lang:new String[]{"rus","eng"}){
   File dst=new File(dir,lang+".traineddata");if(dst.isFile()&&dst.length()>1000000)continue;
   File tmp=new File(dir,lang+".tmp");
   try(InputStream in=c.getAssets().open("tessdata/"+lang+".traineddata");OutputStream out=new FileOutputStream(tmp)){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)out.write(b,0,n);}
   if(!tmp.renameTo(dst))throw new IOException("Cannot save OCR model");
  }return root;
 }
 static String read(Context c,Uri uri)throws IOException{
  BitmapFactory.Options opts=new BitmapFactory.Options();opts.inJustDecodeBounds=true;
  try(InputStream in=c.getContentResolver().openInputStream(uri)){BitmapFactory.decodeStream(in,null,opts);}
  if(opts.outWidth<=0||opts.outHeight<=0)throw new IOException("Not an image");
  opts.inSampleSize=1;while((long)opts.outWidth*opts.outHeight/((long)opts.inSampleSize*opts.inSampleSize)>12000000L)opts.inSampleSize*=2;
  opts.inJustDecodeBounds=false;opts.inPreferredConfig=Bitmap.Config.ARGB_8888;
  Bitmap bitmap;try(InputStream in=c.getContentResolver().openInputStream(uri)){bitmap=BitmapFactory.decodeStream(in,null,opts);}
  if(bitmap==null)throw new IOException("Cannot decode image");
  TessBaseAPI tess=null;
  try{tess=new TessBaseAPI();if(!tess.init(models(c).getAbsolutePath(),"rus+eng",TessBaseAPI.OEM_LSTM_ONLY))throw new IOException("OCR model initialization failed");
   tess.setPageSegMode(TessBaseAPI.PageSegMode.PSM_AUTO);tess.setImage(bitmap);String text=tess.getUTF8Text();return text==null?"":text;
  }finally{if(tess!=null)tess.recycle();bitmap.recycle();}
 }
}
