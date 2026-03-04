package com.tjpd.platform.security;

import com.tjpd.platform.exception.NotHasAuthorityException;
import com.tjpd.platform.exception.SessionInvalidException;
import com.tjpd.platform.system.domain.Authority;
import com.tjpd.platform.system.service.DictionaryCacheService;
import org.apache.log4j.Logger;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.lang.reflect.Method;

/**
 * @author LZ.T
 * @version V1.0
 * @ClassName: SecurityInterceptor
 * @Description: TODO 系统安全管理器
 * @date 2017年8月15日 上午10:53:16
 */
public class SecurityInterceptor implements HandlerInterceptor {
    private static final Logger logger = Logger.getLogger(SecurityInterceptor.class);

    public SecurityInterceptor() {
        //System.out.println("===========系统安全管理器启动===========");
        DictionaryCacheService.loadDicMap();
        //SocketServer.openSocketServer();
        //HeziMqttClient.startMqttClient();
        //MyMqttClient.startMqttClient();
//        UtgardToKepserver.connectionKepserver();
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse respons, Object obj,
                                Exception exception) throws Exception {

    }

    @Override
    public void postHandle(HttpServletRequest request, HttpServletResponse respons, Object obj,
                           ModelAndView modelAndView) throws Exception {

    }

    @Override
    public boolean preHandle(HttpServletRequest httpServletRequest, HttpServletResponse httpServletResponse, Object handler) throws Exception {

        if (handler instanceof HandlerMethod) {
            HandlerMethod handlerMethod = (HandlerMethod) handler;
            NoToken classAnno = handlerMethod.getMethod().getDeclaringClass().getAnnotation(NoToken.class);
            //获取出Controller上的NoToken注解
            if (classAnno != null) {
                // 如果注解不为null, 说明不需要拦截, 直接放过
                return true;
            } else {
                Method method = handlerMethod.getMethod();
                handlerMethod.getMethodAnnotation(NoToken.class);
                //获取出方法上的NoToken注解
                NoToken access = method.getAnnotation(NoToken.class);
                if (access != null) {
                    // 如果注解不为null, 说明不需要拦截, 直接放过
                    return true;
                }
            }
        }

        String url = httpServletRequest.getServletPath();
        Authority needAuth = SecurityMetadataSource.checkUrl(url);
        logger.info("当前请求=" + url);
        if (needAuth != null) {
            logger.info("需要权限->" + needAuth.getCode() + "\n");
            SecurityUserDetail userDetails = getUserDetail(httpServletRequest);
            if (userDetails.isHasAuth(needAuth)) {
                return true;
            } else {
                logger.error("没有访问权限=" + url);
                throw new NotHasAuthorityException("没有访问权限");
            }
        }
        return true;
    }

    private SecurityUserDetail getUserDetail(HttpServletRequest request) {
        HttpSession session = request.getSession();
        Object userObj = session.getAttribute("CUR_USER");
        if (!(userObj instanceof SecurityUserDetail)) {
            throw new SessionInvalidException("Session失效,需要重新登录");
        }
        SecurityUserDetail userDetails = (SecurityUserDetail) userObj;
        if (userDetails == null || userDetails.getUser() == null)
            throw new SessionInvalidException("Session失效,需要重新登录");
        return userDetails;
    }

}
