package com.tjpd.iicp.log;

//import org.springframework.util.ObjectUtils;
//import org.springframework.util.StringUtils;

//import org.springframework.lang.Nullable;

import com.tjpd.platform.util.StringUtils;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.*;

/**
 * 日志服务框架客户端
 *
 * @author icerain
 * 2022-11-9
 */
public class LogService {

    public LogService() {
//        // 测试各format用法
//        LogService logService = this;
//        String stationNo = "STN0001";
//        String data = "{\"key1\":123,\"key2\":\"abc\"}";
//        //
//        logService.format("基础日志信息", stationNo, data, 100L, "key1", "value1");
//        logService.format("基础日志信息", stationNo, 100L, "key1", "value1"); // 无 data
//        logService.format("基础日志信息", stationNo, data, "key1", "value1"); // 无 spentTimeMs
//        logService.format("基础日志信息", stationNo, data, 100L); // 无 args
//        logService.format("基础日志信息", stationNo, null, "key1", "value1"); // 无 data 和 spentTimeMs
//        logService.format("基础日志信息", stationNo, null); // 无 data spentTimeMs 和 args
//        //
//        // 关键字段map
//        Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
//        keyFieldsMap.put("key1", "value1");
//        logService.formatMap("基础日志信息", stationNo, data, keyFieldsMap);
//        //
//        SortingKeyFields sortingKeyFields = new SortingKeyFields();
//        sortingKeyFields.setSteel_station_no("value1");
//        sortingKeyFields.setPlate_no("value2");
//        logService.formatObject("基础日志信息", stationNo, sortingKeyFields);
    }

    /**
     * 获得格式化的日志内容
     * @param msg 基础的日志信息描述
     * @param stationNo 工位编号（物理工位，一级工位）
     * @param data 数据报文内容，一般为JSON字符串格式
     * @param args 关键字段key和value的列表，key和value必须成对提供
     * @return
     */
    public String format(String msg, String stationNo, String data, Object ... args) {
        return this._format(msg, stationNo, data, -1L, (Object) null, (Map) null, args);
    }
    /**
     * 获得格式化的日志内容
     * @param msg 基础的日志信息描述
     * @param stationNo 工位编号（物理工位，一级工位）
     * @param spentTimeMs 记录业务处理消耗的毫秒数
     * @param args 关键字段key和value的列表，key和value必须成对提供
     * @return
     */
    public String format(String msg, String stationNo, long spentTimeMs, Object ... args) {
        return this._format(msg, stationNo, (String) null, spentTimeMs, (Object) null, (Map) null, args);
    }
    /**
     * 获得格式化的日志内容
     * @param msg 基础的日志信息描述
     * @param stationNo 工位编号（物理工位，一级工位）
     * @param data 数据报文内容，一般为JSON字符串格式
     * @param spentTimeMs 记录业务处理消耗的毫秒数
     * @param args 关键字段key和value的列表，key和value必须成对提供
     * @return
     */
    private String format(String msg, String stationNo, String data, long spentTimeMs, Object ... args) {
        return this._format(msg, stationNo, data, spentTimeMs, (Object) null, (Map) null, args);
    }

    /**
     * 获得格式化的日志内容
     * @param msg 基础的日志信息描述
     * @param obj 存储关键字段key和value的一般对象
     * @return
     */
    public String formatObject(String msg, String stationNo, Object obj) {
        return this._format(msg, stationNo, (String) null, -1L, obj, (Map) null);
    }
    /**
     * 获得格式化的日志内容
     * @param msg 基础的日志信息描述
     * @param stationNo 工位编号（物理工位，一级工位）
     * @param data 数据报文内容，一般为JSON字符串格式
     * @param obj 存储关键字段key和value的一般对象
     * @return
     */
    public String formatObject(String msg, String stationNo, String data, Object obj) {
        return this._format(msg, stationNo, data, -1L, obj, (Map) null);
    }
    /**
     * 获得格式化的日志内容
     * @param msg 基础的日志信息描述
     * @param spentTimeMs 记录业务处理消耗的毫秒数
     * @param obj 存储关键字段key和value的一般对象
     * @return
     */
    public String formatObject(String msg, String stationNo, long spentTimeMs, Object obj) {
        return this._format(msg, stationNo, (String) null, spentTimeMs, obj, (Map) null);
    }
    /**
     * 获得格式化的日志内容
     * @param msg 基础的日志信息描述
     * @param stationNo 工位编号（物理工位，一级工位）
     * @param data 数据报文内容，一般为JSON字符串格式
     * @param spentTimeMs 记录业务处理消耗的毫秒数
     * @param obj 存储关键字段key和value的一般对象
     * @return
     */
    public String formatObject(String msg, String stationNo, String data, long spentTimeMs, Object obj) {
        return this._format(msg, stationNo, data, spentTimeMs, obj, (Map) null);
    }

