import com.frontierpass.app.Analyzer;
import java.util.*;
public class AnalyzerTest {
 public static void main(String[] args) {
  var a=Analyzer.analyze(Arrays.asList(new Analyzer.Review("A","Вкусная еда, но долго ждали",4,""),new Analyzer.Review("B","Вкусная еда, но долго ждали!",5,""),new Analyzer.Review("B","Clean interior. Rude staff.",2,""),new Analyzer.Review("B","Невкусная еда",0,"")));
  if(a.reviews.size()!=3||a.duplicates!=1||a.rated!=2||a.average!=3)throw new AssertionError("counts");
  if(a.topics.stream().noneMatch(t->t.name.equals("Еда и напитки")&&t.positive==1&&t.negative==1))throw new AssertionError("food");
  if(a.topics.stream().noneMatch(t->t.name.equals("Ожидание")&&t.negative==1))throw new AssertionError("wait");
  if(a.topics.stream().noneMatch(t->t.name.equals("Обслуживание")&&t.negative==1))throw new AssertionError("staff");
  if(Analyzer.analyze(Collections.emptyList()).rated!=0)throw new AssertionError("empty");
  System.out.println("Analyzer checks passed");
 }
}
