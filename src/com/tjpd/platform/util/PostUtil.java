package com.tjpd.platform.util;

import com.alibaba.fastjson.JSONObject;
import com.tjpd.common.equipmentInfo.domain.EquipmentInfo;
import com.tjpd.platform.core.IicpRequestBody;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.lang.management.ManagementFactory;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import com.alibaba.fastjson.JSONArray;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.system.BeanUtil;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sorting.common.extension.JiaqiangfjSortingTransceiverService;
import org.springframework.http.*;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.management.MBeanServer;
import javax.management.ObjectName;
import javax.management.Query;
import javax.servlet.http.HttpServletRequest;


/**
 * JAVA后端直接发送post请求
 *
 * @author PanFei
 * 2020-04-14 08:44:13
 */
public class PostUtil {

    /**
     * 发送post请求
     *
     * @param url      请求地址
     * @param json_str 需要发送的数据，转json字符串
     * @return
     * @throws Exception
     */
    public static Map<String, Object> _sendPost(String url, String json_str) throws Exception {
        Map<String, Object> returnMap = new LinkedHashMap<String, Object>();
        String errorStr = "";
        String status = "";
        String response = "";
        OutputStreamWriter out = null;
        BufferedReader in = null;
        // 打开和URL之间的连接
        URL realUrl = new URL(url);
        URLConnection conn = realUrl.openConnection();
        HttpURLConnection httpUrlConnection = (HttpURLConnection) conn;
        // 设置请求属性
        httpUrlConnection.setRequestProperty("Content-Type", "application/json");
//        httpUrlConnection.setRequestProperty("authorization", authorization);
        httpUrlConnection.setRequestProperty("x-adviewrtb-version", "2.1");
        httpUrlConnection.setConnectTimeout(10000);
        httpUrlConnection.setReadTimeout(10000);
        // 发送POST请求必须设置如下两行
        httpUrlConnection.setDoOutput(true);
        httpUrlConnection.setDoInput(true);
        // 获取URLConnection对象对应的输出流
        out = new OutputStreamWriter(httpUrlConnection.getOutputStream(), "UTF-8");
        // 发送请求参数
        out.write(json_str);
        // flush输出流的缓冲
        out.flush();
        httpUrlConnection.connect();
        // 定义BufferedReader输入流来读取URL的响应
        in = new BufferedReader(new InputStreamReader(httpUrlConnection.getInputStream(), "UTF-8"));
        String line;
        while ((line = in.readLine()) != null) {
            response += line;
        }
        status = new Integer(httpUrlConnection.getResponseCode()).toString();

        // 使用finally块来关闭输出流、输入流
        if (out != null) {
            out.close();
        }
        if (in != null) {
            in.close();
        }
        returnMap.put("status", status);
        returnMap.put("response", response);
        returnMap.put("errorStr", errorStr);
        return returnMap;
    }

