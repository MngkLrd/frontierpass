package com.frontierpass.app;

import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.*;
import android.content.res.ColorStateList;
import android.graphics.drawable.RippleDrawable;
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
    private final int BG=0xffF4F4EF, WHITE=0xffffffff, INK=0xff172822, MUTED=0xff59675f, GREEN=0xff125A43, PALE=0xffDDEFE3, RED=0xffA13B32, PINK=0xffFBE7E1, LINE=0xffE2E6DE, DARK=0xff142D25, LIME=0xffD2F5A2, SOFT=0xffB9CDC0;
    private LinearLayout shell,content,nav,results;
    private final List<Place> local=new ArrayList<>(), remote=new ArrayList<>();
    private final Set<String> favorites=new HashSet<>();
    private int screen=0, generation=0; private String query="", endpoint="";
    private EditText search; private Place active; private SharedPreferences prefs;
    private int filter=2, reviewLimit=8; private String geocoder=OpenPlaces.OSM; private boolean searching=false; private LinearLayout filters; private ScrollView scroll;
    private static class Place {
        String id,name,address,category,subject="",loadError=""; boolean demo,online,osm,loaded,loading;
        final List<Analyzer.Review> reviews=new ArrayList<>();
        Place(String i,String n,String a,String c,boolean d){id=i;name=n;address=a;category=c;demo=d;}
        Analyzer.Result report(){return Analyzer.analyze(reviews);}
    }
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        prefs=getSharedPreferences("frontier",MODE_PRIVATE);
        endpoint=prefs.getString("endpoint","");
        geocoder=prefs.getString("geocoder",OpenPlaces.OSM);
        favorites.addAll(prefs.getStringSet("favorites",Collections.emptySet()));
        demos();load(); home();
        if(Intent.ACTION_SEND.equals(getIntent().getAction())) importer(getIntent().getStringExtra(Intent.EXTRA_TEXT));
    }
    @Override protected void onNewIntent(Intent i){super.onNewIntent(i);if(Intent.ACTION_SEND.equals(i.getAction()))importer(i.getStringExtra(Intent.EXTRA_TEXT));}
    @Override public void onBackPressed(){if(active!=null)backFromDetail();else if(screen!=0)home();else super.onBackPressed();}
    private int dp(float x){return (int)(x*getResources().getDisplayMetrics().density+.5f);}
    private GradientDrawable shape(int color,int radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;}
    private GradientDrawable border(int color,int radius,int stroke){GradientDrawable g=shape(color,radius);g.setStroke(dp(1),stroke);return g;}
    private RippleDrawable ripple(int bg,int radius,int color){return new RippleDrawable(ColorStateList.valueOf(color),shape(bg,radius),shape(WHITE,radius));}
    private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private TextView text(String s,int size,int color,boolean bold){TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);v.setFontFeatureSettings("kern");v.setTypeface(Typeface.create(bold?"sans-serif-medium":"sans-serif",Typeface.NORMAL));v.setIncludeFontPadding(false);v.setLineSpacing(dp(2),1.08f);return v;}
    private TextView display(String s,int size,int color){TextView v=text(s,size,color,true);v.setTypeface(Typeface.create("sans-serif-black",Typeface.NORMAL));v.setLetterSpacing(-.035f);return v;}
    private void gap(LinearLayout p,int n){View v=new View(this);p.addView(v,new LinearLayout.LayoutParams(1,dp(n)));}
    private void space(LinearLayout p,int n){p.addView(new View(this),new LinearLayout.LayoutParams(dp(n),1));}
    private void add(LinearLayout p,View v){p.addView(v,new LinearLayout.LayoutParams(-1,-2));}
    private void pad(View v,int n){v.setPadding(dp(n),dp(n),dp(n),dp(n));}
    private void line(LinearLayout p){View v=new View(this);v.setBackgroundColor(LINE);p.addView(v,new LinearLayout.LayoutParams(-1,dp(1)));}
    private TextView button(String s,int color,int bg,Runnable action){TextView v=text(s,14,color,true);v.setGravity(Gravity.CENTER);v.setBackground(ripple(bg,17,0x220F4935));v.setMinHeight(dp(48));pad(v,13);v.setFocusable(true);v.setOnClickListener(w->action.run());return v;}
    private LinearLayout card(LinearLayout p){LinearLayout c=column();pad(c,18);c.setBackground(border(WHITE,24,LINE));add(p,c);gap(p,14);return c;}
    private void heading(LinearLayout p,String title,String sub){add(p,display(title,32,INK));gap(p,8);add(p,text(sub,15,MUTED,false));gap(p,22);}
    private void section(LinearLayout p,String s){add(p,text(s,21,INK,true));gap(p,12);}
    private TextView chip(String t,int fg,int bg){TextView v=text(t,11,fg,true);v.setBackground(shape(bg,30));v.setPadding(dp(10),dp(6),dp(10),dp(6));return v;}
    private EditText field(String hint,boolean multi){EditText e=new EditText(this);e.setTextColor(INK);e.setHintTextColor(MUTED);e.setHint(hint);e.setTextSize(15);e.setBackground(border(WHITE,17,LINE));pad(e,16);e.setMinHeight(dp(54));e.setSingleLine(!multi);if(multi){e.setMinLines(5);e.setGravity(Gravity.TOP);}return e;}
    private class Glyph extends View {
        final String type;final int color;final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        Glyph(String t,int c){super(MainActivity.this);type=t;color=c;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
        void stroke(Canvas c,float... xy){Path path=new Path();path.moveTo(xy[0],xy[1]);for(int i=2;i<xy.length;i+=2)path.lineTo(xy[i],xy[i+1]);c.drawPath(path,p);}
        @Override protected void onDraw(Canvas c){super.onDraw(c);c.save();float scale=Math.min(getWidth(),getHeight())/24f;c.translate((getWidth()-24*scale)/2,(getHeight()-24*scale)/2);c.scale(scale,scale);p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.9f);p.setStrokeJoin(Paint.Join.ROUND);p.setStrokeCap(Paint.Cap.ROUND);
            switch(type){
                case "search":c.drawCircle(10.5f,10.5f,6.1f,p);stroke(c,15,15,21,21);break;
                case "saved":stroke(c,6,21,6,4,18,4,18,21,12,17,6,21);break;
                case "plus":c.drawRoundRect(3,3,21,21,5,5,p);stroke(c,12,7,12,17);stroke(c,7,12,17,12);break;
                case "settings":stroke(c,4,7,20,7);stroke(c,4,17,20,17);p.setStyle(Paint.Style.FILL);c.drawCircle(9,7,3,p);c.drawCircle(15,17,3,p);break;
                case "coffee":c.drawRoundRect(4,5,16,17,3,3,p);c.drawArc(13,6,22,14,-90,180,false,p);stroke(c,3,21,20,21);break;
                case "food":stroke(c,5,3,5,10,9,10,9,3);stroke(c,7,10,7,21);stroke(c,17,3,14,10,17,12,17,21);break;
                case "place":c.drawCircle(12,10,3,p);c.drawArc(4,2,20,18,180,180,false,p);stroke(c,4,10,5,14,12,22,19,14,20,10);break;
                case "brand":stroke(c,5,20,5,4,19,4);stroke(c,5,11,15,11);stroke(c,14,18,17,21,22,15);break;
                case "arrow":stroke(c,7,5,14,12,7,19);break;
                default:stroke(c,4,12,20,12);break;
            }c.restore();}
    }
    private Glyph glyph(String type,int color){return new Glyph(type,color);}
    private void icon(LinearLayout p,String type,int color,int size){p.addView(glyph(type,color),new LinearLayout.LayoutParams(dp(size),dp(size)));}
    private String categoryIcon(Place p){String v=p.category.toLowerCase(Locale.ROOT);return v.contains("кафе")||v.contains("coffee")?"coffee":v.contains("ресторан")||v.contains("restaurant")?"food":"place";}
    private void base(int tab){
        screen=tab;active=null;generation++;searching=false;
        shell=column();shell.setBackgroundColor(BG);
        shell.setFocusableInTouchMode(true);
        LinearLayout brand=row();brand.setPadding(dp(20),dp(12),dp(20),dp(12));
        LinearLayout mark=row();mark.setGravity(Gravity.CENTER);mark.setBackground(shape(DARK,13));icon(mark,"brand",LIME,24);brand.addView(mark,new LinearLayout.LayoutParams(dp(42),dp(42)));space(brand,10);
        TextView title=display("frontierpass",23,INK);brand.addView(title,new LinearLayout.LayoutParams(0,-2,1));brand.addView(chip("BETA · 0.4.0",GREEN,PALE));add(shell,brand);
        scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setClipToPadding(false);scroll.setVerticalScrollBarEnabled(false);
        content=column();content.setPadding(dp(20),dp(8),dp(20),dp(24));scroll.addView(content);shell.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        line(shell);nav=row();nav.setPadding(dp(5),dp(8),dp(5),dp(8));nav.setBackgroundColor(WHITE);
        String[] names={"Обзор","Избранное","Импорт","Настройки"},icons={"search","saved","plus","settings"};
        Runnable[] actions={this::home,this::saved,()->importer(null),this::settings};
        for(int i=0;i<names.length;i++){final Runnable action=actions[i];LinearLayout n=column();n.setGravity(Gravity.CENTER);n.setMinimumHeight(dp(64));n.setBackground(ripple(WHITE,16,0x22125A43));LinearLayout pill=row();pill.setGravity(Gravity.CENTER);pill.setBackground(shape(i==tab?PALE:WHITE,22));icon(pill,icons[i],i==tab?GREEN:MUTED,24);n.addView(pill,new LinearLayout.LayoutParams(dp(60),dp(32)));gap(n,5);TextView label=text(names[i],12,i==tab?GREEN:MUTED,i==tab);label.setGravity(Gravity.CENTER);n.addView(label);n.setContentDescription(names[i]);n.setFocusable(true);n.setSelected(i==tab);n.setOnClickListener(v->action.run());nav.addView(n,new LinearLayout.LayoutParams(0,-2,1));}
        add(shell,nav);setContentView(shell);shell.requestFocus();
    }
    private void backFromDetail(){if(screen==1)saved();else if(screen==2)importer(null);else home();}
    private LinearLayout hero(LinearLayout parent){LinearLayout c=column();pad(c,21);c.setBackground(shape(DARK,28));add(parent,c);gap(parent,18);return c;}
    private void metric(LinearLayout p,String value,String label,int color){LinearLayout m=column();m.setPadding(dp(10),dp(4),dp(8),dp(4));add(m,display(value,24,color));gap(m,4);add(m,text(label,12,SOFT,false));p.addView(m,new LinearLayout.LayoutParams(0,-2,1));}
    private void empty(LinearLayout p,String title,String body,String action,Runnable run){LinearLayout c=card(p);add(c,display(title,23,INK));gap(c,8);add(c,text(body,15,MUTED,false));gap(c,15);add(c,button(action,WHITE,GREEN,run));}

    private String fmt(double n){return String.format(Locale.US,"%.1f",n).replace('.',',');}
    private String score(Analyzer.Result a){return a.rated==0?"—":fmt(a.average)+" / 5";}
    private void home(){
        base(0);
        LinearLayout h=hero(content);LinearLayout top=row();TextView eyebrow=text("НЕЗАВИСИМЫЙ ВЗГЛЯД",11,LIME,true);eyebrow.setLetterSpacing(.10f);top.addView(eyebrow,new LinearLayout.LayoutParams(0,-2,1));icon(top,"search",LIME,26);add(h,top);gap(h,14);
        add(h,display("Меньше сомнений.\nБольше ясности.",32,WHITE));gap(h,12);add(h,text("Всё важное об отзывах и репутации места — в одной карточке.",15,SOFT,false));
        LinearLayout searchBox=row();searchBox.setBackground(border(WHITE,24,LINE));searchBox.setPadding(dp(16),dp(3),dp(8),dp(3));icon(searchBox,"search",GREEN,22);space(searchBox,8);
        search=field("Найти заведение",false);search.setBackgroundColor(Color.TRANSPARENT);search.setPadding(dp(4),dp(12),dp(4),dp(12));search.setText(query);search.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);searchBox.addView(search,new LinearLayout.LayoutParams(0,-2,1));
        TextView clear=button("×",MUTED,WHITE,()->search.setText(""));clear.setContentDescription("Очистить поиск");clear.setTextSize(22);clear.setPadding(0,0,0,0);searchBox.addView(clear,new LinearLayout.LayoutParams(dp(48),dp(48)));add(content,searchBox);gap(content,12);
        add(content,button("Найти реальные заведения",WHITE,GREEN,()->liveSearch(false)));gap(content,8);
        add(content,button("Места с отзывами · Mangrove",GREEN,PALE,()->liveSearch(true)));gap(content,8);
        search.setOnEditorActionListener((v,action,event)->{if(action==android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH){liveSearch(false);return true;}return false;});
        if(!endpoint.isEmpty()){add(content,button("Поиск по нескольким отзовикам",WHITE,GREEN,()->onlineSearch(search.getText().toString())));gap(content,8);}else{add(content,button("Подключить дополнительные отзовики",GREEN,PALE,this::settings));gap(content,8);}
        add(content,text("Яндекс Карты · Google Maps · 2ГИС · Zoon · Flamp: через настроенный сервер и доступ к данным.",12,MUTED,false));gap(content,8);
        add(content,text("Поиск: © OpenStreetMap contributors. Отзывы: Mangrove · CC BY 4.0. Запрос отправляется только по нажатию.",12,MUTED,false));gap(content,8);
        add(content,button("Источники и лицензии",GREEN,BG,this::sourcesInfo));gap(content,12);
        filters=row();add(content,filters);renderFilters();gap(content,16);
        results=column();add(content,results);renderSearch();
        search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){} public void onTextChanged(CharSequence s,int st,int before,int count){query=s.toString();generation++;searching=false;remote.clear();renderSearch();}public void afterTextChanged(Editable e){}});
    }
    private void renderFilters(){
        filters.removeAllViews();String[] labels={"Все места","Демо","Реальные"};
        for(int i=0;i<labels.length;i++){final int ix=i;TextView v=button(labels[i],i==filter?WHITE:MUTED,i==filter?DARK:WHITE,()->{filter=ix;renderFilters();renderSearch();});v.setTextSize(13);v.setPadding(dp(7),dp(10),dp(7),dp(10));v.setSelected(i==filter);filters.addView(v,new LinearLayout.LayoutParams(0,-2,1));if(i<labels.length-1)space(filters,6);}
    }
    private boolean matches(Place p,String q){return (filter==0||(filter==1&&p.demo)||(filter==2&&!p.demo))&&(p.name+" "+p.address+" "+p.category).toLowerCase(Locale.ROOT).contains(q);}
    private void renderSearch(){
        if(results==null)return;results.removeAllViews();String q=query.trim().toLowerCase(Locale.ROOT);List<Place> found=new ArrayList<>();
        for(Place p:remote)if(filter!=1)found.add(p);
        for(Place p:local)if(matches(p,q))found.add(p);
        LinearLayout head=row();head.addView(text("Заведения",21,INK,true),new LinearLayout.LayoutParams(0,-2,1));head.addView(chip(String.valueOf(found.size()),GREEN,PALE));add(results,head);gap(results,12);
        for(Place p:found)placeCard(results,p);
        if(found.isEmpty()&&!searching)empty(results,"Найдите нужное место","Введите название вместе с городом или откройте подборку мест с реальными отзывами.","Места с отзывами",()->liveSearch(true));
    }
    private void placeCard(LinearLayout parent,Place p){
        Analyzer.Result a=p.report();LinearLayout c=card(parent);LinearLayout r=row();
        LinearLayout tile=row();tile.setGravity(Gravity.CENTER);tile.setBackground(shape(p.demo?PALE:0xffE9E9F5,18));icon(tile,categoryIcon(p),GREEN,28);r.addView(tile,new LinearLayout.LayoutParams(dp(56),dp(56)));space(r,12);
        LinearLayout name=column();add(name,text(p.name,19,INK,true));gap(name,5);add(name,text(p.category+(p.address.isEmpty()?"":" · "+p.address),13,MUTED,false));r.addView(name,new LinearLayout.LayoutParams(0,-2,1));space(r,8);
        LinearLayout rating=column();rating.setGravity(Gravity.CENTER);rating.setBackground(shape(PALE,15));rating.setPadding(dp(10),dp(8),dp(10),dp(8));add(rating,display(a.rated==0?"—":fmt(a.average),23,GREEN));TextView scale=text("из 5",10,GREEN,false);scale.setGravity(Gravity.CENTER);add(rating,scale);r.addView(rating,new LinearLayout.LayoutParams(-2,-2));add(c,r);gap(c,15);
        LinearLayout meta=row();meta.addView(chip(p.demo?"ДЕМО":!p.subject.isEmpty()?"LIVE":p.online?"API":"ИМПОРТ",GREEN,PALE));space(meta,8);meta.addView(text(!p.subject.isEmpty()&&!p.loaded?"Отзывы по нажатию":a.reviews.size()+" отзывов · "+a.sources.size()+" ист.",12,MUTED,false),new LinearLayout.LayoutParams(0,-2,1));add(c,meta);gap(c,14);line(c);gap(c,13);
        for(boolean positive:new boolean[]{true,false}){
            Analyzer.Topic best=null;for(Analyzer.Topic t:a.topics)if((positive?t.positive:t.negative)>0&&(best==null||(positive?t.positive:t.negative)>(positive?best.positive:best.negative)))best=t;
            if(best!=null){LinearLayout tag=row();TextView sign=chip(positive?"+":"−",positive?GREEN:RED,positive?PALE:PINK);tag.addView(sign);space(tag,9);tag.addView(text(best.name,14,INK,false),new LinearLayout.LayoutParams(0,-2,1));tag.addView(text(String.valueOf(positive?best.positive:best.negative),13,positive?GREEN:RED,true));add(c,tag);gap(c,7);}
        }
        gap(c,6);LinearLayout action=row();action.setBackground(ripple(PALE,16,0x22125A43));action.setMinimumHeight(dp(48));action.setPadding(dp(14),dp(10),dp(14),dp(10));action.addView(text("Смотреть анализ",14,GREEN,true),new LinearLayout.LayoutParams(0,-2,1));icon(action,"arrow",GREEN,20);action.setFocusable(true);action.setOnClickListener(v->{reviewLimit=8;openPlace(p);});add(c,action);
    }
    private void detail(Place p){
        base(screen);active=p;LinearLayout top=row();TextView back=button("‹  Назад",GREEN,PALE,this::backFromDetail);back.setPadding(dp(16),dp(12),dp(16),dp(12));top.addView(back);top.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));top.addView(chip(p.demo?"ДЕМО":!p.subject.isEmpty()?"LIVE":p.online?"API":"ИМПОРТ",GREEN,PALE));add(content,top);gap(content,18);
        heading(content,p.name,p.category+(p.address.isEmpty()?"":" · "+p.address));
        Analyzer.Result a=p.report();LinearLayout h=hero(content);
        add(h,text("СВОДНЫЙ РЕЙТИНГ",11,LIME,true));gap(h,10);LinearLayout r=row();r.addView(display(a.rated==0?"—":fmt(a.average),58,WHITE));space(r,9);r.addView(text("/ 5",23,SOFT,false));add(h,r);gap(h,8);
        int[] bins=new int[5];for(Analyzer.Review v:a.reviews)if(v.rating>0)bins[Math.max(0,Math.min(4,(int)Math.round(v.rating)-1))]++;
        if(a.rated>0){LinearLayout track=row();track.setBackground(shape(0xff304A3E,8));track.setClipToOutline(true);int[] colors={0xffE8A09A,0xffD7A18B,0xffDDCB86,0xffA3C891,LIME};for(int i=0;i<5;i++)if(bins[i]>0){View v=new View(this);v.setBackgroundColor(colors[i]);track.addView(v,new LinearLayout.LayoutParams(0,dp(10),bins[i]));}add(h,track);gap(h,6);LinearLayout legend=row();legend.addView(text("1 ★",11,SOFT,false),new LinearLayout.LayoutParams(0,-2,1));legend.addView(text("5 ★",11,SOFT,false));add(h,legend);gap(h,14);}
        LinearLayout metrics=row();metric(metrics,String.valueOf(a.reviews.size()),"Отзывы",WHITE);metric(metrics,String.valueOf(a.sources.size()),"Источники",WHITE);metric(metrics,String.valueOf(a.rated),"Оценки",WHITE);add(h,metrics);gap(h,16);
        add(h,text(p.demo?"Вымышленные демонстрационные отзывы.":!p.subject.isEmpty()?"Mangrove · открытые текстовые отзывы. Это не рейтинг Google или Яндекса.":p.online?"Полнота зависит от поставщика данных.":"Отзывы добавлены пользователем.",12,SOFT,false));
        if(!p.subject.isEmpty()){
            if(p.osm){add(content,text("Место: © OpenStreetMap contributors (ODbL).",12,MUTED,false));gap(content,8);}
            add(content,text("Отзывы: Mangrove / Open Reviews Association · CC BY 4.0. Оценки приведены к шкале 1–5.",12,MUTED,false));gap(content,8);
            if(p.loading){add(content,text("Загружаем реальные отзывы…",15,GREEN,true));gap(content,12);}
            else if(!p.loadError.isEmpty()){add(content,text(p.loadError,14,RED,false));gap(content,8);add(content,button("Повторить загрузку",WHITE,GREEN,()->fetchReviews(p)));gap(content,12);}
            else if(p.loaded&&a.reviews.isEmpty()){add(content,text("В Mangrove не найдено текстовых отзывов об этом месте. Это не означает, что отзывов нет на других площадках.",14,MUTED,false));gap(content,12);}
            add(content,button("Открыть место на карте",GREEN,PALE,()->openMap(p)));gap(content,14);
        }
        if(!p.online){add(content,button(favorites.contains(p.id)?"Убрать из избранного":"Сохранить в избранное",GREEN,PALE,()->{if(!favorites.add(p.id))favorites.remove(p.id);prefs.edit().putStringSet("favorites",new HashSet<>(favorites)).apply();detail(p);}));gap(content,22);}
        if(a.duplicates>0){add(content,text("Исключено точных текстовых дублей: "+a.duplicates,13,MUTED,false));gap(content,12);}
        section(content,"Что нравится");topicList(content,a,true);
        section(content,"На что жалуются");topicList(content,a,false);
        section(content,"Источники");LinearLayout src=card(content);int si=0;
        for(String source:a.sources.keySet()){if(si++>0){gap(src,10);line(src);gap(src,12);}double[] v=a.scores.get(source);LinearLayout sr=row();LinearLayout names=column();add(names,text(source,16,INK,true));gap(names,4);add(names,text(a.sources.get(source)+" отзывов"+(v==null?" · без оценок":" · "+(int)v[1]+" оценок"),12,MUTED,false));sr.addView(names,new LinearLayout.LayoutParams(0,-2,1));sr.addView(chip(v==null?"—":fmt(v[0]/v[1])+" / 5",GREEN,PALE));add(src,sr);}
        if(a.sources.isEmpty())add(src,text("Источников пока нет.",14,MUTED,false));
        add(content,text("Сводка основана на словарных правилах. Один отзыв может затрагивать несколько тем. Неоднозначные фразы не включены в плюсы и минусы.",12,MUTED,false));gap(content,20);
        section(content,"Исходные отзывы · "+a.reviews.size());int shown=0;
        for(Analyzer.Review v:a.reviews){if(shown++>=reviewLimit)break;LinearLayout item=card(content);LinearLayout header=row();header.addView(text(v.source,14,GREEN,true),new LinearLayout.LayoutParams(0,-2,1));if(v.rating>0)header.addView(chip(fmt(v.rating)+" / 5",GREEN,PALE));add(item,header);gap(item,10);if(!v.author.isEmpty()){add(item,text("Автор: "+v.author,12,MUTED,false));gap(item,5);}add(item,text(v.text,15,INK,false));
            if(v.url.startsWith("https://")||v.url.startsWith("http://")){gap(item,10);add(item,button("Перейти к источнику",GREEN,PALE,()->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(v.url)));}catch(Exception e){toast("Не удалось открыть ссылку");}}));}
        }
        if(a.reviews.size()>reviewLimit)add(content,button("Показать ещё "+Math.min(20,a.reviews.size()-reviewLimit),GREEN,PALE,()->{int y=scroll.getScrollY();reviewLimit+=20;detail(p);scroll.post(()->scroll.scrollTo(0,y));}));
    }
    private void topicList(LinearLayout parent,Analyzer.Result a,boolean positive){
        LinearLayout c=card(parent);List<Analyzer.Topic> list=new ArrayList<>(a.topics);list.sort((x,y)->Integer.compare(positive?y.positive:y.negative,positive?x.positive:x.negative));int shown=0;
        for(Analyzer.Topic t:list){int n=positive?t.positive:t.negative;if(n==0)continue;if(shown++>0)gap(c,14);LinearLayout r=row();r.addView(text(t.name,15,INK,true),new LinearLayout.LayoutParams(0,-2,1));r.addView(text(Math.round(n*100.0/t.total())+"%",17,positive?GREEN:RED,true));add(c,r);gap(c,7);LinearLayout bar=row();bar.setBackground(shape(positive?PALE:PINK,8));bar.setClipToOutline(true);View fill=new View(this);fill.setBackground(shape(positive?GREEN:RED,8));bar.addView(fill,new LinearLayout.LayoutParams(0,dp(9),n));if(t.total()>n)bar.addView(new View(this),new LinearLayout.LayoutParams(0,dp(9),t.total()-n));add(c,bar);gap(c,6);add(c,text(n+" из "+t.total()+" отзывов, упоминающих тему",12,MUTED,false));}
        if(shown==0)add(c,text("Недостаточно однозначных упоминаний.",14,MUTED,false));
    }

    private void saved(){
        base(1);heading(content,"Избранное","Сохраняйте места и сравнивайте их по отзывам.");
        List<Place> selected=new ArrayList<>();for(Place p:local)if(favorites.contains(p.id))selected.add(p);
        if(selected.size()>1){LinearLayout c=card(content);section(c,"Сравнение");for(Place p:selected){Analyzer.Result a=p.report();add(c,text(p.name+" · "+score(a)+" · "+a.rated+" оценок",15,INK,true));for(Analyzer.Topic t:a.topics)if(t.total()>0)add(c,text(t.name+": +"+t.positive+" / −"+t.negative+" / нейтр. "+t.neutral,12,MUTED,false));gap(c,12);}}
        if(selected.isEmpty())empty(content,"Всё важное под рукой","Сохраните интересные заведения, чтобы сравнить их отзывы и рейтинг.","Перейти к обзору",this::home);
        for(Place p:selected)placeCard(content,p);
    }
    private void importer(String shared){
        base(2);heading(content,"Добавить отзывы","Добавляйте разрешённые к использованию тексты из нескольких источников.");
        EditText name=field("Название заведения",false),address=field("Город и адрес",false),category=field("Категория (например, кафе)",false),source=field("Название источника",false),raw=field("Один отзыв на строку. Необязательно: 4|Текст отзыва",true);
        if(shared!=null)raw.setText(shared);
        String[] labels={"Название","Адрес","Категория","Источник","Тексты отзывов"};EditText[] fields={name,address,category,source,raw};for(int i=0;i<fields.length;i++){add(content,text(labels[i],13,INK,true));gap(content,7);add(content,fields[i]);gap(content,15);}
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
        LinearLayout c=card(content);section(c,"Сервер отзывов");EditText url=field("https://api.example.org",false);url.setText(endpoint);add(c,url);gap(c,10);add(c,text("Адрес сервера FrontierPass. Для Rewio необходимы API-доступ и заранее зарегистрированные карточки заведений.",13,MUTED,false));gap(c,8);
        add(c,text("Необязательный сервер с разрешёнными источниками. Отправляется только поисковая строка. В этой версии сервер не входит в поставку.",13,MUTED,false));gap(c,12);
        add(c,button("Сохранить",WHITE,GREEN,()->{String v=url.getText().toString().trim().replaceAll("/+$","");try{URI u=URI.create(v);if(!v.isEmpty()&&(!"https".equalsIgnoreCase(u.getScheme())||u.getHost()==null||u.getUserInfo()!=null||u.getQuery()!=null||u.getFragment()!=null))throw new IllegalArgumentException();}catch(Exception e){toast("Введите корректный HTTPS адрес");return;}endpoint=v;remote.clear();prefs.edit().putString("endpoint",v).apply();toast("Сохранено");}));
        LinearLayout geo=card(content);section(geo,"Поиск заведений");EditText g=field("HTTPS адрес Nominatim",false);g.setText(geocoder);add(geo,g);gap(geo,10);add(geo,button("Сохранить сервер поиска",WHITE,GREEN,()->{String v=g.getText().toString().trim().replaceAll("/+$","");try{URI u=URI.create(v);if(!"https".equalsIgnoreCase(u.getScheme())||u.getHost()==null||u.getUserInfo()!=null||u.getQuery()!=null||u.getFragment()!=null)throw new Exception();geocoder=v;prefs.edit().putString("geocoder",v).apply();toast("Сохранено");}catch(Exception e){toast("Введите корректный HTTPS адрес");}}));gap(geo,8);add(geo,button("Источники и лицензии",GREEN,PALE,this::sourcesInfo));
        LinearLayout d=card(content);section(d,"Локальные данные");add(d,text("Импортированные отзывы и избранное хранятся на устройстве. API-ответы остаются только в памяти.",13,MUTED,false));gap(d,12);add(d,button("Очистить импорт и избранное",RED,PINK,()->new AlertDialog.Builder(this).setTitle("Удалить локальные данные?").setMessage("Демонстрационные заведения останутся.").setNegativeButton("Отмена",null).setPositiveButton("Удалить",(di,w)->{local.removeIf(p->!p.demo);favorites.clear();save();prefs.edit().remove("favorites").apply();toast("Удалено");}).show()));
    }
    private void sourcesInfo(){
        new AlertDialog.Builder(this).setTitle("Открытые источники").setItems(new String[]{"OpenStreetMap · ODbL","Правила Nominatim","Mangrove · CC BY 4.0","Лицензия CC BY 4.0","Конфиденциальность Mangrove"},(d,i)->openUrl(new String[]{"https://www.openstreetmap.org/copyright","https://operations.osmfoundation.org/policies/nominatim/","https://mangrove.reviews/","https://creativecommons.org/licenses/by/4.0/","https://mangrove.reviews/terms"}[i])).show();
    }
    private void openUrl(String url){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(Exception e){toast("Не удалось открыть ссылку");}}
    private void openMap(Place p){String[] c=OpenPlaces.coords(p.subject).split(",");if(c.length>=2)openUrl("https://www.openstreetmap.org/?mlat="+OpenPlaces.enc(c[0])+"&mlon="+OpenPlaces.enc(c[1])+"#map=19/"+OpenPlaces.enc(c[0])+"/"+OpenPlaces.enc(c[1]));}
    private void liveSearch(boolean reviewed){
        if(searching)return;
        String q=search.getText().toString().trim();if(!reviewed&&q.length()<2){toast("Введите название и город");return;}
        filter=2;renderFilters();remote.clear();searching=true;final int ticket=++generation;final String server=geocoder;
        renderSearch();add(results,text("Получаем реальные данные…",14,GREEN,true));
        new Thread(()->{
            List<Place> found=new ArrayList<>();String err="";
            try{JSONArray arr=reviewed?OpenPlaces.reviewed(q):OpenPlaces.search(q,server);for(int i=0;i<arr.length();i++){Place p=decode(arr.getJSONObject(i));p.online=true;found.add(p);}}
            catch(Exception e){err="Источник недоступен: "+e.getMessage();}
            final String message=err;
            runOnUiThread(()->{if(ticket!=generation||screen!=0||active!=null||isFinishing()||isDestroyed())return;searching=false;remote.clear();remote.addAll(found);renderSearch();if(!message.isEmpty())add(results,text(message,14,RED,false));else if(found.isEmpty())add(results,text(reviewed?"В открытой базе нет подходящих отзывов. Очистите запрос для просмотра последних отзывов.":"Не найдено заведений. Уточните название и город.",14,MUTED,false));});
        }).start();
    }
    private void openPlace(Place p){
        if(!p.subject.isEmpty()&&!p.loaded&&!p.loading)fetchReviews(p);else detail(p);
    }
    private void fetchReviews(Place p){
        if(p.loading)return;p.loading=true;p.loadError="";detail(p);
        new Thread(()->{
            List<Analyzer.Review> list=new ArrayList<>();String err="";
            try{JSONArray a=OpenPlaces.reviews(p.subject);for(int i=0;i<a.length();i++)list.add(decodeReview(a.getJSONObject(i)));}
            catch(Exception e){err="Не удалось загрузить отзывы: "+e.getMessage();}
            final String msg=err;runOnUiThread(()->{if(isFinishing()||isDestroyed())return;p.loading=false;p.loadError=msg;if(msg.isEmpty()){if(!list.isEmpty()||p.reviews.isEmpty()){p.reviews.clear();p.reviews.addAll(list);}p.loaded=true;}if(active==p)detail(p);});
        }).start();
    }
    private Analyzer.Review decodeReview(JSONObject v){return new Analyzer.Review(v.optString("source"),v.optString("text"),v.optDouble("rating",0),v.optString("url"),v.optString("author",""));}
    private void onlineSearch(String q){
        if(q.trim().isEmpty()){toast("Введите название");return;}filter=0;renderFilters();final int ticket=++generation;final String base=endpoint;remote.clear();renderSearch();add(results,text("Загрузка из API…",14,MUTED,false));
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
        p.subject=j.optString("subject","");p.osm=j.optBoolean("osm",false);JSONArray a=j.optJSONArray("reviews");if(a!=null)for(int i=0;i<Math.min(a.length(),10000);i++)p.reviews.add(decodeReview(a.getJSONObject(i)));return p;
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
