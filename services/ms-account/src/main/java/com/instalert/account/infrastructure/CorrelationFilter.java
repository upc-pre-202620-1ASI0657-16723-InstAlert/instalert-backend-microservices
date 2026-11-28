package com.instalert.account.infrastructure;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.UUID;
import org.slf4j.*;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
@Component
public class CorrelationFilter extends OncePerRequestFilter {
 private static final Logger log=LoggerFactory.getLogger(CorrelationFilter.class);
 @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain) throws ServletException,IOException {
  String cid=req.getHeader("X-Correlation-ID");
  if(cid==null || !cid.matches("[A-Za-z0-9_-]{1,64}"))cid=UUID.randomUUID().toString();
  MDC.put("correlationId",cid);res.setHeader("X-Correlation-ID",cid);long start=System.nanoTime();
  try {chain.doFilter(req,res);} finally {
   if(req.getRequestURI().startsWith("/api/"))log.info("http method={} path={} status={} durationMs={}",req.getMethod(),req.getRequestURI(),res.getStatus(),(System.nanoTime()-start)/1000000);
   MDC.remove("correlationId");
  }
 }
}