    /**
     * 方法名称：sendPost
     * 输入参数：
     * String dataInterfaceNo 数据接口编号
     * String url //发送路径
     * String sendContent //发送内容
     * 返回值：
     * Map<String, Object> returnMap //返回响应Map
     * @return
     */
    public static Map<String,Object> sendPost(String dataInterfaceNo,String url, String sendContent) throws Exception {
        /**
         * (1)获取“系统代码参数”。
         */
        StationService stationService = BeanUtil.getBean(StationService.class);
        JiaqiangfjSortingTransceiverService jiaqiangfjSortingTransceiverService = BeanUtil.getBean(JiaqiangfjSortingTransceiverService.class);
        String sysCode = stationService.getParam("sys_code");
        /**
         * (2)创建“标准响应对象”IicpResponseBody responseData。
         */
        IicpResponseBody responseData = new IicpResponseBody();
        /**
         * (3)发送请求数据前预处理，执行以下逻辑：
         * ①　如果“系统代码参数”为“jiaqiangfj”（嘉强分拣工作站），调用“将标准请求报文转为嘉强中控请求报文”。
         * 如果方法返回对象为null，则拦截当前请求，结束处理；否则，将方法返回值重新赋值给入参的“发送内容”。
         */
        if ("jiaqiangfj".equals(sysCode)){
            sendContent = jiaqiangfjSortingTransceiverService.sortingToCcsRequestData(dataInterfaceNo, sendContent, responseData);
            if (sendContent == null) {
                return null;
            }
        }
        /**
         * (4)声明“响应Map”。Map<String, Object> responseMap。
         */
        Map<String, Object> responseMap = new LinkedHashMap<String, Object>();
        /**
         * (5)调用“_sendPost”方法，将方法返回值赋值给“响应Map”。方法入参为：入参的发送路径、入参的发送内容。
         */
        responseMap = _sendPost(url, sendContent);
        /**
         * (6)接收响应数据后预处理，执行以下逻辑：
         * ①　如果“系统代码参数”为“jiaqiangfj”（嘉强分拣工作站），调用“将嘉强中控响应报文转为标准响应报文”。将方法返回字符串赋值给“响应Map”的“response”属性。
         */
        if ("jiaqiangfj".equals(sysCode)){
            String s = jiaqiangfjSortingTransceiverService.ccsToSortingResponseData(dataInterfaceNo, responseMap.get("response").toString(), responseData);
            responseMap.put("response",s);
        }
        /**
         * (7)返回“响应Map”。
         */
        return responseMap;
    }

    /**
     * 发送post请求
     *
     * @param url      请求地址
     * @param
     * @return
     * @throws Exception
     */
    public static Map<String, Object> sendGet(StringBuilder url, Map<String,Object> requestParam,Map<String,Object> authorization) throws Exception {
        Map<String, Object> returnMap = new LinkedHashMap<String, Object>();
        StringBuilder errorStr = new StringBuilder();
        String status = "";
        StringBuilder response = new StringBuilder();

        BufferedReader in = null;
        // 打开和URL之间的连接

//        StringBuilder urlBuilder = new StringBuilder(url);
        if(requestParam!=null){
            url.append("?");
            for(Map.Entry<String,Object> entry:requestParam.entrySet()){
                url.append(entry.getKey()).append("=").append(entry.getValue()).append("&");
            }
            url.deleteCharAt(url.length()-1);
        }
        URL realUrl = new URL(url.toString());
        URLConnection conn = realUrl.openConnection();
        HttpURLConnection httpUrlConnection = (HttpURLConnection) conn;
        // 设置请求属性
//        httpUrlConnection.setRequestProperty("Content-Type", "application/json");
        authorization.forEach((k,v)->{
            httpUrlConnection.setRequestProperty(k,v.toString());
        });
//        httpUrlConnection.setRequestProperty("x-adviewrtb-version", "2.1");
        httpUrlConnection.setConnectTimeout(10000);
        httpUrlConnection.setReadTimeout(10000);
        // 设置请求方式　默认为GET
        httpUrlConnection.setRequestMethod("GET");
        // 设置是否向HttpURLConnection输出
        httpUrlConnection.setDoOutput(false);
        // 设置是否从httpUrlConnection读入
        httpUrlConnection.setDoInput(true);
        // 设置是否使用缓存
        httpUrlConnection.setUseCaches(true);
        // 设置此 HttpURLConnection 实例是否应该自动执行 HTTP 重定向
        httpUrlConnection.setInstanceFollowRedirects(true);
        httpUrlConnection.connect();
        if(httpUrlConnection.getResponseCode()==200){
            in = new BufferedReader(new InputStreamReader(httpUrlConnection.getInputStream(), "UTF-8"));
            String line;
            while ((line = in.readLine())!= null) {
                response.append(line);
            }

            status = Integer.toString(httpUrlConnection.getResponseCode());
        }else{
            in = new BufferedReader(new InputStreamReader(httpUrlConnection.getErrorStream(), "UTF-8"));
            String line;
            while ((line = in.readLine())!= null) {
                errorStr.append(line);
            }
        }

        if (in!= null) {
            in.close();
        }
        if(httpUrlConnection!=null){
            httpUrlConnection.disconnect();
        }


        returnMap.put("url", url.toString());
        returnMap.put("status", status);
        returnMap.put("response", response.toString());
        returnMap.put("errorStr", errorStr.toString());
        return returnMap;
    }


