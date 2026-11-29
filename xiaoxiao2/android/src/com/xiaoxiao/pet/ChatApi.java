package com.xiaoxiao.pet;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.nio.charset.StandardCharsets;
import org.json.JSONArray;
import org.json.JSONObject;

final class ChatApi {
 static final String MIMO_HOST="api.xiaomimimo.com";

 static String request(JSONArray messages,ChatEndpoint endpoint,String model,String key,
     boolean apiKeyHeader,int tokenLimit,int timeout)throws Exception {
  if(endpoint.requiresKey()&&key.isEmpty())throw new IOException("请先填写 API Key。");
  boolean mimo=MIMO_HOST.equalsIgnoreCase(endpoint.url.getHost());
  HttpURLConnection con=endpoint.open();
  try {
   con.setConnectTimeout(15000);
   con.setReadTimeout(timeout);
   con.setRequestMethod("POST");
   con.setDoOutput(true);
   con.setRequestProperty("Content-Type","application/json");
   if(!key.isEmpty()) {
    if(apiKeyHeader||mimo)con.setRequestProperty("api-key",key);
    else con.setRequestProperty("Authorization","Bearer "+key);
   }
   JSONObject payload=new JSONObject().put("model",model).put("messages",messages)
       .put("stream",false).put("max_tokens",tokenLimit);
   if(mimo)payload.put("thinking",new JSONObject().put("type","disabled"));
   try(OutputStream out=con.getOutputStream()) {
    out.write(payload.toString().getBytes(StandardCharsets.UTF_8));
   }
   int code=con.getResponseCode();
   if(code<200||code>=300)throw new IOException("接口返回 HTTP "+code+"，请检查地址、模型、Key 或额度。");
   String data;
   try(InputStream in=con.getInputStream();ByteArrayOutputStream b=new ByteArrayOutputStream()) {
    byte[] buffer=new byte[8192];
    for(int n;(n=in.read(buffer))!=-1;)b.write(buffer,0,n);
    data=new String(b.toByteArray(),StandardCharsets.UTF_8);
   }
   Object content=new JSONObject(data).getJSONArray("choices").getJSONObject(0).getJSONObject("message").opt("content");
   if(!(content instanceof String)||((String)content).trim().isEmpty())throw new IOException("接口没有返回文本回复");
   return (String)content;
  } finally { con.disconnect(); }
 }
}
