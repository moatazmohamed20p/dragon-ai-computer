package cv.elmohandes.dragon.computer.lite;
import android.app.Activity;import android.os.*;import android.view.*;import android.webkit.*;import android.widget.*;import java.io.*;
public class MainActivity extends Activity{
 TextView out;EditText cmd;WebView web;LinearLayout term;
 protected void onCreate(Bundle b){super.onCreate(b);
  LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
  TextView title=new TextView(this);title.setText("Dragon AI Computer Lite");title.setTextSize(20);root.addView(title);
  LinearLayout tabs=new LinearLayout(this);
  term=new LinearLayout(this);term.setOrientation(LinearLayout.VERTICAL);
  out=new TextView(this);out.setText("Terminal (Android shell, limited)\nFiles: app-private folder\nAgent/Browser: Dragon AI website\n");
  ScrollView sv=new ScrollView(this);sv.addView(out);term.addView(sv,new LinearLayout.LayoutParams(-1,0,1));
  cmd=new EditText(this);cmd.setHint("uname -a / ls / pwd");term.addView(cmd);
  Button run=new Button(this);run.setText("Run / تشغيل");run.setOnClickListener(v->exec());term.addView(run);
  web=new WebView(this);web.getSettings().setJavaScriptEnabled(true);web.getSettings().setDomStorageEnabled(true);web.setWebViewClient(new WebViewClient());web.loadUrl("https://dragon-ai.elmohandes.cv/");web.setVisibility(View.GONE);
  String[] names={"Terminal","Agent","Browser","Files"};
  for(String n:names){Button btn=new Button(this);btn.setText(n);btn.setOnClickListener(v->{boolean w=n.equals("Agent")||n.equals("Browser");web.setVisibility(w?View.VISIBLE:View.GONE);term.setVisibility(w?View.GONE:View.VISIBLE);if(n.equals("Files"))listFiles();if(n.equals("Browser"))web.loadUrl("https://www.google.com/");if(n.equals("Agent"))web.loadUrl("https://dragon-ai.elmohandes.cv/");});tabs.addView(btn);}
  root.addView(tabs);root.addView(term,new LinearLayout.LayoutParams(-1,0,1));root.addView(web,new LinearLayout.LayoutParams(-1,0,1));setContentView(root);}
 void listFiles(){StringBuilder s=new StringBuilder("Files in "+getFilesDir()+"\n");File[] f=getFilesDir().listFiles();if(f!=null)for(File x:f)s.append(x.getName()).append(" ").append(x.length()).append("\n");out.setText(s.toString());}
 void exec(){String c=cmd.getText().toString().trim();if(c.isEmpty())return;out.append("$ "+c+"\n");new Thread(()->{try{java.lang.Process p=new ProcessBuilder("/system/bin/sh","-c",c).directory(getFilesDir()).redirectErrorStream(true).start();BufferedReader r=new BufferedReader(new InputStreamReader(p.getInputStream()));String l;StringBuilder s=new StringBuilder();while((l=r.readLine())!=null)s.append(l).append("\n");p.waitFor();runOnUiThread(()->out.append(s.toString()));}catch(Exception e){runOnUiThread(()->out.append("Error: "+e+"\n"));}}).start();}
 public void onBackPressed(){if(web.getVisibility()==View.VISIBLE&&web.canGoBack())web.goBack();else super.onBackPressed();}
}
