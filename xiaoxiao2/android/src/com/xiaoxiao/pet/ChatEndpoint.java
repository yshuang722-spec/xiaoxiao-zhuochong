package com.xiaoxiao.pet;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.Proxy;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;

final class ChatEndpoint {
 static final String ADDRESS_HELP="仅本机 localhost 或 127.0.0.1 可使用 HTTP；其他接口必须使用 HTTPS。";
 final URL url;
 final boolean localHttp;
 private final int port;

 private ChatEndpoint(URL url, boolean localHttp, int port) {
  this.url=url;
  this.localHttp=localHttp;
  this.port=port;
 }

 static ChatEndpoint parse(String base)throws IOException {
  URI input;
  try { input=new URI(base.trim()).parseServerAuthority(); }
  catch(URISyntaxException e) { throw new IOException("API 地址格式不正确。"); }
  String scheme=input.getScheme(),host=input.getHost();
  int port=input.getPort();
  if(host==null||input.getRawUserInfo()!=null||input.getRawQuery()!=null||input.getRawFragment()!=null
      ||port==0||port>65535||input.getRawAuthority().endsWith(":"))
   throw new IOException("请输入不带用户名、密码、查询参数或片段的 API 地址。");
  boolean localHttp="http".equalsIgnoreCase(scheme);
  if(localHttp) {
   if(!"127.0.0.1".equals(host)&&!"localhost".equalsIgnoreCase(host))throw new IOException(ADDRESS_HELP);
   // Use a literal address so localhost never requires DNS or reaches an external host.
   host="127.0.0.1";
  } else if(!"https".equalsIgnoreCase(scheme)) throw new IOException(ADDRESS_HELP);
  String path=input.getRawPath().replaceAll("/+$","");
  if(!path.endsWith("/chat/completions"))path+="/chat/completions";
  URL url=new URL((localHttp?"http":"https")+"://"+host+(port<0?"":":"+port)+path);
  return new ChatEndpoint(url,localHttp,port<0?url.getDefaultPort():port);
 }

 static boolean keepSavedKey(String previous,ChatEndpoint next) {
  try {
   ChatEndpoint before=parse(previous);
   return before.localHttp==next.localHttp&&before.port==next.port
       &&before.url.getHost().equalsIgnoreCase(next.url.getHost());
  } catch(IOException e) { return false; }
 }

 boolean requiresKey() { return !localHttp; }

 HttpURLConnection open()throws IOException {
  HttpURLConnection connection=(HttpURLConnection)(localHttp?url.openConnection(Proxy.NO_PROXY):url.openConnection());
  connection.setInstanceFollowRedirects(false);
  return connection;
 }
}