    public static Map<String, Object> sendHttpPOST(String url, String json_str) {
        Map<String, Object> returnMap = new LinkedHashMap<String, Object>();
        try {
            HttpMethod method = HttpMethod.POST;
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON_UTF8);
            headers.set("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/90.0.4430.85 Safari/537.36");

            HttpEntity<String> requestEntity = new HttpEntity(json_str, (MultiValueMap)headers);
            RestTemplate restTemplate = new RestTemplate();
            restTemplate.getMessageConverters().set(1, new StringHttpMessageConverter(StandardCharsets.UTF_8));
            ResponseEntity<String> responseEntity = restTemplate.exchange(url, method, requestEntity, String.class, new Object[0]);
            HttpStatus statusCode = responseEntity.getStatusCode();
            returnMap.put("status", statusCode.value());
            returnMap.put("response", responseEntity.getBody());
            return returnMap;
        } catch (Exception e) {
            e.printStackTrace();
            returnMap.put("status", "500");
            returnMap.put("response", e.getMessage());
            return returnMap;

        }
    }

//    public static Map<String, Object> sendHttpClientGet(StringBuilder url, Map<String,Object> requestParam,Map<String,Object> authorization) throws Exception {
//        Map<String, Object> returnMap = new LinkedHashMap<String, Object>();
//        // 1.创建httpclient
//        CloseableHttpClient httpClient = HttpClients.createDefault();
//        //2. 创建HttpGet，设置URL访问地址
//        if(requestParam!=null){
//            url.append("?");
//            for(Map.Entry<String,Object> entry:requestParam.entrySet()){
//                url.append(entry.getKey()).append("=").append(entry.getValue()).append("&");
//            }
//            url.deleteCharAt(url.length()-1);
//        }
//        String urlTest = url.toString();
//        HttpGet httpGet = new HttpGet(urlTest);
//        // 请求头添加 setheader
//        if(authorization!=null){
//            authorization.forEach((k,v)->{
//                httpGet.setHeader(k,v.toString());
//            });
//        }
//        String response = "";
//        String status = "";
//        String errorStr = "";
//        CloseableHttpResponse closeableHttpResponse = httpClient.execute(httpGet);
//        if(closeableHttpResponse.getStatusLine().getStatusCode()==200){
//            HttpEntity entity = closeableHttpResponse.getEntity();
//            response = EntityUtils.toString(entity, "UTF-8");
//            status = Integer.toString(closeableHttpResponse.getStatusLine().getStatusCode());
//        }else{
//            HttpEntity entity = closeableHttpResponse.getEntity();
//            errorStr = EntityUtils.toString(entity, "UTF-8");
//        }
//        if(closeableHttpResponse!=null){
//            closeableHttpResponse.close();
//        }
//        if(httpClient!=null){
//            httpClient.close();
//        }
//        returnMap.put("url", url.toString());
//        returnMap.put("status", status);
//        returnMap.put("response", response.toString());
//        returnMap.put("errorStr", errorStr.toString());
//        return returnMap;
//    }


    /**
     * 发送post请求
     * @param url 请求地址
     * @param sanyRequestBody 需要发送的数据  SanyRequestBody
     * @return
     * @throws Exception
     */
    public static Map<String, Object> sendPost(String url, IicpRequestBody sanyRequestBody) throws Exception{
        String json_str =JSONArray.toJSONString(sanyRequestBody);
        Map<String,Object> returnMap = new LinkedHashMap<String, Object>();
        String errorStr = "";
        String status = "";
        String response = "";
        OutputStreamWriter out = null;
        BufferedReader in = null;
        // 打开和URL之间的连接
        URL realUrl = new URL(url);
        URLConnection conn = realUrl.openConnection();
        HttpURLConnection httpUrlConnection = (HttpURLConnection) conn;
        // 设置请求属性
        httpUrlConnection.setRequestProperty("Content-Type", "application/json");
        httpUrlConnection.setRequestProperty("x-adviewrtb-version", "2.1");
        httpUrlConnection.setConnectTimeout(2000);
        httpUrlConnection.setReadTimeout(2000);
        // 发送POST请求必须设置如下两行
        httpUrlConnection.setDoOutput(true);
        httpUrlConnection.setDoInput(true);
        // 获取URLConnection对象对应的输出流
        out = new OutputStreamWriter (httpUrlConnection.getOutputStream(),"UTF-8");
        // 发送请求参数
        out.write(json_str);
        // flush输出流的缓冲
        out.flush();
        httpUrlConnection.connect();
        // 定义BufferedReader输入流来读取URL的响应
        in = new BufferedReader(new InputStreamReader(httpUrlConnection.getInputStream(),"UTF-8"));
        String line;
        while ((line = in.readLine()) != null) {
            response += line;
        }
        status = new Integer(httpUrlConnection.getResponseCode()).toString();

        // 使用finally块来关闭输出流、输入流
        if (out != null) { out.close();}
        if (in != null) {in.close();}
        returnMap.put("status", status);
        returnMap.put("response", response);
        returnMap.put("errorStr", errorStr);
        return returnMap;
    }

    //获取服务器的ip和端口
    /*public static String getLocalIPAndPort()  {
        try {
            getUrl();
            InetAddress inetAddress = InetAddress.getLocalHost();
            ServerSocket serverSocket = new ServerSocket(0); // 如果实际应用中已经绑定了固定端口，请替换为那个固定的端口号
            int port = serverSocket.getLocalPort();
            serverSocket.close(); // 关闭临时创建的ServerSocket
            String strResult = inetAddress.getHostAddress() + ":" + port;
            return strResult;
        }catch (Exception e){
            return "127.0.0.1:80";
        }
    }*/

    //获取本地服务器的ip地址和端口号
    public static String getLocalIPAndPort()
    {
        String serverIp = "";
        String serverPort = "";
        try {
            MBeanServer beanServer = ManagementFactory.getPlatformMBeanServer();
            Set<ObjectName> objectNames = beanServer.queryNames(new ObjectName("*:type=Connector,*"), Query.match(Query.attr("protocol"), Query.value("HTTP/1.1")));
            //serverIp = InetAddress.getLocalHost().getHostAddress();
            serverIp = "127.0.0.1";
            serverPort = objectNames.iterator().next().getKeyProperty("port");
        } catch (Exception e) {
            e.printStackTrace();
        }
        String ipAndPost = serverIp +":"+ serverPort;
        return ipAndPost;
    }



    /**
     * 从给定的URL获取JSON数据。
     *
     * @param urlString 要请求的URL字符串
     * @return 解析后的JSONObject或null（如果请求失败）
     */
    public static JSONObject fetchJson(String urlString) {
        try {
            URL url = new URL(urlString);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.connect();

            // 检查响应码是否为成功状态
            int responseCode = connection.getResponseCode();
            if (responseCode == HttpURLConnection.HTTP_OK) {
                BufferedReader in = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                String inputLine;
                StringBuilder content = new StringBuilder();
                while ((inputLine = in.readLine()) != null) {
                    content.append(inputLine);
                }
                in.close();
                // 将读取到的字符串转换为JSON对象
                return JSONObject.parseObject(content.toString());
            } else {
                return null;
            }
        } catch (IOException e) {
            return null;
        }
    }

}
