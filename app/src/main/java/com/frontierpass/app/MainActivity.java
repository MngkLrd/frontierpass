package com.frontierpass.app;

import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.*;
import android.widget.*;
import android.text.*;
import org.json.*;
import java.util.*;
import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    private final int BG=0xffF5F6F1, WHITE=0xffffffff, INK=0xff142C25, MUTED=0xff68756e, GREEN=0xff176B53, PALE=0xffE1F1E6, RED=0xffA33B39, PINK=0xffFBE9E5;
    private LinearLayout shell,content,nav,results;
    private final List<Place> local=new ArrayList<>(), remote=new ArrayList<>();
    private final Set<String> favorites=new HashSet<>();
    private int screen=0, generation=0; private String query="", endpoint="";
    private EditText search; private Place active; private SharedPreferences prefs;
    private static class Place {
        String id,name,address,category; boolean demo,online;
        final List<Analyzer.Review> reviews=new ArrayList<>();
        Place(String i,String n,String a,String c,boolean d){id=i;name=n;address=a;category=c;demo=d;}
        Analyzer.Result report(){return Analyzer.analyze(reviews);}
    }
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        prefs=getSharedPreferences("frontier",MODE_PRIVATE);
        endpoint=prefs.getString("endpoint","");
        favorites.addAll(prefs.getStringSet("favorites",Collections.emptySet()));
        demos();load(); home();
        if(Intent.ACTION_SEND.equals(getIntent().getAction())) importer(getIntent().getStringExtra(Intent.EXTRA_TEXT));
    }
    @Override protected void onNewIntent(Intent i){super.onNewIntent(i);if(Intent.ACTION_SEND.equals(i.getAction()))importer(i.getStringExtra(Intent.EXTRA_TEXT));}
    @Override public void onBackPressed(){if(active!=null||screen!=0)home();else super.onBackPressed();}
    private int dp(float x){return (int)(x*getResources().getDisplayMetrics().density+.5f);}
    private GradientDrawable shape(int color,int radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;}
    private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private TextView text(String s,int size,int color,boolean bold){TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);v.setFontFeatureSettings("kern");if(bold)v.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return v;}
    private void gap(LinearLayout p,int n){View v=new View(this);p.addView(v,new LinearLayout.LayoutParams(1,dp(n)));}
    private void add(LinearLayout p,View v){p.addView(v,new LinearLayout.LayoutParams(-1,-2));}
    private void pad(View v,int n){v.setPadding(dp(n),dp(n),dp(n),dp(n));}
    private TextView button(String s,int color,int bg,Runnable action){TextView v=text(s,14,color,true);v.setGravity(Gravity.CENTER);v.setBackground(shape(bg,14));pad(v,14);v.setOnClickListener(w->action.run());return v;}
    private LinearLayout card(LinearLayout p){LinearLayout c=column();pad(c,16);c.setBackground(shape(WHITE,20));add(p,c);gap(p,12);return c;}
    private void heading(LinearLayout p,String title,String sub){add(p,text(title,26,INK,true));gap(p,5);add(p,text(sub,14,MUTED,false));gap(p,18);}
    private void section(LinearLayout p,String s){add(p,text(s,18,INK,true));gap(p,10);}
    private EditText field(String hint,boolean multi){EditText e=new EditText(this);e.setTextColor(INK);e.setHintTextColor(MUTED);e.setHint(hint);e.setTextSize(15);e.setBackground(shape(WHITE,14));pad(e,14);e.setSingleLine(!multi);if(multi){e.setMinLines(5);e.setGravity(Gravity.TOP);}return e;}
    private void base(int tab){
        screen=tab;active=null;generation++;
        shell=column();shell.setBackgroundColor(BG);
        LinearLayout brand=row();brand.setPadding(dp(20),dp(15),dp(20),dp(12));
        TextView logo=text("F.",24,WHITE,true);logo.setGravity(Gravity.CENTER);logo.setBackground(shape(GREEN,12));brand.addView(logo,new LinearLayout.LayoutParams(dp(42),dp(42)));
        TextView title=text("  FrontierPass",21,INK,true);brand.addView(title,new LinearLayout.LayoutParams(0,-2,1));brand.addView(text("ALPHA 0.1",11,MUTED,true));add(shell,brand);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);content=column();content.setPadding(dp(20),dp(10),dp(20),dp(20));scroll.addView(content);shell.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        nav=row();nav.setPadding(dp(8),dp(6),dp(8),dp(10));nav.setBackgroundColor(WHITE);
        String[] names={"Поиск","Избранное","Импорт","Настройки"};
        Runnable[] actions={this::home,this::saved,()->importer(null),this::settings};
        for(int i=0;i<names.length;i++){TextView b=button(names[i],i==tab?GREEN:MUTED,i==tab?PALE:WHITE,actions[i]);b.setTextSize(12);b.setPadding(dp(3),dp(13),dp(3),dp(13));nav.addView(b,new LinearLayout.LayoutParams(0,-2,1));}
        add(shell,nav);setContentView(shell);
    }
    private String fmt(double n){return String.format(Locale.US,"%.1f",n).replace('.',',');}
    private String score(Analyzer.Result a){return a.rated==0?"—":fmt(a.average)+" / 5";}
    private void home(){
        base(0);heading(content,"Выбирайте осознанно","Отзывы из разных источников в одной понятной карточке.");
        search=field("Название, адрес или категория",false);search.setText(query);add(content,search);gap(content,10);
        if(!endpoint.isEmpty()){add(content,button("Поиск по подключённому API",WHITE,GREEN,()->onlineSearch(search.getText().toString())));gap(content,10);}
        else {add(content,text("Офлайн-режим · демо и ваши импортированные отзывы",12,MUTED,false));gap(content,10);}
        results=column();add(content,results);renderSearch();
        search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){} public void onTextChanged(CharSequence s,int st,int before,int count){query=s.toString();generation++;remote.clear();renderSearch();}public void afterTextChanged(Editable e){}});
    }
    private void renderSearch(){
        if(results==null)return;results.removeAllViews();String q=query.trim().toLowerCase(Locale.ROOT);int count=0;
        for(Place p:remote){placeCard(results,p);count++;}
        for(Place p:local)if((p.name+" "+p.address+" "+p.category).toLowerCase(Locale.ROOT).contains(q)){placeCard(results,p);count++;}
        if(count==0){add(results,text("Ничего не найдено. Попробуйте другое название или импортируйте отзывы.",15,MUTED,false));}
    }
    private void placeCard(LinearLayout parent,Place p){
        Analyzer.Result a=p.report();LinearLayout c=card(parent);LinearLayout r=row();
        LinearLayout name=column();add(name,text(p.name,20,INK,true));gap(name,4);add(name,text(p.category+" · "+p.address,13,MUTED,false));r.addView(name,new LinearLayout.LayoutParams(0,-2,1));
        TextView rating=text(score(a),20,GREEN,true);r.addView(rating);add(c,r);gap(c,11);
        add(c,text(a.reviews.size()+" отзывов · "+a.sources.size()+" источников",13,MUTED,false));gap(c,7);
        add(c,text(p.demo?"ДЕМО · ВЫМЫШЛЕННЫЕ ДАННЫЕ":p.online?"ПОДКЛЮЧЁННЫЙ API":"ЛОКАЛЬНЫЙ ИМПОРТ",11,GREEN,true));gap(c,11);
        for(Analyzer.Topic t:a.topics)if(t.positive>0){add(c,text("+ "+t.name+" · "+t.positive+" положит. упомин.",13,GREEN,false));break;}
        for(Analyzer.Topic t:a.topics)if(t.negative>0){add(c,text("− "+t.name+" · "+t.negative+" негатив. упомин.",13,RED,false));break;}
        gap(c,10);add(c,button("Открыть анализ",GREEN,PALE,()->detail(p)));
    }
    private void detail(Place p){
        base(screen);active=p;add(content,button("‹  Назад",GREEN,PALE,this::home));gap(content,14);heading(content,p.name,p.category+" · "+p.address);
        Analyzer.Result a=p.report();LinearLayout c=card(content);add(c,text(score(a),40,GREEN,true));add(c,text(a.rated+" оценок из "+a.reviews.size()+" уникальных отзывов",14,MUTED,false));gap(c,10);
        add(c,text(p.demo?"Демонстрационные данные. Все отзывы вымышлены.":p.online?"Данные подключённого API; полнота зависит от поставщика.":"Отзывы добавлены пользователем.",13,MUTED,false));
        if(!p.online){gap(c,12);add(c,button(favorites.contains(p.id)?"Убрать из избранного":"Сохранить в избранное",GREEN,PALE,()->{if(!favorites.add(p.id))favorites.remove(p.id);prefs.edit().putStringSet("favorites",new HashSet<>(favorites)).apply();detail(p);}));}
        if(a.duplicates>0){gap(c,8);add(c,text("Исключено точных текстовых дублей: "+a.duplicates,13,MUTED,false));}
        section(content,"Что нравится");topicList(content,a,true);
        section(content,"На что жалуются");topicList(content,a,false);
        section(content,"Источники");LinearLayout src=card(content);
        for(String s:a.sources.keySet()){double[] v=a.scores.get(s);add(src,text(s+" · "+a.sources.get(s)+" отзывов"+(v==null?" · без оценок":" · "+fmt(v[0]/v[1])+" / 5 ("+(int)v[1]+" оценок)"),15,INK,false));gap(src,10);}
        if(a.sources.isEmpty())add(src,text("Источников пока нет.",14,MUTED,false));
        add(content,text("Сводка основана на словарных правилах. Один отзыв может затрагивать несколько тем. Нейтральные и неоднозначные фразы не включены в плюсы и минусы.",12,MUTED,false));gap(content,14);
        section(content,"Исходные отзывы");
        for(Analyzer.Review v:a.reviews){LinearLayout item=card(content);add(item,text(v.source+(v.rating>0?" · "+fmt(v.rating)+" / 5":""),13,GREEN,true));gap(item,6);add(item,text(v.text,15,INK,false));
            if(v.url.startsWith("https://")||v.url.startsWith("http://")){gap(item,8);add(item,button("Перейти к источнику",GREEN,PALE,()->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(v.url)));}catch(Exception e){toast("Не удалось открыть ссылку");}}));}
        }
    }
    private void topicList(LinearLayout parent,Analyzer.Result a,boolean positive){
        LinearLayout c=card(parent);List<Analyzer.Topic> list=new ArrayList<>(a.topics);list.sort((x,y)->Integer.compare(positive?y.positive:y.negative,positive?x.positive:x.negative));int shown=0;
        for(Analyzer.Topic t:list){int n=positive?t.positive:t.negative;if(n==0)continue;shown++;LinearLayout r=row();r.addView(text(t.name,15,INK,true),new LinearLayout.LayoutParams(0,-2,1));r.addView(text(n+" / "+t.total(),13,positive?GREEN:RED,true));add(c,r);gap(c,6);LinearLayout bar=row();bar.setBackground(shape(positive?PALE:PINK,5));View fill=new View(this);fill.setBackground(shape(positive?GREEN:RED,5));bar.addView(fill,new LinearLayout.LayoutParams(0,dp(7),n));if(t.total()>n)bar.addView(new View(this),new LinearLayout.LayoutParams(0,dp(7),t.total()-n));add(c,bar);gap(c,12);}
        if(shown==0)add(c,text("Недостаточно однозначных упоминаний.",14,MUTED,false));
    }
    private void saved(){
        base(1);heading(content,"Избранное","Сохраняйте места и сравнивайте их по отзывам.");
        List<Place> selected=new ArrayList<>();for(Place p:local)if(favorites.contains(p.id))selected.add(p);
        if(selected.size()>1){LinearLayout c=card(content);section(c,"Сравнение");for(Place p:selected){Analyzer.Result a=p.report();add(c,text(p.name+" · "+score(a)+" · "+a.rated+" оценок",15,INK,true));for(Analyzer.Topic t:a.topics)if(t.total()>0)add(c,text(t.name+": +"+t.positive+" / −"+t.negative+" / нейтр. "+t.neutral,12,MUTED,false));gap(c,12);}}
        if(selected.isEmpty())add(content,text("Добавьте заведение из карточки анализа.",15,MUTED,false));
        for(Place p:selected)placeCard(content,p);
    }
    private void importer(String shared){
        base(2);heading(content,"Добавить отзывы","Добавляйте разрешённые к использованию тексты из нескольких источников.");
        EditText name=field("Название заведения",false),address=field("Город и адрес",false),category=field("Категория (например, кафе)",false),source=field("Название источника",false),raw=field("Один отзыв на строку. Необязательно: 4|Текст отзыва",true);
        if(shared!=null)raw.setText(shared);
        for(EditText f:new EditText[]{name,address,category,source,raw}){add(content,f);gap(content,10);}
        add(content,text("Для объединения источников используйте то же название и адрес. Без адреса каждый импорт создаёт отдельную карточку. Оценка 1–5 необязательна.",13,MUTED,false));gap(content,12);
        add(content,button("Сохранить и проанализировать",WHITE,GREEN,()->{
            String n=name.getText().toString().trim(),ad=address.getText().toString().trim(),s=source.getText().toString().trim(),cat=category.getText().toString().trim(),body=raw.getText().toString().trim();
            if(n.isEmpty()||s.isEmpty()||body.isEmpty()){toast("Укажите название, источник и отзывы");return;}
            if(body.length()>200000){toast("Слишком большой импорт (до 200 000 символов)");return;}
            Place p=null;for(Place v:local)if(!ad.isEmpty()&&!v.demo&&v.name.equalsIgnoreCase(n)&&v.address.equalsIgnoreCase(ad)){p=v;break;}
            if(p==null){p=new Place(UUID.randomUUID().toString(),n,ad,cat.isEmpty()?"Заведение":cat,false);local.add(p);}
            for(String line:body.split("\\r?\\n")){String t=line.trim();if(t.isEmpty())continue;double rating=0;int sep=t.indexOf('|');if(sep>0){try{double x=Double.parseDouble(t.substring(0,sep).trim().replace(',','.'));if(x>=1&&x<=5){rating=x;t=t.substring(sep+1).trim();}}catch(Exception ignored){}}if(!t.isEmpty())p.reviews.add(new Analyzer.Review(s,t,rating,""));}
            save();detail(p);
        }));
    }
    private void settings(){
        base(3);heading(content,"Настройки","Подключение источников и управление данными.");
        LinearLayout c=card(content);section(c,"HTTPS API");EditText url=field("https://api.example.org",false);url.setText(endpoint);add(c,url);gap(c,10);
        add(c,text("Необязательный сервер с разрешёнными источниками. Отправляется только поисковая строка. В этой версии сервер не входит в поставку.",13,MUTED,false));gap(c,12);
        add(c,button("Сохранить",WHITE,GREEN,()->{String v=url.getText().toString().trim().replaceAll("/+$","");try{URI u=URI.create(v);if(!v.isEmpty()&&(!"https".equalsIgnoreCase(u.getScheme())||u.getHost()==null||u.getUserInfo()!=null||u.getQuery()!=null||u.getFragment()!=null))throw new IllegalArgumentException();}catch(Exception e){toast("Введите корректный HTTPS адрес");return;}endpoint=v;remote.clear();prefs.edit().putString("endpoint",v).apply();toast("Сохранено");}));
        LinearLayout d=card(content);section(d,"Локальные данные");add(d,text("Импортированные отзывы и избранное хранятся на устройстве. API-ответы остаются только в памяти.",13,MUTED,false));gap(d,12);add(d,button("Очистить импорт и избранное",RED,PINK,()->new AlertDialog.Builder(this).setTitle("Удалить локальные данные?").setMessage("Демонстрационные заведения останутся.").setNegativeButton("Отмена",null).setPositiveButton("Удалить",(di,w)->{local.removeIf(p->!p.demo);favorites.clear();save();prefs.edit().remove("favorites").apply();toast("Удалено");}).show()));
    }
    private void onlineSearch(String q){
        if(q.trim().isEmpty()){toast("Введите название");return;}final int ticket=++generation;final String base=endpoint;remote.clear();renderSearch();add(results,text("Загрузка из API…",14,MUTED,false));
        new Thread(()->{
            List<Place> found=new ArrayList<>();String error=null;HttpURLConnection con=null;
            try{
                URL u=new URL(base+"/v1/places?q="+URLEncoder.encode(q,"UTF-8"));con=(HttpURLConnection)u.openConnection();con.setInstanceFollowRedirects(false);con.setConnectTimeout(8000);con.setReadTimeout(12000);con.setRequestProperty("Accept","application/json");
                if(con.getResponseCode()!=200)throw new IOException("HTTP "+con.getResponseCode());
                ByteArrayOutputStream out=new ByteArrayOutputStream();try(InputStream in=con.getInputStream()){byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1){if(out.size()+n>2_000_000)throw new IOException("Ответ слишком большой");out.write(b,0,n);}}
                JSONArray arr=new JSONObject(out.toString("UTF-8")).getJSONArray("places");for(int i=0;i<Math.min(arr.length(),100);i++){Place p=decode(arr.getJSONObject(i));p.online=true;found.add(p);}
            }catch(Exception e){error="Не удалось загрузить API: "+e.getClass().getSimpleName();}finally{if(con!=null)con.disconnect();}
            final String msg=error;runOnUiThread(()->{if(ticket!=generation||screen!=0||active!=null||isFinishing())return;remote.clear();remote.addAll(found);renderSearch();if(msg!=null)add(results,text(msg,14,RED,false));else if(found.isEmpty())add(results,text("API не вернул результатов.",14,MUTED,false));});
        }).start();
    }
    private Place decode(JSONObject j)throws JSONException{
        Place p=new Place(j.optString("id",UUID.randomUUID().toString()),j.getString("name"),j.optString("address",""),j.optString("category","Заведение"),false);
        JSONArray a=j.optJSONArray("reviews");if(a!=null)for(int i=0;i<Math.min(a.length(),10000);i++){JSONObject v=a.getJSONObject(i);p.reviews.add(new Analyzer.Review(v.optString("source"),v.optString("text"),v.optDouble("rating",0),v.optString("url")));}return p;
    }
    private void load(){try{JSONArray a=new JSONArray(prefs.getString("places","[]"));for(int i=0;i<a.length();i++)local.add(decode(a.getJSONObject(i)));}catch(Exception e){toast("Не удалось прочитать сохранённые данные");}}
    private void save(){try{JSONArray a=new JSONArray();for(Place p:local)if(!p.demo&&!p.online){JSONObject j=new JSONObject();j.put("id",p.id);j.put("name",p.name);j.put("address",p.address);j.put("category",p.category);JSONArray rs=new JSONArray();for(Analyzer.Review r:p.reviews){JSONObject x=new JSONObject();x.put("source",r.source);x.put("text",r.text);x.put("rating",r.rating);x.put("url",r.url);rs.put(x);}j.put("reviews",rs);a.put(j);}prefs.edit().putString("places",a.toString()).apply();}catch(Exception e){toast("Ошибка сохранения");}}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    private void demos(){
        Place a=new Place("demo-a","Северный сад","Демо-город","Кафе",true);
        demo(a,"Демо A",5,"Вкусная еда и отличный кофе. Уютный интерьер.");demo(a,"Демо A",3,"Вежливый персонал, но долго ждали заказ.");demo(a,"Демо B",4,"Приятная атмосфера. Завышенные цены.");demo(a,"Демо B",2,"Грубый официант. Долго ждали.");demo(a,"Демо C",5,"Хорошая кухня. Чистый зал и удобная парковка.");demo(a,"Демо C",4,"Свежие десерты. Дорогие напитки.");
        Place b=new Place("demo-b","Медный маяк","Демо-город","Ресторан",true);demo(b,"Демо A",5,"Отличная кухня. Быстро обслужили.");demo(b,"Демо B",4,"Вежливый персонал. Шумная музыка.");demo(b,"Демо C",3,"Дорогие цены. Чистый туалет.");demo(b,"Демо C",4,"Вкусная пицца. Уютный интерьер.");
        local.add(a);local.add(b);
    }
    private void demo(Place p,String s,double r,String t){p.reviews.add(new Analyzer.Review(s,t,r,""));}
}
