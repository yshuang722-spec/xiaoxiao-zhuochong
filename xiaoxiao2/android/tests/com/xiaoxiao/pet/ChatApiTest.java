package com.xiaoxiao.pet;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpsConfigurator;
import com.sun.net.httpserver.HttpsServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ProxySelector;
import java.net.Proxy;
import java.net.SocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.KeyStore;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLHandshakeException;
import org.json.JSONArray;
import org.json.JSONObject;

public final class ChatApiTest {
 interface Throwing { void run() throws Exception; }
 static int checks;
 static void check(boolean result,String description) {
  if(!result) throw new AssertionError(description);
  checks++;
 }
 static void fails(Throwing action,String expected)throws Exception{
  try { action.run(); } catch(IOException e) {
   check(expected.isEmpty()||e.getMessage().contains(expected),"expected "+expected+", got "+e);
   return;
  }
  throw new AssertionError("expected IOException: "+expected);
 }
 static String address(String base)throws IOException { return ChatEndpoint.parse(base).url.toString(); }

 static void addresses()throws Exception{
  check(address(" HTTP://LOCALHOST:8080/v1/// ").equals("http://127.0.0.1:8080/v1/chat/completions"),"normalize localhost");
  check(address("http://127.0.0.1:8080/v1/chat/completions/").equals("http://127.0.0.1:8080/v1/chat/completions"),"full endpoint");
  check(address("https://example.com").equals("https://example.com/chat/completions"),"remote HTTPS");
  check(address("https://example.com:8443/gateway/v1").equals("https://example.com:8443/gateway/v1/chat/completions"),"HTTPS custom path and port");
  check(address("https://[::1]:8443/v1").equals("https://[::1]:8443/v1/chat/completions"),"HTTPS IPv6");
  for(String bad:new String[]{"http://192.168.1.8:8080/v1","http://10.0.2.2/v1","http://example.com/v1",
      "http://localhost.example.com","http://localhost.","http://127.0.0.2",
      "http://127.1","http://2130706433","http://[::1]","http://0.0.0.0",
      "http://localhost@example.com","http://example.com@localhost","http://local%68ost",
      "http://127.0.0.1:0","http://127.0.0.1:65536","http://127.0.0.1:",
      "http://localhost/v1?token=foo","http://localhost/v1#fragment",
      "http://localhost\\example.com","https://","https:user","file:///tmp/test","/v1",""}) {
   fails(()->ChatEndpoint.parse(bad),"");
  }
  ChatEndpoint local=ChatEndpoint.parse("http://localhost:8080/v1");
  check(!local.requiresKey(),"local key is optional");
  check(ChatEndpoint.parse("https://example.com").requiresKey(),"HTTPS key requirement");
  check(ChatEndpoint.keepSavedKey("http://127.0.0.1:8080/api",local),"same-origin alias reuses key");
  check(!ChatEndpoint.keepSavedKey("https://127.0.0.1:8080/v1",local),"HTTPS key not reused over HTTP");
  check(!ChatEndpoint.keepSavedKey("http://localhost:8081/v1",local),"key isolated by port");
  check(!ChatEndpoint.keepSavedKey("https://cloud.example.com/v1",local),"cloud key stays off localhost");
  check(!ChatEndpoint.keepSavedKey("",local),"empty prior URL cannot release old key");
  check(!ChatEndpoint.keepSavedKey("http://localhost:8080",ChatEndpoint.parse("https://cloud.example.com")),"local key stays off cloud");
  check(ChatEndpoint.keepSavedKey("https://example.com/v1",ChatEndpoint.parse("https://EXAMPLE.COM:443/new")),"same HTTPS origin preserves existing key");
 }
 static final class Captured {
  String path,verb,type,bearer,apiKey;
  JSONObject payload;
  Captured(HttpExchange ex)throws IOException{
   path=ex.getRequestURI().getRawPath();verb=ex.getRequestMethod();
   type=ex.getRequestHeaders().getFirst("Content-Type");bearer=ex.getRequestHeaders().getFirst("Authorization");
   apiKey=ex.getRequestHeaders().getFirst("api-key");
   payload=new JSONObject(new String(ex.getRequestBody().readAllBytes(),StandardCharsets.UTF_8));
  }
 }
 static final String ANSWER="{\"choices\":[{\"message\":{\"content\":\"本地模拟回复\"}}]}";
 static JSONArray messages(String text) {return new JSONArray().put(new JSONObject().put("role","user").put("content",text));}
 static void reply(HttpExchange ex,int status,String body)throws IOException {
  if(status==302) {ex.sendResponseHeaders(status,-1);ex.close();return;}
  byte[] bytes=body.getBytes(StandardCharsets.UTF_8);
  ex.getResponseHeaders().set("Content-Type","application/json; charset=utf-8");
  ex.sendResponseHeaders(status,bytes.length);
  try(ex){ex.getResponseBody().write(bytes);}
 }
 static void local()throws Exception{
  AtomicReference<Captured> request=new AtomicReference<>();
  AtomicInteger redirected=new AtomicInteger();
  HttpServer server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
  server.createContext("/v1/chat/completions",ex->{request.set(new Captured(ex));reply(ex,200,ANSWER);});
  server.createContext("/denied/chat/completions",ex->reply(ex,401,"{}"));
  server.createContext("/empty/chat/completions",ex->reply(ex,200,"{\"choices\":[{\"message\":{\"content\":null}}]}"));
  server.createContext("/redirect/chat/completions",ex->{ex.getResponseHeaders().set("Location","/redirect-target");reply(ex,302,"");});
  server.createContext("/redirect-target",ex->{redirected.incrementAndGet();reply(ex,200,ANSWER);});
  server.start();
  ProxySelector saved=ProxySelector.getDefault();
  ProxySelector.setDefault(new ProxySelector(){
   public List<Proxy> select(URI uri){throw new AssertionError("local route consulted system proxy: "+uri);}
   public void connectFailed(URI uri,SocketAddress sa,IOException e){throw new AssertionError(e);}
  });
  try {
   int port=server.getAddress().getPort();
   ChatEndpoint endpoint=ChatEndpoint.parse("http://localhost:"+port+"/v1");
   check(ChatApi.request(messages("连接测试"),endpoint,"gemma-test","test-key",false,256,3000).equals("本地模拟回复"),"mock connection probe");
   Captured r=request.get();
   check(r.path.equals("/v1/chat/completions")&&r.verb.equals("POST")&&r.type.equals("application/json"),"POST and endpoint");
   check("Bearer test-key".equals(r.bearer)&&r.apiKey==null,"Bearer default");
   check(r.payload.getString("model").equals("gemma-test")&&!r.payload.getBoolean("stream")&&r.payload.getInt("max_tokens")==256,"OpenAI-compatible payload");
   check(r.payload.getJSONArray("messages").getJSONObject(0).getString("content").equals("连接测试"),"UTF-8 prompt");
   ChatEndpoint literal=ChatEndpoint.parse("http://127.0.0.1:"+port+"/v1/chat/completions");
   JSONArray conversation=messages("上一句").put(new JSONObject().put("role","user").put("content","新消息"));
   check(ChatApi.request(conversation,literal,"gemma-test","test-key",true,600,3000).equals("本地模拟回复"),"mock regular conversation");
   r=request.get();
   check(r.apiKey.equals("test-key")&&r.bearer==null,"optional api-key header");
   check(r.payload.getJSONArray("messages").length()==2&&r.payload.getInt("max_tokens")==600,"history and chat token limit");
   ChatApi.request(messages("无 Key"),literal,"gemma-test","",false,600,3000);
   check(request.get().bearer==null&&request.get().apiKey==null,"no empty/fabricated auth header");
   for(String ordinary:new String[]{"denied","empty","redirect"}){
    ChatEndpoint bad=ChatEndpoint.parse("http://localhost:"+port+"/"+ordinary);
    String expected=ordinary.equals("denied")?"401":ordinary.equals("empty")?"没有返回文本":"302";
    fails(()->ChatApi.request(messages("test"),bad,"gemma-test","test-key",false,256,3000),expected);
   }
   check(redirected.get()==0,"no redirect request");
  } finally {ProxySelector.setDefault(saved);server.stop(0);}
 }
 static void tls(String keyfile,char[] password)throws Exception{
  KeyStore keys=KeyStore.getInstance("PKCS12");
  try(var stream=Files.newInputStream(Paths.get(keyfile))) {keys.load(stream,password);}
  KeyManagerFactory factory=KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
  factory.init(keys,password);
  SSLContext ctx=SSLContext.getInstance("TLS");ctx.init(factory.getKeyManagers(),null,null);
  HttpsServer server=HttpsServer.create(new InetSocketAddress("127.0.0.1",0),0);
  server.setHttpsConfigurator(new HttpsConfigurator(ctx));
  AtomicReference<Captured> request=new AtomicReference<>();
  server.createContext("/v1/chat/completions",ex->{request.set(new Captured(ex));reply(ex,200,ANSWER);});
  server.start();
  try {
   int port=server.getAddress().getPort();
   ChatEndpoint good=ChatEndpoint.parse("https://localhost:"+port+"/v1");
   check(ChatApi.request(messages("TLS"),good,"cloud-test","cloud-key",false,48,3000).equals("本地模拟回复"),"HTTPS transport regression");
   check("Bearer cloud-key".equals(request.get().bearer)&&request.get().payload.getInt("max_tokens")==48,"HTTPS key and probe behavior");
   fails(()->ChatApi.request(messages("TLS"),good,"cloud-test","",false,48,3000),"API Key");
   ChatEndpoint wrongName=ChatEndpoint.parse("https://127.0.0.1:"+port+"/v1");
   try {ChatApi.request(messages("TLS"),wrongName,"cloud-test","key",false,48,3000);throw new AssertionError("TLS accepted wrong hostname");}
   catch(SSLHandshakeException expected){checks++;}
  } finally {server.stop(0);}
 }
 public static void main(String[] args)throws Exception{addresses();local();tls(args[0],args[1].toCharArray());System.out.println("PASS: "+checks+" assertions (URL policy, key isolation, mock HTTP, HTTPS and failure paths)");}
}
