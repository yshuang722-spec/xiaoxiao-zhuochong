package com.xiaoxiao.pet;

import android.app.*;import android.content.*;import android.os.*;import android.graphics.Color;import android.provider.Settings;import android.view.*;import android.widget.*;import android.text.InputType;
import org.json.*;import java.util.*;import java.util.concurrent.*;import java.io.*;import java.nio.charset.StandardCharsets;import javax.crypto.*;import javax.crypto.spec.GCMParameterSpec;import java.security.KeyStore;import android.security.keystore.*;import android.util.Base64;

final class Chat {
 static final ExecutorService executor=Executors.newFixedThreadPool(2);
 static final Map<String,Dialog> petChats=new HashMap<>();
 static boolean isPetChatOpen(String id){Dialog d=petChats.get(id);return d!=null&&d.isShowing();}
 static void closePet(String id){Dialog d=petChats.get(id);if(d!=null)d.dismiss();}
 static final Set<String> busy=Collections.synchronizedSet(new HashSet<>());
 static javax.crypto.SecretKey key()throws Exception{KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);if(!ks.containsAlias("xiaoxiao-api")){KeyGenerator g=KeyGenerator.getInstance("AES","AndroidKeyStore");g.init(new KeyGenParameterSpec.Builder("xiaoxiao-api",KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());g.generateKey();}return (javax.crypto.SecretKey)ks.getKey("xiaoxiao-api",null);}
 static void saveSecret(SharedPreferences.Editor editor,String text)throws Exception{Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key());editor.putString("api.secret",Base64.encodeToString(c.getIV(),2)+":"+Base64.encodeToString(c.doFinal(text.getBytes(StandardCharsets.UTF_8)),2));}
 static String secret()throws Exception{String s=Data.prefs().getString("api.secret","");if(s.isEmpty())return "";String[] v=s.split(":");Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,Base64.decode(v[0],2)));return new String(c.doFinal(Base64.decode(v[1],2)),StandardCharsets.UTF_8);}
 static EditText field(Context c,LinearLayout parent,String hint,String text,boolean password){EditText e=new EditText(c);e.setText(text);e.setHint(hint);e.setTextSize(15);e.setTextColor(Apple.INK);e.setHintTextColor(Apple.SECONDARY);e.setPadding(Apple.dp(c,14),Apple.dp(c,12),Apple.dp(c,14),Apple.dp(c,12));Sticker.field(e);e.setSingleLine(true);if(password)e.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);LinearLayout.LayoutParams item=new LinearLayout.LayoutParams(-1,-2);item.topMargin=Apple.dp(c,12);parent.addView(e,item);return e;}
 static void settings(Activity a){
  LinearLayout l=new LinearLayout(a);l.setOrientation(1);int pad=Apple.dp(a,16);l.setPadding(pad,Apple.dp(a,8),pad,Apple.dp(a,12));
  TextView help=Apple.label(a,"各角色共用接口，分别保留人设和聊天记录。支持 OpenAI 兼容接口。本机示例：http://127.0.0.1:8080/v1；其他地址必须用 HTTPS。",13,false);help.setTextColor(Apple.SECONDARY);l.addView(help);
  EditText url=field(a,l,"API 地址（本机或 HTTPS）",Data.prefs().getString("api.url",""),false);
  EditText model=field(a,l,"模型名称",Data.prefs().getString("api.model",""),false);
  EditText token=field(a,l,"API Key（同一服务留空保留）","",true);
  Switch auth=new Switch(a);auth.setTextColor(Apple.INK);auth.setText("使用 api-key 请求头（默认 Bearer）");auth.setPadding(0,Apple.dp(a,12),0,Apple.dp(a,12));
  auth.setChecked(Data.prefs().getBoolean("api.header",false));l.addView(auth);
  TextView status=Apple.label(a,"测试连接会发送一条简短消息，以实际模型回复核验接口。",12,false);status.setTextColor(Apple.SECONDARY);status.setPadding(0,Apple.dp(a,8),0,Apple.dp(a,8));
  Button test=new Button(a);test.setText("测试连接");Apple.button(test,false);l.addView(test,new LinearLayout.LayoutParams(-1,Apple.dp(a,48)));l.addView(status);
  test.setOnClickListener(v->probe(url,model,token,auth,status,test));
  ScrollView scroll=new SpringScrollView(a);scroll.addView(l);
  AlertDialog dialog=new Apple.Builder(a).setTitle("AI 接口设置").setView(scroll).setNegativeButton("取消",null)
   .setNeutralButton("清除 Key",(d,w)->{Data.prefs().edit().remove("api.secret").apply();Data.log("app","AI Key 已清除");})
   .setPositiveButton("保存",null).show();
  dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
   String u=url.getText().toString().trim();
   try{
    ChatEndpoint endpoint=u.isEmpty()?null:ChatEndpoint.parse(u);
    String previous=Data.prefs().getString("api.url","");
    String typed=token.getText().toString().trim();
    boolean keep=endpoint!=null&&ChatEndpoint.keepSavedKey(previous,endpoint);
    if(endpoint!=null&&endpoint.requiresKey()&&!previous.isEmpty()&&!keep&&typed.isEmpty())
     throw new IOException("更换接口服务商时请重新填写 Key。");
    SharedPreferences.Editor edit=Data.prefs().edit().putString("api.url",u)
      .putString("api.model",model.getText().toString().trim()).putBoolean("api.header",auth.isChecked());
    if(endpoint!=null&&!typed.isEmpty())saveSecret(edit,typed);
    else if(!keep)edit.remove("api.secret");
    edit.apply();
    Data.log("app","AI 设置已调整（不记录 Key）");dialog.dismiss();
   }catch(Exception e){status.setText(e.getMessage()==null?"设置保存失败，请检查填写内容。":e.getMessage());}
  });
 }
 static String selectedSecret(ChatEndpoint endpoint,EditText token)throws Exception{
  String typed=token.getText().toString().trim();
  if(!typed.isEmpty())return typed;
  return ChatEndpoint.keepSavedKey(Data.prefs().getString("api.url",""),endpoint)?secret():"";
 }
 static void probe(EditText url,EditText model,EditText token,Switch auth,TextView status,Button test){
  final String base=url.getText().toString().trim(),selectedModel=model.getText().toString().trim(),apiSecret;final ChatEndpoint endpoint;final boolean header=auth.isChecked();
  try{
   if(base.isEmpty()||selectedModel.isEmpty())throw new IOException("请先填写 API 地址和模型名称。");
   endpoint=ChatEndpoint.parse(base);
   apiSecret=selectedSecret(endpoint,token);if(endpoint.requiresKey()&&apiSecret.isEmpty())throw new IOException("请先填写 API Key，再测试连接。");
  }catch(Exception e){status.setText(e.getMessage()==null?"请检查接口设置。":e.getMessage());return;}
  test.setEnabled(false);status.setText("正在等待模型回复…");long start=SystemClock.elapsedRealtime();
  executor.execute(()->{
   try{
    JSONArray messages=new JSONArray().put(new JSONObject().put("role","user").put("content","请只回复：连接成功。"));
    String answer=ChatApi.request(messages,endpoint,selectedModel,apiSecret,header,endpoint.localHttp?256:48,endpoint.localHttp?60000:20000);
    double seconds=(SystemClock.elapsedRealtime()-start)/1000.0;
    String result="连接成功 · "+String.format(java.util.Locale.ROOT,"%.1f",seconds)+" 秒\n模型回复："+(answer.length()>100?answer.substring(0,100)+"…":answer);
    Data.log("app","AI 连接测试成功 durationMs="+(SystemClock.elapsedRealtime()-start));
    new Handler(Looper.getMainLooper()).post(()->status.setText(result));
   }catch(Exception e){
    Data.log("app","AI 连接测试失败："+e.getClass().getSimpleName());
    new Handler(Looper.getMainLooper()).post(()->status.setText("连接失败："+(e.getMessage()==null?"请检查网络和接口设置。":e.getMessage())));
   }finally{new Handler(Looper.getMainLooper()).post(()->test.setEnabled(true));}
  });
 }
 static void show(Context c,String role,String instance){final boolean overlay=!(c instanceof Activity);if(overlay&&isPetChatOpen(instance))return;if(busy.contains(role)){Toast.makeText(c,"该角色正在回复，请稍候",0).show();return;}Dialog dialog=overlay?CompactPanel.create(c):ClientPage.create(c);LinearLayout l=new LinearLayout(c);l.setOrientation(1);l.setPadding(Apple.dp(c,12),Apple.dp(c,10),Apple.dp(c,12),Apple.dp(c,13));LinearLayout top=new LinearLayout(c);top.setGravity(Gravity.CENTER_VERTICAL);TextView title=new TextView(c);title.setText(Data.name(role));title.setTextColor(Apple.INK);title.setTextSize(17);title.setSingleLine(true);title.setEllipsize(android.text.TextUtils.TruncateAt.END);title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);LinearLayout.LayoutParams titleCell=new LinearLayout.LayoutParams(0,-2,1);if(overlay){title.setGravity(Gravity.CENTER_HORIZONTAL);title.setPadding(0,0,0,0);title.setIncludeFontPadding(false);titleCell.height=Apple.dp(c,48);titleCell.gravity=Gravity.TOP;}top.addView(title,titleCell);if(!overlay){Button close=new Button(c);close.setText("关闭");Sticker.pill(close,false);top.addView(close,new LinearLayout.LayoutParams(-2,Apple.dp(c,38)));close.setOnClickListener(v->dialog.dismiss());}l.addView(top);
 TextView text=new TextView(c);text.setTextSize(15);text.setPadding(Apple.dp(c,10),Apple.dp(c,8),Apple.dp(c,10),Apple.dp(c,8));text.setTextColor(Apple.INK);text.setLineSpacing(0f,1f);ScrollView scroll=new SpringScrollView(c);scroll.addView(text);Sticker.field(scroll);LinearLayout.LayoutParams transcript=new LinearLayout.LayoutParams(-1,0,1);transcript.topMargin=Apple.dp(c,8);transcript.bottomMargin=Apple.dp(c,8);if(!overlay)l.addView(scroll,transcript);JSONArray history=Data.history(role);if(!overlay)render(text,history);EditText input=new EditText(c);input.setTextColor(Apple.INK);input.setHint("想和她说些什么？");input.setMaxLines(2);input.setMinHeight(Apple.dp(c,48));input.setTextSize(15);input.setHintTextColor(Apple.SECONDARY);input.setPadding(Apple.dp(c,14),Apple.dp(c,12),Apple.dp(c,14),Apple.dp(c,12));Sticker.field(input);LinearLayout composer=new LinearLayout(c);composer.setGravity(Gravity.CENTER_VERTICAL);LinearLayout.LayoutParams inputCell=new LinearLayout.LayoutParams(0,-2,1);inputCell.rightMargin=Apple.dp(c,8);composer.addView(input,inputCell);Button send=new Button(c);send.setText("发送");Apple.button(send,true);composer.addView(send,new LinearLayout.LayoutParams(Apple.dp(c,72),Apple.dp(c,50)));if(overlay)composer.setPadding(0,Apple.dp(c,4),0,0);l.addView(composer);TextView status=Apple.label(c,"",overlay?14:12,false);status.setTextColor(Apple.SECONDARY);status.setMaxLines(2);status.setLineSpacing(0f,1f);status.setVisibility(View.GONE);status.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int count,int after){}public void onTextChanged(CharSequence s,int a,int before,int count){status.setVisibility(s.length()==0?View.GONE:View.VISIBLE);}public void afterTextChanged(android.text.Editable s){}});if(overlay){status.setPadding(Apple.dp(c,2),Apple.dp(c,2),Apple.dp(c,2),0);l.addView(status,l.indexOfChild(composer));}else l.addView(status);
 dialog.setContentView(l);PetService.Pet owner=PetService.instance==null?null:PetService.instance.pets.get(instance);if(overlay){petChats.put(instance,dialog);dialog.setOnDismissListener(d->{if(petChats.get(instance)==dialog)petChats.remove(instance);if(owner!=null)owner.clearBubble();android.view.inputmethod.InputMethodManager ime=(android.view.inputmethod.InputMethodManager)c.getSystemService(Context.INPUT_METHOD_SERVICE);if(ime!=null)ime.hideSoftInputFromWindow(input.getWindowToken(),0);});CompactPanel.showComposer(dialog,c,owner,"小小桌宠-角色对话/"+instance);if(owner!=null&&owner.visible)owner.reply("在下方输入消息，我会在这里回复。聊天记录可在客户端查看。");}else{ClientPage.show(dialog,"小小桌宠-客户端对话/"+role);scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));}

 send.setOnClickListener(v->{String message=input.getText().toString().trim();if(message.isEmpty()||message.length()>8000)return;final ChatEndpoint endpoint;final String model,apiKey;final boolean header;
   try{SharedPreferences prefs=Data.prefs();String base=prefs.getString("api.url","");model=prefs.getString("api.model","");if(base.isEmpty()||model.isEmpty())throw new IOException("请先在控制页右上角的设置中填写 AI 接口。");endpoint=ChatEndpoint.parse(base);apiKey=secret();header=prefs.getBoolean("api.header",false);if(endpoint.requiresKey()&&apiKey.isEmpty())throw new IOException("请先填写 API Key。");}
   catch(Exception e){status.setText(e instanceof IOException?e.getMessage():"API Key 读取失败，请重新保存。");return;}if(!busy.add(role))return;send.setEnabled(false);input.setText("");status.setText(overlay?"你："+message:"正在回复…");send.setText("回复中");if(overlay&&owner!=null)owner.thinking();if(PetService.instance!=null)PetService.instance.talking(instance);executor.execute(()->{try{JSONArray h=Data.history(role);JSONArray messages=new JSONArray();messages.put(new JSONObject().put("role","system").put("content",Data.chatPrompt(role)));for(int i=Math.max(0,h.length()-20);i<h.length();i++)messages.put(h.get(i));messages.put(new JSONObject().put("role","user").put("content",message));String answer=ChatApi.request(messages,endpoint,model,apiKey,header,600,60000);h.put(new JSONObject().put("role","user").put("content",message));h.put(new JSONObject().put("role","assistant").put("content",answer));Data.history(role,h);Data.log(role,"对话完成");new Handler(Looper.getMainLooper()).post(()->{if(!overlay)render(text,h);status.setText(overlay?"你："+message:"");if(PetService.instance!=null&&(!overlay||isPetChatOpen(instance)))PetService.instance.reply(instance,answer);if(!overlay)scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));});}catch(Exception e){Data.log(role,"对话失败："+e.getClass().getSimpleName());new Handler(Looper.getMainLooper()).post(()->{if(overlay&&owner!=null)owner.clearBubble();status.setText(e.getMessage()==null?"请求失败，请检查网络和接口设置。":e.getMessage());input.setText(message);});}finally{busy.remove(role);new Handler(Looper.getMainLooper()).post(()->{send.setEnabled(true);send.setText("发送");});}});});
 }
 static String displayText(String value){return value.replace("\r\n","\n").replace('\r','\n').replaceAll("\n(?:[\\t ]*\n)+","\n").trim();}
 static void render(TextView v,JSONArray h){android.text.SpannableStringBuilder s=new android.text.SpannableStringBuilder();for(int i=0;i<h.length();i++){JSONObject m=h.optJSONObject(i);if(m==null)continue;if(s.length()>0)s.append("\n");boolean user="user".equals(m.optString("role"));String message=(user?"你：":"她：")+displayText(m.optString("content"));if(user)s.append(message);else s.append("→ ").append(message);}v.setText(s.length()==0?"可以连续聊天，右上角 × 结束对话。":s);}


}
