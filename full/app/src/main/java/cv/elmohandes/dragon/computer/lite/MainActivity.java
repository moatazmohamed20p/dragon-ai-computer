
package cv.elmohandes.dragon.computer.lite;
import android.app.*;import android.content.*;import android.graphics.Color;import android.os.*;import android.view.*;import android.webkit.*;import android.widget.*;import java.io.*;import java.net.*;import org.json.*;
public class MainActivity extends Activity{
 SharedPreferences prefs;LinearLayout rootLayout;EditText server,token,cmd,fileName,fileContent,url;TextView out;WebView web;LinearLayout panel;
 String DEF="https://8790-agrjf723cnl5qtd426ooloo6ge.instabox.tech";
 protected void onCreate(Bundle b){super.onCreate(b);try{init(b);}catch(Throwable e){TextView tv=new TextView(this);tv.setText("Dragon startup error: "+e);setContentView(tv);}} void init(Bundle b){prefs=getSharedPreferences("dragon",0);
 LinearLayout root=new LinearLayout(this);rootLayout=root;root.setOrientation(LinearLayout.VERTICAL);root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);root.setBackgroundColor(Color.rgb(10,12,20));root.setPadding(24,24,24,24);
 TextView t=new TextView(this);t.setText("Dragon AI Computer");t.setTextColor(Color.WHITE);t.setTextSize(24);root.addView(t);
 TextView sub=new TextView(this);sub.setText("كمبيوتر دراجون الكامل • Terminal • Browser • Files • Agent • Admin");sub.setTextColor(Color.LTGRAY);root.addView(sub);
 server=field("Server URL",prefs.getString("server",DEF));token=field("Owner token (اختر كلمة سر قوية أول مرة)",prefs.getString("token",""));token.setInputType(129);
 root.addView(server);root.addView(token);
 LinearLayout row=new LinearLayout(this);row.addView(btn("Setup / ربط",v->setup()));row.addView(btn("Status",v->api("GET","/api/status",null)));root.addView(row);
 LinearLayout tabs=new LinearLayout(this);String[] names={"Chat","Terminal","Browser","Files","Tools","Admin"};
 for(String n:names)tabs.addView(btn(n,v->show(n)));root.addView(tabs);
 panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);
 out=new TextView(this);out.setTextColor(Color.rgb(180,255,200));out.setText("جاهز. اربط السيرفر أولا، ثم استخدم Terminal/Files. Chat/Admin من Dragon.\n");
 ScrollView sv=new ScrollView(this);sv.addView(out);panel.addView(sv,new LinearLayout.LayoutParams(-1,0,1));
 cmd=field("Command: uname -a ; ls -la ; pwd","");panel.addView(cmd);
 LinearLayout r2=new LinearLayout(this);r2.addView(btn("Run",v->exec(false)));r2.addView(btn("Approve+Run",v->exec(true)));panel.addView(r2);
 fileName=field("File name","note.txt");fileContent=field("File content","Hello Dragon");panel.addView(fileName);panel.addView(fileContent);
 LinearLayout r3=new LinearLayout(this);r3.addView(btn("List Files",v->api("GET","/api/files",null)));r3.addView(btn("Save File",v->saveFile()));r3.addView(btn("Audit",v->api("GET","/api/audit",null)));panel.addView(r3);
 url=field("Browser URL","https://dragon-ai.elmohandes.cv/");panel.addView(url);panel.addView(btn("Open Browser",v->{showWeb(url.getText().toString());}));
 web=null;
 root.addView(panel,new LinearLayout.LayoutParams(-1,0,1));setContentView(root);}
 EditText field(String h,String v){EditText e=new EditText(this);e.setHint(h);e.setText(v);e.setTextColor(Color.WHITE);e.setHintTextColor(Color.GRAY);return e;}
 Button btn(String s,View.OnClickListener l){Button b=new Button(this);b.setText(s);b.setOnClickListener(l);return b;}
 void show(String n){if(n.equals("Chat"))showWeb("https://dragon-ai.elmohandes.cv/");else if(n.equals("Admin"))showWeb("https://admin-mizo.elmohandes.cv/");else if(n.equals("Browser"))showWeb(url.getText().toString());else{if(web!=null)web.setVisibility(View.GONE);panel.setVisibility(View.VISIBLE);out.append("\n== "+n+" ==\n");if(n.equals("Tools"))out.append("Tools: Status, Audit, Files, Terminal approvals. Destructive commands require Approve+Run.\n");}}
 void showWeb(String u){try{if(web==null){web=new WebView(this);web.getSettings().setJavaScriptEnabled(true);web.getSettings().setDomStorageEnabled(true);web.setWebViewClient(new WebViewClient());rootLayout.addView(web,new LinearLayout.LayoutParams(-1,0,1));}panel.setVisibility(View.GONE);web.setVisibility(View.VISIBLE);web.loadUrl(u);}catch(Throwable e){if(out!=null)out.append("WebView unavailable: "+e+"\n");}}
 void savePrefs(){prefs.edit().putString("server",server.getText().toString().trim()).putString("token",token.getText().toString()).apply();}
 void setup(){savePrefs();try{JSONObject j=new JSONObject();j.put("token",token.getText().toString());api("POST","/api/setup",j);}catch(Exception e){out.append(e+"\n");}}
 void exec(boolean approved){try{JSONObject j=new JSONObject();j.put("command",cmd.getText().toString());j.put("approved",approved);api("POST","/api/exec",j);}catch(Exception e){}}
 void saveFile(){try{JSONObject j=new JSONObject();j.put("path",fileName.getText().toString());j.put("content",fileContent.getText().toString());api("POST","/api/files/write",j);}catch(Exception e){}}
 void api(String method,String path,JSONObject payload){savePrefs();out.append("\n> "+method+" "+path+"\n");new Thread(()->{try{URL u=new URL(server.getText().toString().trim()+path);HttpURLConnection c=(HttpURLConnection)u.openConnection();c.setRequestMethod(method);c.setConnectTimeout(10000);c.setReadTimeout(35000);c.setRequestProperty("Authorization","Bearer "+token.getText().toString());c.setRequestProperty("Content-Type","application/json");if(payload!=null){c.setDoOutput(true);c.getOutputStream().write(payload.toString().getBytes("UTF-8"));}int code=c.getResponseCode();InputStream in=code<400?c.getInputStream():c.getErrorStream();BufferedReader r=new BufferedReader(new InputStreamReader(in,"UTF-8"));StringBuilder s=new StringBuilder();String l;while((l=r.readLine())!=null)s.append(l).append("\n");runOnUiThread(()->out.append(code+" "+s+"\n"));}catch(Exception e){runOnUiThread(()->out.append("Offline/Error: "+e+"\n"));}}).start();}
 public void onBackPressed(){if(web!=null&&web.getVisibility()==View.VISIBLE&&web.canGoBack())web.goBack();else super.onBackPressed();}
}
