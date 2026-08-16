package com.whaa.knowledge.auth.service;
import com.whaa.knowledge.config.AppProperties;
import com.whaa.knowledge.auth.pojo.SysUser;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import java.nio.charset.StandardCharsets;
import java.time.Instant; import java.util.*; import java.util.Base64; import java.security.MessageDigest;
import javax.crypto.Mac; import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Service;
@Service public class JwtService {
  private final AppProperties properties; private final byte[] secret;
  JwtService(AppProperties properties) { this.properties=properties; this.secret=properties.jwt().secret().getBytes(StandardCharsets.UTF_8); }
  public String issue(SysUser u, List<String> roles) { Map<String,Object> payload=new LinkedHashMap<>();payload.put("sub",u.getId().toString());payload.put("username",u.getUsername());payload.put("roles",roles);payload.put("exp",Instant.now().plusSeconds(properties.jwt().expirationSeconds()).getEpochSecond());String header=encode("{\"alg\":\"HS256\",\"typ\":\"JWT\"}");String body=encode(JSON.toJSONString(payload));String unsigned=header+"."+body;return unsigned+"."+encode(sign(unsigned)); }
  public TokenClaims parse(String token) { String[] parts=token.split("\\.");if(parts.length!=3||!MessageDigest.isEqual(decode(parts[2]),sign(parts[0]+"."+parts[1])))throw new IllegalArgumentException("无效令牌");JSONObject payload=JSON.parseObject(new String(decode(parts[1]),StandardCharsets.UTF_8));if(payload.getLongValue("exp")<Instant.now().getEpochSecond())throw new IllegalArgumentException("令牌已过期");return new TokenClaims(payload.getString("sub"),payload.getList("roles",String.class)); }
  private byte[] sign(String text){try{Mac mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(secret,"HmacSHA256"));return mac.doFinal(text.getBytes(StandardCharsets.UTF_8));}catch(Exception e){throw new IllegalStateException(e);}}
  private static String encode(String value){return encode(value.getBytes(StandardCharsets.UTF_8));} private static String encode(byte[] value){return Base64.getUrlEncoder().withoutPadding().encodeToString(value);} private static byte[] decode(String value){return Base64.getUrlDecoder().decode(value);} public record TokenClaims(String subject,List<String> roles){}
}
