package com.whaa.knowledge.auth.filter;
import jakarta.servlet.*; import jakarta.servlet.http.*;
import com.whaa.knowledge.auth.service.JwtService;
import java.io.IOException; import java.util.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
@Component public class JwtAuthenticationFilter extends OncePerRequestFilter {
  private final JwtService jwt; JwtAuthenticationFilter(JwtService jwt){this.jwt=jwt;}
  @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain)throws ServletException,IOException {
    String header=request.getHeader("Authorization");
    if(header!=null&&header.startsWith("Bearer ")) try { JwtService.TokenClaims c=jwt.parse(header.substring(7)); var auth=new UsernamePasswordAuthenticationToken(c.subject(),null,c.roles().stream().map(r->new SimpleGrantedAuthority("ROLE_"+r)).toList()); SecurityContextHolder.getContext().setAuthentication(auth); } catch(Exception ignored) {}
    chain.doFilter(request,response);
  }
}
