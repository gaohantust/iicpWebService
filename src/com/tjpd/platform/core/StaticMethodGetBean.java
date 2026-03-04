package com.tjpd.platform.core;

import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;
/**
 * @author GH
 * @description: 静态方法获取 bean
 * @date 2023-09-27 13:24:06
 * @version: 1.0
 */
@Component
public class StaticMethodGetBean<T> implements ApplicationContextAware {
    private static ApplicationContext applicationContext;
    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        StaticMethodGetBean.applicationContext = applicationContext;
    }

    public static <T> T  getBean(String clazz) {
        return applicationContext != null? (T) applicationContext.getBean(clazz) :null;
    }
}