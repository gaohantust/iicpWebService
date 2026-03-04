package com.tjpd.platform.util.json;


import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

/**
 * @author LZ.T
 * @version V2.0
 * @ClassName: GenUtil
 * @Description: TODO
 * @date 2016-11-27 上午12:22:09
 */
public class GenUtil {

    @SuppressWarnings("rawtypes")
    public static Class getSuperClassGenricType(Class clazz, int index) {
        Type genType = clazz.getGenericSuperclass();

        if (!(genType instanceof ParameterizedType)) {
            return Object.class;
        }
        Type[] params = ((ParameterizedType) genType).getActualTypeArguments();
        if (index >= params.length || index < 0) {
            throw new RuntimeException("参数" + (index < 0 ? "小于0" : "越界"));
        }
        if (!(params[index] instanceof Class)) {
            return Object.class;
        }
        return (Class) params[index];
    }

    public static Class getSuperClassGenricType(Class clazz) {
        return getSuperClassGenricType(clazz, 0);
    }

    public static Class getMethodReturnGenericType(Method method, int index) {
        Type returnType = method.getReturnType();
        if (!(returnType instanceof ParameterizedType)) {
            return Object.class;
        }

        ParameterizedType parameterizedType = (ParameterizedType) returnType;
        Type[] types = parameterizedType.getActualTypeArguments();
        if (index >= types.length || index < 0) {
            throw new RuntimeException("参数" + (index < 0 ? "小于0" : "越界"));
        }
        return (Class) types[index];

    }

    public static Class getMethodReturnGenericType(Method method) {
        return getMethodReturnGenericType(method, 0);
    }

    @SuppressWarnings("unchecked")
    public static List<Class> getMethodGenericParameterTypes(Method method,
                                                             int index) {
        List<Class> results = new ArrayList<Class>();
        Type[] genericParameterTypes = method.getGenericParameterTypes();
        if (index >= genericParameterTypes.length || index < 0) {
            throw new RuntimeException("����"
                    + (index < 0 ? "����С��0" : "����Խ��"));
        }
        Type genericParameterType = genericParameterTypes[index];
        if (genericParameterType instanceof ParameterizedType) {
            ParameterizedType aType = (ParameterizedType) genericParameterType;
            Type[] parameterArgTypes = aType.getActualTypeArguments();
            for (Type parameterArgType : parameterArgTypes) {
                Class parameterArgClass = (Class) parameterArgType;
                results.add(parameterArgClass);
            }
            return results;
        }
        return results;

    }

    @SuppressWarnings("unchecked")
    public static List<Class> getMethodGenericParameterTypes(Method method) {
        return getMethodGenericParameterTypes(method, 0);
    }

    public static Class getFieldGenericType(Field field, int index) {
        Type type = field.getGenericType();
        if (!(type instanceof ParameterizedType)) {
            return Object.class;
        }
        ParameterizedType parameterizedType = (ParameterizedType) type;
        Type[] types = parameterizedType.getActualTypeArguments();
        if (index < 0 || index > types.length) {
            throw new RuntimeException("����"
                    + (index < 0 ? "����С��0" : "����Խ��"));
        }
        return (Class) types[index];
    }

    public static Class getFieldGenericType(Field field) {
        return getFieldGenericType(field, 0);
    }

}
