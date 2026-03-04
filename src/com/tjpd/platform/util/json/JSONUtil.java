package com.tjpd.platform.util.json;


import java.util.*;

import com.alibaba.fastjson.JSONObject;
import org.springframework.web.bind.annotation.RequestBody;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.tjpd.platform.util.json.serializer.Iserializer;

/**
 * @author LZ.T
 * @version V2.0
 * @ClassName: JSONUtil
 * @Description: TODO
 * @date 2016-11-27 上午12:22:24
 */
public class JSONUtil {
    /**
     * @param
     * @return String
     * @throws
     * @Title: getJSONByList
     * @Description: 将LIST转化为JSON
     * @author CST-TONGLZ
     */
    private static String getJSONByList(Collection<?> coolCollection) {
        List<Object> list = new ArrayList<Object>(coolCollection);
        if (list.isEmpty())
            return "[]";
        StringBuffer bf = new StringBuffer("[");
        int size = list.size();
        Object obj;
        for (int i = 0; i < size; i++) {
            obj = list.get(i);
            bf.append(getJson(obj));
            if (i == size - 1)
                continue;
            bf.append(",");
        }
        bf.append("]");
        return bf.toString();
    }

    /**
     * @param
     * @return String
     * @throws
     * @Title: getJsonByEntity
     * @Description:Obj To Json
     * @author CST-TONGLZ
     */
    public static String getJson(Object entity) {
        if (entity == null) {
            return "{}";
        }
        if (entity instanceof Collection<?>)
            return getJSONByList((Collection<?>) entity);
        Iserializer ser = SerializerFactory.getSerializer(entity.getClass());
        String result = ser.write(entity, entity.getClass(), true, null);
        return result;
    }

    /**
     * @param entity
     * @return
     */

    public static String getJson2(Object entity) {
        return decodeUnicode(getJson(entity));
    }

    public static String decodeUnicode(String str) {
        char aChar;
        int len = str.length();
        StringBuffer outBuffer = new StringBuffer(len);
        for (int x = 0; x < len; ) {
            aChar = str.charAt(x++);
            if (aChar == '\\') {
                aChar = str.charAt(x++);
                if (aChar == 'u') {
                    // Read the xxxx
                    int value = 0;
                    for (int i = 0; i < 4; i++) {
                        aChar = str.charAt(x++);
                        switch (aChar) {
                            case '0':
                            case '1':
                            case '2':
                            case '3':
                            case '4':
                            case '5':
                            case '6':
                            case '7':
                            case '8':
                            case '9':
                                value = (value << 4) + aChar - '0';
                                break;
                            case 'a':
                            case 'b':
                            case 'c':
                            case 'd':
                            case 'e':
                            case 'f':
                                value = (value << 4) + 10 + aChar - 'a';
                                break;
                            case 'A':
                            case 'B':
                            case 'C':
                            case 'D':
                            case 'E':
                            case 'F':
                                value = (value << 4) + 10 + aChar - 'A';
                                break;
                            default:
                                throw new IllegalArgumentException(
                                        "Malformed   \\uxxxx   encoding.");
                        }
                    }
                    outBuffer.append((char) value);
                } else {
                    if (aChar == 't')
                        aChar = '\t';
                    else if (aChar == 'r')
                        aChar = '\r';
                    else if (aChar == 'n')
                        aChar = '\n';
                    else if (aChar == 'f')
                        aChar = '\f';
                    outBuffer.append(aChar);
                }
            } else
                outBuffer.append(aChar);
        }
        return outBuffer.toString();
    }
    /**
    * 获取一个JSONArray对象</br>
    * 当参数中某个值为空时转为""，以便进行JSONArray的转换
    *
    * @param obj 类型为List<Map<String,Object>>
    * @return JSONArray
    * @author zp
    * 
    */
   public static JSONArray getJsonArrayForListMap(Object obj) {
       List<Map<String,Object>> list=null;
//       JSON.parseArray
       try {
           list=(List<Map<String,Object>>)obj;
       }catch(ClassCastException e){
           System.err.println("类型转转失败"+e);
       }
       for (Map<String,Object> map:list){

           Iterator<Map.Entry<String, Object>> iterator = map.entrySet().iterator();
           while(iterator.hasNext()){
               Map.Entry<String, Object> nextMap = iterator.next();
               if (nextMap.getValue() == null) {
                   map.put(nextMap.getKey(),"");
               }
           }
       }
       JSONArray jsonArray= JSON.parseArray(JSON.toJSONString(list));

       return jsonArray;
   }

    /**
     * JSONArray 转  List<Map<String,Object>>
     * @param jsonArray
     * @return
     */
    public static List<Map<String,Object>> jsonArrayToListMap(JSONArray jsonArray){
        List<Map<String,Object>> list=new ArrayList<Map<String,Object>>();
        if (jsonArray!=null&&jsonArray.size()>0){
            for (int i = 0; i < jsonArray.size(); i++) {
                Map<String, Object> map = new HashMap<String, Object>();
                JSONObject jsonObject = jsonArray.getJSONObject(i);
                for (String key:jsonObject.keySet()) {
                    Object value = jsonObject.get(key);
                    map.put(key,value);
                }
                list.add(map);
            }
        }
        return list;
    }

    /**
     * 将二维数组形式的Jsonarray转换为二维数组返回
     * @param jsonArray
     * @return
     */
    public static byte[][] getJsonArrayByte(JSONArray jsonArray) {

        try {
            int rows = jsonArray.size();
            if (jsonArray.size() > 0){
                int columns = jsonArray.getJSONArray(0).size();
                byte[][] array = new byte[rows][columns];
                for (int i = 0; i < rows; i++) {
                    JSONArray row = jsonArray.getJSONArray(i);
                    for (int j = 0; j < columns; j++) {
                        array[i][j] = row.getByte(j);
                    }
                }
                return array;
            }else {
                return new byte[0][0];
            }

        } catch (Exception e) {
            return new byte[0][0];
        }
    }
}