    /**
     * 获得格式化的日志内容
     * @param msg 基础的日志信息描述
     * @param stationNo 工位编号（物理工位，一级工位）
     * @param map 存储关键字段key和value的map
     * @return
     */
    public String formatMap(String msg, String stationNo, Map<String, Object> map) {
        return this._format(msg, stationNo, (String) null, -1L, (Object) null, map);
    }
    public String formatMap(String msg, String stationNo, String detail) {
        return this._format(msg, stationNo, (String) null, -1L, (Object) null, null,detail);
    }
    /**
     * 获得格式化的日志内容
     * @param msg 基础的日志信息描述
     * @param data 数据报文内容，一般为JSON字符串格式
     * @param map 存储关键字段key和value的map
     * @return
     */
    public String formatMap(String msg, String stationNo, String data, Map<String, Object> map) {
        return this._format(msg, stationNo, data, -1L, (Object) null, map);
    }
    /**
     * 获得格式化的日志内容
     * @param msg 基础的日志信息描述
     * @param stationNo 工位编号（物理工位，一级工位）
     * @param spentTimeMs 记录业务处理消耗的毫秒数
     * @param map 存储关键字段key和value的map
     * @return
     */
    public String formatMap(String msg, String stationNo, long spentTimeMs, Map<String, Object> map) {
        return this._format(msg, stationNo, (String) null, spentTimeMs, (Object) null, map);
    }
    /**
     * 获得格式化的日志内容
     * @param msg 基础的日志信息描述
     * @param stationNo 工位编号（物理工位，一级工位）
     * @param data 数据报文内容，一般为JSON字符串格式
     * @param spentTimeMs 记录业务处理消耗的毫秒数
     * @param map 存储关键字段key和value的map
     * @return
     */
    public String formatMap(String msg, String stationNo, String data, long spentTimeMs, Map<String, Object> map) {
        return this._format(msg, stationNo, data, spentTimeMs, (Object) null, map);
    }
    private String _format(String msg, String stationNo, String data, long spentTimeMs, Object obj, Map<String, Object> map, Object ... args) {
        return this._format0(msg, stationNo, data, spentTimeMs, obj, map,null,null,args);
    }
    public String formatDetail(String msg, String stationNo, String module, String detail) {
        return this._format0(msg, stationNo, null, -1L, null, null,module,detail,null);
    }
    /**
     * 获得格式化的日志内容
     * @param msg 基础的日志信息描述
     * @param stationNo 工位编号（物理工位，一级工位）
     * @param data 数据报文内容，一般为JSON字符串格式
     * @param spentTimeMs 记录业务处理消耗的毫秒数
     * @param obj 存储关键字段key和value的一般对象
     * @param map 存储关键字段key和value的map
     * @param args 关键字段key和value的列表，key和value必须成对提供
     * @return
     */
    private String _format0(String msg, String stationNo, String data, long spentTimeMs, Object obj, Map<String, Object> map,String module,String detail, Object ... args) {
        StringBuilder sb = new StringBuilder(4096);

        // 日志信息描述
        if (hasText(msg)) {
            sb.append("_LF_MSG:");
            sb.append(msg);
        }

        // 工位编号
        if (! hasText(stationNo)) {
            throw new RuntimeException("工位编号参数为必须项！");
        }
        sb.append(" _LF_STATION_NO:");
        sb.append(stationNo);

        // 日志信息所属模块
        if (hasText(module)) {
            sb.append(" _LF_MODULE:");
            sb.append(module);
        }

        // 日志信息详情
        if (hasText(detail)) {
            sb.append(" _LF_DETAIL:");
            String replaceAll = detail.replaceAll("\\s*|\r|\n|\t", "");
            sb.append(replaceAll);
        }

        // 记录业务处理消耗的毫秒数
        if (spentTimeMs >= 0L) {
            sb.append(" _LF_SPENT:");
            sb.append(spentTimeMs);
            sb.append("ms");
        }

        // 处理Object类型的实体
        if (obj != null) {
            Class cls = obj.getClass();
            Method[] methods = cls.getDeclaredMethods();
            for (int i=0,mlen=methods.length; i<mlen; i++) {
                Method method = methods[i];
                String key = method.getName();
                if (key.startsWith("get")) {
                    key = key.substring(3, 4).toLowerCase() + key.substring(4);
                } else if (key.startsWith("is")) {
                    key = key.substring(2, 3).toLowerCase() + key.substring(3);
                } else {
                    continue;
                }
                try {
                    Object value = method.invoke(obj);
                    this.joinKeyFields(sb, key, value);
                } catch (IllegalAccessException e) {
                    e.printStackTrace();
                } catch (InvocationTargetException e) {
                    e.printStackTrace();
                }
            }
        }

        // 处理Map中的key和value
        if ((map != null) && !map.isEmpty()) {
            Set<Map.Entry<String, Object>> set = map.entrySet();
            Iterator<Map.Entry<String, Object>> iterator = set.iterator();
            while (iterator.hasNext()) {
                Map.Entry<String, Object> entry = iterator.next();
                String key = entry.getKey();
                Object value = entry.getValue();
                //
                this.joinKeyFields(sb, key, value);
            }
        }

        // 处理关键字段key和value的列表
        if (args != null) {
            int len = args.length;
            if (len % 2 != 0) { // args中的key和value必须成对提供
                len --;
            }
            for (int i=0; i<len; i=i+2) {
                Object key = args[i];
                Object value = args[i + 1];
                this.joinKeyFields(sb, key, value);
            }
        }

        if (!StringUtils.isEmpty(data)){
            if (null != map && map.containsKey("vision_interface_type")){
                String vision_interface_type = StringUtils.getStringValue(map.get("vision_interface_type"));
                if ("共享文件夹".equals(vision_interface_type)) {
                    int index = data.indexOf("}{");
                    if (index != -1) {
                        data = data.substring(0, index + 1);
                    }
                }

            }
        }

        // 数据报文内容
        if (hasText(data)) {
            sb.append(" _LF_DATA:");
            sb.append(data);
        }

        // 输出结束标记
        if (sb.length() > 0) {
            //if (! sb.isEmpty()) {
            sb.append(" _LF_END");
        }

        return sb.toString();
    }
    private void joinKeyFields(StringBuilder sb, Object key, Object value) {
        if (!isEmptyObject(key) && !isEmptyObject(value)) {
            String keyStr = key.toString().toUpperCase();
            if (value.getClass().isArray()) {
                Object[] vs = (Object[]) value;
                for (Object v : vs) {
                    if (isEmptyObject(v)) continue;
                    sb.append(" _LF_");
                    sb.append(keyStr);
                    sb.append(":");
                    String replaceAll = v.toString().replaceAll("\r|\n|\t", "").trim();

                    sb.append(replaceAll);
                }
            } else {
                sb.append(" _LF_");
                sb.append(keyStr);
                sb.append(":");
                String replaceAll = value.toString().replaceAll("\r|\n|\t", "").trim();
                sb.append(replaceAll);
            }
        }
    }
    private boolean hasText(String str) {
        return str != null && !str.isEmpty();
    }
    private boolean isEmptyObject(Object obj) {
        if (obj == null) {
            return true;
        } else if (obj instanceof CharSequence) {
            return ((CharSequence)obj).length() == 0;
        } else {
            return false;
        }
    }

}
