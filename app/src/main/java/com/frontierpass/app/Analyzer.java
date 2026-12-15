package com.frontierpass.app;
import java.util.*;

public final class Analyzer {
    public static final class Review {
        public final String source,text,url,author;
        public final double rating;
        public Review(String s,String t,double r,String u) {this(s,t,r,u,"");}
        public Review(String s,String t,double r,String u,String by) {
            author=by==null?"":by;
            source=s==null||s.trim().isEmpty()?"Не указан":s.trim(); text=t==null?"":t.trim();
            rating=Double.isFinite(r)&&r>=1&&r<=5?r:0; url=u==null?"":u;
        }
    }
    public static final class Topic {
        public final String name; public int positive,negative,neutral;
        Topic(String n){name=n;}
        public int total(){return positive+negative+neutral;}
    }
    public static final class Result {
        public final List<Review> reviews=new ArrayList<>();
        public final List<Topic> topics=new ArrayList<>();
        public final Map<String,Integer> sources=new LinkedHashMap<>();
        public final Map<String,double[]> scores=new LinkedHashMap<>();
        public double average; public int rated,duplicates;
    }
    private static final String[][] TOPICS={
        {"Еда и напитки","ед[ауыеой]|кухн|блюд|пицц|суши|кофе|напит|суп|десерт|food|meal|pizza|coffee|dish|drink|taste|cuisine"},
        {"Обслуживание","сервис|обслуж|персонал|официант|администратор|сотрудник|кассир|service|staff|waiter|server"},
        {"Цена","цен[аыуеой]|дорог|дешев|стоимост|счет|счёт|price|cost|expens|cheap|value"},
        {"Ожидание","ожидани|ждал|ждали|ждать|очеред|долго|быстро|медлен|wait|queue|slow|quick"},
        {"Атмосфера","атмосфер|интерьер|уют|шум|музык|дизайн|comfort|atmospher|cozy|noise|loud|interior"},
        {"Чистота","чист|гряз|санитар|туалет|clean|dirty|hygiene|restroom"},
        {"Расположение","парков|располож|метро|доступ|parking|location|access"},
        {"Качество услуг","качеств|результат|ремонт|стрижк|врач|мастер|процедур|quality|result|repair|doctor|haircut"}
    };
    private static final String GOOD="вкусн|отличн|хорош|прекрас|приятн|вежлив|дружелюб|быстро|уютн|чист|удобн|разумн|доступн|недорог|свеж|понрав|рекоменд|замечатель|великолеп|great|good|excellent|friendly|delicious|clean|quick|cozy|affordable|lovely|recommend";
    private static final String BAD="невкусн|плох|ужас|груб|хам|долго|гряз|дорог|завыш|медлен|холодн|шумн|невежлив|разочар|несвеж|неприят|неудоб|bad|awful|terrible|rude|slow|dirty|expensive|cold|noisy|disappoint|overpriced";
    // Android ICU already uses Unicode classes; the Java UNICODE_CHARACTER_CLASS flag throws on Android.
    private static final java.util.regex.Pattern POS=java.util.regex.Pattern.compile("(?:^|[^\\p{L}])(?:"+GOOD+")\\p{L}*");
    private static final java.util.regex.Pattern NEG=java.util.regex.Pattern.compile("(?:^|[^\\p{L}])(?:"+BAD+")\\p{L}*");
    private static final java.util.regex.Pattern[] THEMES=new java.util.regex.Pattern[TOPICS.length];
    static {for(int i=0;i<TOPICS.length;i++) THEMES[i]=java.util.regex.Pattern.compile(TOPICS[i][1]);}
    private static int polarity(String s) {
        int p=0,n=0;
        for(java.util.regex.Pattern pattern:new java.util.regex.Pattern[]{POS,NEG}){
            java.util.regex.Matcher m=pattern.matcher(s);
            while(m.find()){
                String before=s.substring(Math.max(0,m.start()-16),m.start()).trim();
                boolean invert=before.matches("(?s).*(?:^|\\s)(?:не|not|never|no)$");
                if((pattern==POS)^invert)p++;else n++;
            }
        }
        return Integer.compare(p,n);
    }
    public static String normalize(String s){return s.toLowerCase(Locale.ROOT).replace('ё','е').replaceAll("[^\\p{L}\\p{N}]+"," ").trim();}
    public static Result analyze(List<Review> input){
        Result r=new Result(); Set<String> seen=new HashSet<>(); double sum=0;
        for(String[] t:TOPICS)r.topics.add(new Topic(t[0]));
        for(Review v:input){
            String key=normalize(v.text); if(key.isEmpty())continue;
            if(!seen.add(key)){r.duplicates++;continue;}
            r.reviews.add(v);r.sources.merge(v.source,1,Integer::sum);
            if(v.rating>0){sum+=v.rating;r.rated++;double[] a=r.scores.computeIfAbsent(v.source,x->new double[2]);a[0]+=v.rating;a[1]++;}
            String[] clauses=v.text.toLowerCase(Locale.ROOT).split("[.!?;\\n,]+|\\bbut\\b|\\bhowever\\b|\\s+(?:но|однако|зато)\\s+");
            int[] votes=new int[TOPICS.length];boolean[] mentions=new boolean[TOPICS.length];
            for(String c:clauses){int p=polarity(c);for(int i=0;i<TOPICS.length;i++)if(THEMES[i].matcher(c).find()){mentions[i]=true;votes[i]+=p;}}
            for(int i=0;i<TOPICS.length;i++)if(mentions[i]){
                Topic t=r.topics.get(i);if(votes[i]>0)t.positive++;else if(votes[i]<0)t.negative++;else t.neutral++;
            }
        }
        r.average=r.rated==0?0:sum/r.rated;
        r.topics.sort((a,b)->Integer.compare(b.total(),a.total()));
        return r;
    }
}
