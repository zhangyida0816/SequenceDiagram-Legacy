package local.sequence.legacy151;
import com.intellij.psi.*;
import com.intellij.testFramework.fixtures.LightJavaCodeInsightFixtureTestCase;
import local.sequence.legacy151.generator.*;
import java.nio.file.*;
import java.util.*;
public class FieldCostTest extends LightJavaCodeInsightFixtureTestCase {
    @Override protected com.intellij.testFramework.LightProjectDescriptor getProjectDescriptor(){return JAVA_8;}
    public void testCost() throws Exception {
        Path result=Path.of("build","field-cost.csv");Files.writeString(result,"calls,final,round,ms,nodes\n");
        var p=SequenceParams.fromSettings();p.setSmartInterface(true);p.setMaxDepth(10);
        for(int count:new int[]{40,120,240,480,960}){
            String body="p.go();".repeat(count);
            PsiMethod[] cases=new PsiMethod[2];
            for(int i=0;i<2;i++){
                String n="Root"+count+"_"+i;
                var c=myFixture.addClass("package cost; public class "+n+" {interface Job{void go();} static class Impl implements Job{public void go(){}} "+(i==0?"final ":"")+"Job p=new Impl();void entry(){"+body+"}}");
                cases[i]=c.findMethodsByName("entry",false)[0];
            }
            for(int round=0;round<4;round++)for(int i=0;i<2;i++){
                var g=new SequenceGenerator(p);long start=System.nanoTime();var t=g.generate(cases[i]);
                double ms=(System.nanoTime()-start)/1e6; long nodes=t.generateText().lines().count();
                Files.writeString(result,count+","+(i==0)+","+round+","+ms+","+nodes+"\n",StandardOpenOption.APPEND);
                assertEquals(count*2L+1,nodes);
            }
        }
    }
}