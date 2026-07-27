package com.mca.video.web;
import javax.servlet.*; import javax.servlet.annotation.WebFilter; import javax.servlet.http.*; import java.io.IOException;
@WebFilter("/app/*") public class AuthFilter implements Filter { public void init(FilterConfig config){} public void destroy(){} public void doFilter(ServletRequest q,ServletResponse p,FilterChain c)throws IOException,ServletException {HttpServletRequest r=(HttpServletRequest)q; HttpServletResponse s=(HttpServletResponse)p; if(r.getSession().getAttribute("userId")==null){s.sendRedirect(r.getContextPath()+"/login");return;} c.doFilter(q,p);} }
