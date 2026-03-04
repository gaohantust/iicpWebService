package com.tjpd.platform.exception;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.web.servlet.HandlerExceptionResolver;
import org.springframework.web.servlet.ModelAndView;

/**
 * @author LZ.T
 * @version V2.0
 * @ClassName: ExcetptionProcessor
 * @Description: TODO 异常处理
 * @date 2016-11-27 上午12:07:11
 */
public class ExcetptionProcessor implements HandlerExceptionResolver {

    @Override
    public ModelAndView resolveException(HttpServletRequest request,
                                         HttpServletResponse response, Object handler, Exception ex) {
        return null;
    }

}
