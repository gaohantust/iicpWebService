package com.tjpd.platform.exception;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.xml.ws.RequestWrapper;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.system.BeanUtil;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sorting.common.SortingTransceiverService;
import com.tjpd.sorting.common.extension.JiaqiangfjSortingTransceiverService;
import org.apache.log4j.Logger;

import com.tjpd.platform.util.json.JSONUtil;
import org.slf4j.LoggerFactory;

/**
 * @author LZ.T
 * @version V1.0
 * @ClassName: ExceptionHandler
 * @Description: TODO 异常拦截器
 * @date 2017年8月14日 上午10:31:36
 */
public class ExceptionHandler implements Filter {
    private static Logger logger = Logger.getLogger(ExceptionHandler.class);
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(ExceptionHandler.class);
    private LogService logService = new LogService();

    @Override
    public void destroy() {
    }

    @SuppressWarnings("deprecation")
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain filterChain)
            throws IOException, ServletException {
        try {
            /**
             * (1)获取“系统代码参数”。
             */
            StationService stationService = BeanUtil.getBean(StationService.class);
            String sysCode = stationService.getParam("sys_code");
            /**
             * (2)获取“数据接口接收URL”。通过request.getServletPath()方法获取不带IP、端口和WEB上下文的URL。
             */
            HttpServletRequest httpServletRequest = (HttpServletRequest) request;
            HttpServletResponse httpServletResponse = (HttpServletResponse) response;
            String url = httpServletRequest.getServletPath();
            /**
             * (3)获取“需要转换的数据接口编号”。调用分拣收发器类的“获取需要转换的数据接口编号”方法。入参为“数据接口接收URL”。
             */
            SortingTransceiverService sortingTransceiverService = BeanUtil.getBean(SortingTransceiverService.class);
            String dataInterfaceNo = sortingTransceiverService.getDataInterfaceNo(url);
//            Map<String,Object> keyMap = new LinkedHashMap<>();
//            keyMap.put("sysCode",sysCode);
//            keyMap.put("url",url);
//            keyMap.put("dataInterfaceNo",dataInterfaceNo);
//            log.debug(logService.formatMap("【转换】向视觉子系统发送【发送结束分拣钢板信号】==开始执行", "XTJK", null, keyMap));

            /**
             * (4)如果“需要转换的数据接口编号”不为null，说明需要接收请求数据前预处理，执行以下逻辑：
             */
            if (dataInterfaceNo != null) {
                /**
                 * ①　如果“系统代码参数”为“jiaqiangfj”（嘉强分拣工作站），调用“将嘉强中控请求报文转为标准请求报文”。
                 * 如果方法返回对象为null，则拦截当前请求，结束处理；否则，将方法返回对象封装到requestWrapper对象中。
                 */
                if ("jiaqiangfj".equals(sysCode)) {
                    CustomHttpServletRequestWrapper requestWrapper = new CustomHttpServletRequestWrapper(httpServletRequest);
                    String requestBody = requestWrapper.getBody();
                    JSONObject jsonObject = JSONObject.parseObject(requestBody);
                    JiaqiangfjSortingTransceiverService jiaqiangfjSortingTransceiverService = BeanUtil.getBean(JiaqiangfjSortingTransceiverService.class);
                    Object[] objects = jiaqiangfjSortingTransceiverService.ccsToSortingRequestData(dataInterfaceNo, jsonObject);
                    IicpRequestBody iicpRequestBody = (IicpRequestBody)objects[0];
                    IicpResponseBody iicpResponseBody = (IicpResponseBody)objects[1];
                    JSONObject obj = new JSONObject();
                    if("0".equals(iicpResponseBody.getResponse_result())){
                        // 创建 RequestWrapper 并封装 iicpRequestBody
                        String jsonString = JSON.toJSONString(iicpRequestBody, SerializerFeature.WriteMapNullValue);
                        requestWrapper.setBody(jsonString);
                        CustomHttpServletResponseWrapper responseWrapper = new CustomHttpServletResponseWrapper(httpServletResponse);
                        // 将封装后的请求传递给后续处理链
                        filterChain.doFilter(requestWrapper, responseWrapper);
                        /**
                         *
                         */
                        byte[] responseBody = responseWrapper.getContent();
                        String responseContent = new String(responseBody, StandardCharsets.UTF_8);
                        obj = JSONObject.parseObject(responseContent);
                    }else{
                        obj.put("request_code",iicpResponseBody.getRequest_code());
                        obj.put("response_time",iicpResponseBody.getResponse_time());
                        obj.put("response_result",iicpResponseBody.getResponse_result());
                        obj.put("response_data",iicpResponseBody.getResponse_data());
                    }
                    /**
                     * ②　如果“系统代码参数”为“jiaqiangfj”（嘉强分拣工作站），调用“将标准响应报文转为嘉强中控响应报文”。将方法返回map对象封装到responseWrapper对象中。
                     */
                    Map<String, Object> stringObjectMap = jiaqiangfjSortingTransceiverService.sortingToCcsResponseData(dataInterfaceNo, obj,jsonObject);
                    String returnString = JSON.toJSONString(stringObjectMap, SerializerFeature.WriteMapNullValue);
                    // 设置响应内容类型（确保与原响应一致）
                    response.setContentType("application/json; charset=UTF-8");
                    response.setCharacterEncoding("UTF-8");

                    // 将修改后的内容写回响应
                    PrintWriter out = httpServletResponse.getWriter();
                    out.write(returnString);
                    out.flush();
                    return;
                }
            }
            filterChain.doFilter(request, response);
        } catch (Exception exception) {
            exception.printStackTrace();
            HttpServletResponse httpServletResponse = (HttpServletResponse) response;
            String causemessage;
            if (exception.getCause() != null) {
                causemessage = exception.getCause().getMessage();
                if (causemessage != null && causemessage.contains("Session失效")) {
                    httpServletResponse.setStatus(462, "session失效");
                    httpServletResponse.getWriter().flush();
                    return;
                } else if (causemessage != null
                        && causemessage.contains("Row was updated or deleted by another transaction")) {
                    httpServletResponse.setStatus(464, "并发错误");
                    httpServletResponse.getWriter().flush();
                    return;
                } else if (causemessage.contains("DELETE 语句与 ")) {
                    httpServletResponse.setStatus(465, "当前对象已经使用，不允许删除");
                    httpServletResponse.getWriter().flush();
                    return;
                }
            }
            // 业务异常
            if (exception.getCause() instanceof BusinessException || exception instanceof BusinessException) {
                BusinessException bex;
                if (exception.getCause() instanceof BusinessException) {
                    bex = (BusinessException) exception.getCause();
                } else {
                    bex = (BusinessException) exception;
                }
                httpServletResponse.setStatus(450);
                Map<String, String> jsonMap = new HashMap<String, String>();
                jsonMap.put("field", bex.getField());
                jsonMap.put("message", bex.getMessage());
                String jsonString = JSONUtil.getJson(jsonMap);
                response.setCharacterEncoding("UTF-8");
                response.getWriter().println(jsonString);
                response.getWriter().flush();

            } else if (exception instanceof LoginException || exception.getCause() instanceof LoginException) {
                LoginException le;
                if (exception instanceof LoginException) {
                    le = (LoginException) exception;
                } else {
                    le = (LoginException) exception.getCause();
                }
                httpServletResponse.setStatus(460);
                response.setCharacterEncoding("UTF-8");
                Map<String, String> jsonMap = new HashMap<String, String>();
                jsonMap.put("message", le.getMessage());
                String jsonString = JSONUtil.getJson(jsonMap);
                response.getWriter().println(jsonString);
                httpServletResponse.getWriter().flush();
            }
            // 没有操作权限,返回到等率页面,461
            else if (exception instanceof NotHasAuthorityException
                    || exception.getCause() instanceof NotHasAuthorityException) {

                httpServletResponse.setStatus(461, "用户没有操作权限");
                httpServletResponse.getWriter().flush();

            }
            //设备验证未通过
            else if (exception instanceof SafetyCertificationException
                    || exception.getCause() instanceof SafetyCertificationException) {
                httpServletResponse.setStatus(469, "安全认证失败");
                httpServletResponse.getWriter().flush();
            }
            // session,由于超时或者后面的账户将前面的账户挤掉导致前面用户的session失效,返回到等率页面,462
            else if (exception instanceof SessionInvalidException) {
                httpServletResponse.setStatus(462, "session失效");
                httpServletResponse.getWriter().flush();

            }
            // 当前账户已经登录,后面的用户不能登录,463
            else if (exception instanceof UserAlreadyLoginException) {
                httpServletResponse.setStatus(462, "当前用户已经登录");
                httpServletResponse.getWriter().flush();

            }
            // 技术异常,提示发生系统异常,请联系管理员,500
            else {

                String stack = getExceptionStack(exception);
                logger.error(stack);
                httpServletResponse.setStatus(500, "系统发生异常,请联系管理员");
                httpServletResponse.getWriter().flush();
            }
        }
    }

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {

    }

    public static String getExceptionStack(Exception e) {
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        try {
            e.printStackTrace(pw);
            return sw.toString();
        } finally {
            pw.close();
        }
    }

    public static String getExceptionStackold(Exception e) {
        StackTraceElement[] stackTraceElements = e.getStackTrace();
        String result = e.toString() + "\n";
        for (int index = stackTraceElements.length - 1; index >= 0; --index) {
            result += "at [" + stackTraceElements[index].getClassName() + ",";
            result += stackTraceElements[index].getFileName() + ",";
            result += stackTraceElements[index].getMethodName() + ",";
            result += stackTraceElements[index].getLineNumber() + "]\n";
        }
        return result;
    }

}
