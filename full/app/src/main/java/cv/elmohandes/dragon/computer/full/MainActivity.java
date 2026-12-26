package cv.elmohandes.dragon.computer.full;
import android.app.Activity;import android.content.*;import android.net.Uri;import android.os.Bundle;import android.view.View;import android.widget.*;import java.io.*;import java.net.*;
public class MainActivity extends Activity{
 EditText server,token,goal,cmd,fileName,fileContent;TextView out;
 protected void onCreate(Bundle b){super.onCreate(b);try{init();}catch(Throwable e){TextView t=new TextView(this);t.setText("Dragon startup error: "+e);setContentView(t);}}
 void init(){
  ScrollView sv=new ScrollView(this);LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(32,32,32,32);sv.addView(root);
  TextView title=new TextView(this);title.setText("Dragon Ai");title.setTextSize(24);root.addView(title);
  TextView sub=new TextView(this);sub.setText("Terminal - Files - Tools - Chat - Browser - Admin");root.addView(sub);
  server=field(root,"Server","https://8790-agrjf723cnl5qtd426ooloo6ge.instabox.tech");
  token=field(root,"Owner token","");
  addBtn(root,"Setup",new View.OnClickListener(){public void onClick(View v){api("POST","/api/setup","{\"token\":\""+esc(token.getText().toString())+"\"}");}});
  addBtn(root,"Status",new View.OnClickListener(){public void onClick(View v){api("GET","/api/status",null);}});
  goal=field(root,"Goal / المهمة","Create a workspace report");addBtn(root,"Create Agent Task",new View.OnClickListener(){public void onClick(View v){api("POST","/api/tasks","{\"goal\":\""+esc(goal.getText().toString())+"\"}");}});addBtn(root,"List Tasks",new View.OnClickListener(){public void onClick(View v){api("GET","/api/tasks",null);}});cmd=field(root,"Command","uname -a");
  addBtn(root,"Run Terminal",new View.OnClickListener(){public void onClick(View v){exec(false);}});
  addBtn(root,"Approve and Run",new View.OnClickListener(){public void onClick(View v){exec(true);}});
  fileName=field(root,"File","note.txt");fileContent=field(root,"Content","Hello Dragon");
  addBtn(root,"List Files",new View.OnClickListener(){public void onClick(View v){api("GET","/api/files",null);}});
  addBtn(root,"Save File",new View.OnClickListener(){public void onClick(View v){api("POST","/api/files/write","{\"path\":\""+esc(fileName.getText().toString())+"\",\"content\":\""+esc(fileContent.getText().toString())+"\"}");}});
  addBtn(root,"Audit",new View.OnClickListener(){public void onClick(View v){api("GET","/api/audit",null);}});
  addBtn(root,"Chat",new View.OnClickListener(){public void onClick(View v){open("https://dragon-ai.elmohandes.cv/");}});
  addBtn(root,"Browser",new View.OnClickListener(){public void onClick(View v){open("https://www.google.com/");}});
  addBtn(root,"Admin",new View.OnClickListener(){public void onClick(View v){open("https://admin-mizo.elmohandes.cv/");}});
  out=new TextView(this);out.setText("Ready. Enter owner token, tap Setup, then Status.\n");root.addView(out);
  setContentView(sv);
 }
 EditText field(LinearLayout r,String h,String v){EditText e=new EditText(this);e.setHint(h);e.setText(v);r.addView(e);return e;}
 void addBtn(LinearLayout r,String s,View.OnClickListener l){Button b=new Button(this);b.setText(s);b.setOnClickListener(l);r.addView(b);}
 void open(String u){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(u)));}catch(Throwable e){out.append("Open failed: "+e+"\n");}}
 String esc(String s){return s.replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n");}
 void exec(boolean a){api("POST","/api/exec","{\"command\":\""+esc(cmd.getText().toString())+"\",\"approved\":"+a+"}");}
 void api(final String method,final String path,final String payload){out.append("\n> "+method+" "+path+"\n");new Thread(new Runnable(){public void run(){try{URL u=new URL(server.getText().toString().trim()+path);HttpURLConnection c=(HttpURLConnection)u.openConnection();c.setRequestMethod(method);c.setConnectTimeout(10000);c.setReadTimeout(35000);c.setRequestProperty("Authorization","Bearer "+token.getText().toString());c.setRequestProperty("Content-Type","application/json");if(payload!=null){c.setDoOutput(true);OutputStream o=c.getOutputStream();o.write(payload.getBytes("UTF-8"));o.close();}int code=c.getResponseCode();InputStream in=code<400?c.getInputStream():c.getErrorStream();BufferedReader r=new BufferedReader(new InputStreamReader(in,"UTF-8"));final StringBuilder s=new StringBuilder();String l;while((l=r.readLine())!=null)s.append(l).append("\n");final int fc=code;runOnUiThread(new Runnable(){public void run(){out.append(fc+" "+s+"\n");}});}catch(final Throwable e){runOnUiThread(new Runnable(){public void run(){out.append("Offline/Error: "+e+"\n");}});}}}).start();}
}
