package com.tjpd.extension.synxfj;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.platform.page.Page;
import com.tjpd.sortingMatching.loadplates.domain.SynxLoadPlates;
import com.tjpd.sortingMatching.loadplates.service.SynxLoadPlatesService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.page.Filter;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.system.service.DictionaryService;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.SysConfig;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.ccs.plc.kepserverConnector.UtgardToKepserver;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.loadplates.domain.SynxLoadPlates;
import com.tjpd.sortingMatching.loadplates.service.SynxLoadPlatesService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.system.GlobalLock;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.servlet.http.HttpServletResponse;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * @author hanyubao
 */
@Controller
@RequestMapping("/extension/synxfj/steelPlateFeeding")
public class SteelPlateFeedingSYNXFJController {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(SteelPlateFeedingSYNXFJController.class);//新增
    private final LogService logService = new LogService();

    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private RedisService redisService;
    @Autowired
    private SynxLoadPlatesService synxLoadPlatesService;
    @Autowired
    private StationService stationService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private DictionaryService dictionaryService;

    String key = Global.redis_loadedTaskQueue1;

    @RequestMapping("/query.do")
    @ResponseBody
    public String DistributeTasks(@RequestBody QueryCondition condition) {
        //“已下发任务列表”数据从“生产任务表”获取任务状态为（-1）的任务编号和套料图型号，并且按创建时间正序排序。
        Page<Map<String, Object>> mapList = receiveTaskService.queryDistributeTasks(condition);
        //调用loadingTask方法，如果已上料任务列表中存在已下发任务列表中的数据，则已下发任务列表中对应数据背景变灰色
        List<Map<String, String>> loadingTaskList = loadingTask(condition);
        ArrayList<String> arrayList = new ArrayList<>();
        for (Map<String, String> map : loadingTaskList) {
            arrayList.add(map.get("task_no").toString());
        }
        List<Map<String, Object>> data = mapList.getData();
        for (Map<String, Object> map : data) {
            String task_on = StringUtils.getStringValue(map.get("task_no"));
            //定义class属性，true为有灰色背景，false则无灰色背景
            if (arrayList.contains(task_on)) {
                map.put("class", true);
            } else {
                map.put("class", false);
            }
        }
        return mapList.toJson();
    }

    /**
     * 查询已下发
     * @param condition
     * @return
     */
    @RequestMapping("/loadingTask.do")
    @ResponseBody
    public List<Map<String, String>> loadingTask(@RequestBody QueryCondition condition) {
        //“已上料任务列表”数据从redis中获取key为“iicpWeb:synxfj:loadedTaskQueue1”获取任务编号和套料图型号。
        List<Map<String, String>> mapArrayList = new ArrayList<>();//按条件查出来的
        Map<String, Object> redisMap = (Map) redisService.get(key);
        if (redisMap == null){
            redisMap = new HashMap<String,Object>();
        }
        List<Map<String, String>> arrayList = new ArrayList<>();//无条件查出来的
        if (redisMap != null) {
            for (Map.Entry<String, Object> entry : redisMap.entrySet()) {
                List valueList = (List) entry.getValue();
                for (int i = 0; i < valueList.size(); i++) {
                    Map valueMap = (Map) valueList.get(i);
                    HashMap<String, String> map = new HashMap<>();
                    map.put("task_no", valueMap.get("task_no").toString());
                    map.put("casing_model", valueMap.get("casing_model").toString());
                    map.put("loading_time", valueMap.get("loading_time").toString());
                    arrayList.add(map);
                }
            }
        }
        List<Filter> filters = condition.getFilters();
        if (filters.size() > 0) {
            if (!filters.get(0).getValue().toString().isEmpty() || !filters.get(1).getValue().toString().isEmpty()) {
                String task_no = "";
                String casing_model = "";
                for (Filter filter : filters) {
                    String property = filter.getProperty();
                    if ("task_no".equals(property)) {
                        String value = (String) filter.getValue();
                        if (value != null) {
                            task_no = value;
                        }
                    } else {
                        String value = (String) filter.getValue();
                        if (value != null) {
                            casing_model = value;
                        }
                    }
                }
                for (Object value : redisMap.values()) {
                    List<Map<String, String>> valueList = (List<Map<String, String>>) value;
                    for (Map<String, String> v : valueList) {
                        String taskNo = v.get("task_no");
                        String casingModel = v.get("casing_model");
                        if (!task_no.isEmpty() && !casing_model.isEmpty()) {
                            if (taskNo.contains(task_no) && casingModel.contains(casing_model)) {
                                mapArrayList.add(v);
                            }
                        }
                        if (!task_no.isEmpty() && casing_model.isEmpty()) {
                            if (taskNo.contains(task_no)) {
                                mapArrayList.add(v);
                            }
                        }
                        if (task_no.isEmpty() && !casing_model.isEmpty()) {
                            if (casingModel.contains(casing_model)) {
                                mapArrayList.add(v);
                            }
                        }
                    }
                }
                return mapArrayList;
            }
        }
        return arrayList;
    }

    /**
     * 无钢板
     */
    @RequestMapping("/noSteelPlate.do")
    @ResponseBody
    public void noSteelPlate() {
        HashMap<String, Object> keyFieldsMap = new HashMap<>();
        try {
            GlobalLock.queueLock.lock();
            LinkedHashMap<String, List<Map<String, Object>>> originalMap = (LinkedHashMap<String, List<Map<String, Object>>>) redisService.get(key);
            ArrayList<Map<String, Object>> mapArrayList = new ArrayList<>();
            if (originalMap == null) {
                originalMap = new LinkedHashMap<String, List<Map<String, Object>>>();
            }
        /*List<Map<String, Object>> mapList = originalMap.get("无钢板");
        if (mapList!=null){
            for (Map<String, Object> map : mapList) {
                mapArrayList.add(map);
            }
        }*/
            //Map<String, List<Map<String, Object>>> redisMap = new HashMap<>();
            Map<String, Object> hashMap = new HashMap<>();
            hashMap.put("task_no", "无钢板");
            hashMap.put("casing_model", "无钢板");
            Date date = new Date();
            SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            String format = simpleDateFormat.format(date);
            hashMap.put("loading_time", format);
            mapArrayList.add(hashMap);
            String keyName = UUIDGenerator.getUUID()+"_无钢板";
            originalMap.put(keyName, mapArrayList);
            redisService.set(key, originalMap);
            //其次将无钢板数据存储到“上料工位钢板上料记录表”表中，
            // 其中id为redis中存储的id，
            // 任务编号为“无钢板”，
            // 套料图型号为“无钢板”，
            // 二级工位号为上料钢板工位号ARACK，
            // 上料时间为当前时间。
            SynxLoadPlates synxLoadPlates = new SynxLoadPlates();
            synxLoadPlates.setId(keyName);
            synxLoadPlates.setTask_no("无钢板");
            synxLoadPlates.setCasing_model("无钢板");
            synxLoadPlates.setStation_no("ARACK");
            synxLoadPlates.setStart_time(date);
            synxLoadPlatesService.save(synxLoadPlates);

            keyFieldsMap.put("TASK_NO","无钢板");
            keyFieldsMap.put("CASING_MODEL","无钢板");
            log.info(logService.formatMap("人工点击【无钢板上料】按钮","ARACK",null,keyFieldsMap));
            finished("无钢板","无钢板");
        }catch (Exception e){
            e.printStackTrace();
            keyFieldsMap.put("ERROR",e.getMessage());
            log.error(logService.formatMap("人工点击【无钢板上料】按钮失败","ARACK",null,keyFieldsMap));
        }finally {
            GlobalLock.queueLock.unlock();
        }
    }

    /**
     * 叠料钢板
     */
    @RequestMapping("/stackedSteelPlate.do")
    @ResponseBody
    public void stackedSteelPlate() {
        HashMap<String, Object> keyFieldsMap = new HashMap<>();
        try {
            GlobalLock.queueLock.lock();
            LinkedHashMap<String, List<Map<String, Object>>> originalMap = (LinkedHashMap<String, List<Map<String, Object>>>) redisService.get(key);
            ArrayList<Map<String, Object>> mapArrayList = new ArrayList<>();
            if (originalMap == null) {
                originalMap = new LinkedHashMap<String, List<Map<String, Object>>>();
            }
            //List<Map<String, Object>> mapList = originalMap.get("叠料钢板");
        /*if (mapList!=null){
            for (Map<String, Object> map : mapList) {
                mapArrayList.add(map);
            }
        }*/
            //Map<String, List<Map<String, Object>>> redisMap = new HashMap<>();
            Map<String, Object> hashMap = new HashMap<>();
            hashMap.put("task_no", "叠料钢板");
            hashMap.put("casing_model", "叠料钢板");
            Date date = new Date();
            SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            String format = simpleDateFormat.format(date);
            hashMap.put("loading_time", format);
            mapArrayList.add(hashMap);
            String keyName = UUIDGenerator.getUUID()+"_叠料钢板";
            originalMap.put(keyName, mapArrayList);
            redisService.set(key, originalMap);
            //其次将无钢板数据存储到“上料工位钢板上料记录表”表中，
            // 其中id为redis中存储的id，
            // 任务编号为“叠料钢板”，
            // 套料图型号为“叠料钢板”，
            // 二级工位号为上料钢板工位号，
            // 上料时间为当前时间。
            SynxLoadPlates synxLoadPlates = new SynxLoadPlates();
            synxLoadPlates.setId(keyName);
            synxLoadPlates.setTask_no("叠料钢板");
            synxLoadPlates.setCasing_model("叠料钢板");
            synxLoadPlates.setStation_no("ARACK");
            synxLoadPlates.setStart_time(date);
            synxLoadPlatesService.save(synxLoadPlates);

            keyFieldsMap.put("TASK_NO","叠料钢板");
            keyFieldsMap.put("CASING_MODEL","叠料钢板");
            log.info(logService.formatMap("人工点击【叠料钢板上料】按钮","ARACK",null,keyFieldsMap));
            finished("叠料钢板","叠料钢板");
        }catch (Exception e){
            e.printStackTrace();
            keyFieldsMap.put("ERROR",e.getMessage());
            log.error(logService.formatMap("人工点击【叠料钢板上料】按钮失败","ARACK",null,keyFieldsMap));
        }finally {
            GlobalLock.queueLock.unlock();
        }

    }

    /**
     * 上料
     * @param data
     */
    @RequestMapping("/loading.do")
    @ResponseBody
    public void loading(@RequestBody JSONObject data) {
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        String requestData = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue);
        try {
            GlobalLock.queueLock.lock();
            String task_no = data.getString("task_no");
            String casing_model = data.getString("casing_model");
            LinkedHashMap<String, List<Map<String, Object>>> originalMap = (LinkedHashMap<String, List<Map<String, Object>>>) redisService.get(key);
            if (originalMap == null) {
                originalMap = new LinkedHashMap<String, List<Map<String, Object>>>();
            }
            ArrayList<Map<String, Object>> mapArrayList = new ArrayList<>();
            Map<String, Object> hashMap = new HashMap<>();
            hashMap.put("task_no", task_no);
            hashMap.put("casing_model", casing_model);
            Date date = new Date();
            SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            String format = simpleDateFormat.format(date);
            hashMap.put("loading_time", format);
            mapArrayList.add(hashMap);
            originalMap.put(task_no, mapArrayList);
            redisService.set(key, originalMap);
            //其次将无钢板数据存储到“上料工位钢板上料记录表”表中，
            // 其中id为redis中存储的id，
            // 任务编号为当前任务编号，
            // 套料图型号为当前套料图型号，
            // 二级工位号为上料钢板工位号，
            // 上料时间为当前时间。
            SynxLoadPlates synxLoadPlates = new SynxLoadPlates();
            synxLoadPlates.setId(task_no);
            synxLoadPlates.setTask_no(task_no);
            synxLoadPlates.setCasing_model(casing_model);
            synxLoadPlates.setStation_no("ARACK");
            synxLoadPlates.setStart_time(date);
            synxLoadPlatesService.save(synxLoadPlates);

            keyFieldsMap.put("TASK_NO", task_no);
            keyFieldsMap.put("CASING_MODEL", casing_model);
            keyFieldsMap.put("MODULE", "下发任务");
            log.info(logService.formatMap("人工点击【确认上料】按钮", "ARACK", requestData, keyFieldsMap));
            finished(task_no,casing_model);
        } catch (Exception e) {
            keyFieldsMap.put("ERROR", e.getMessage());
            log.error(logService.formatMap("【钢板上料】上料失败", "ARACK", requestData, keyFieldsMap));
        }finally {
            GlobalLock.queueLock.unlock();
        }

    }

    /**
     * 撤销
     * @param data
     * @param status
     */
    @RequestMapping("/revoke.do")
    @ResponseBody
    public void revoke(@RequestBody JSONObject data,Integer status) {//status 为1时不触发日志记录，原因是因为“置顶”时需要先移除再添加
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        String requestData = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue);
        try {
            GlobalLock.queueLock.lock();
            String task_no = data.getString("task_no");
            String loading_time = data.getString("loading_time");
            String casing_model = data.getString("casing_model");
            LinkedHashMap<String, List<Map<String, Object>>> originalMap = (LinkedHashMap<String, List<Map<String, Object>>>) redisService.get(key);
            if (originalMap == null) {
                originalMap = new LinkedHashMap<String, List<Map<String, Object>>>();
            }
            boolean isBreak = false;
            if (task_no.contains("无钢板") || task_no.contains("叠料钢板")) {
                for (Map.Entry<String, List<Map<String, Object>>> originalEntry : originalMap.entrySet()) {
                    List<Map<String, Object>> value = originalEntry.getValue();
                    for (int i = 0; i < value.size(); i++) {
                        String time = value.get(i).get("loading_time").toString();
                        if (loading_time.equals(time)) {
                            String originalEntryKey = originalEntry.getKey();
                            originalMap.remove(originalEntryKey);
                            synxLoadPlatesService.delete(originalEntryKey);
                            isBreak = true;
                            break;
                        }
                    }
                    if (isBreak) {
                        break;
                    }
                }
                redisService.set(key, originalMap);
                String taskNoName = null;
                if (task_no.contains("无钢板")) {
                    taskNoName = "无钢板";
                    casing_model = "无钢板";
                } else {
                    taskNoName = "叠料钢板";
                    casing_model = "叠料钢板";
                }
                keyFieldsMap.put("TASK_NO", taskNoName);
                keyFieldsMap.put("CASING_MODEL", casing_model);
                keyFieldsMap.put("MODULE", "下发任务");
                if (status == null) {
                    log.info(logService.formatMap("人工点击【撤销】按钮", "ARACK", requestData, keyFieldsMap));
                }
                //调用【分拣系统发送钢板上料撤销】接口。
                //a.声明map对象并赋值。
                //当配置文件中的产线为“A”，则key为“area_A_1_8_revocation_STZ1110”，值为true。
                //	当配置文件中的产线不为“A”，则key为“area_B_1_8_revocation_STZ2107”，值为true。
                //调用工具类的UtgardToKepserver.writeOPCServer（map），进行移动。
                Map<String, Object> map = new HashMap<>();
                String productionLine = SysConfig.getString("production_line");
                if ("A".equals(productionLine)) {
                    map.put("area_A_1_8_revocation_STZ1110", true);
                }
                if ("B".equals(productionLine)) {
                    map.put("area_B_1_8_revocation_STZ2107", true);
                }
                keyFieldsMap.put("点位值",JSON.toJSONString(map));//
                if (UtgardToKepserver.writeOPCServer(map)) {
                    if (status == null) {
                        log.info(logService.formatMap("通知PLC【钢板上料】上料撤销成功", "ARACK", requestData, keyFieldsMap));
                    }
                }
                return;
            }
            originalMap.remove(task_no);
            synxLoadPlatesService.delete(task_no);
            redisService.set(key, originalMap);
            keyFieldsMap.put("TASK_NO", task_no);
            keyFieldsMap.put("CASING_MODEL", casing_model);
            keyFieldsMap.put("MODULE", "下发任务");

            //调用【分拣系统发送钢板上料撤销】接口。
            //a.声明map对象并赋值。
            //当配置文件中的产线为“A”，则key为“area_A_1_8_revocation_STZ1110”，值为true。
            //	当配置文件中的产线不为“A”，则key为“area_B_1_8_revocation_STZ2107”，值为true。
            //调用工具类的UtgardToKepserver.writeOPCServer（map），进行移动。
            Map<String, Object> map = new HashMap<>();
            String productionLine = SysConfig.getString("production_line");
            if ("A".equals(productionLine)) {
                map.put("area_A_1_8_revocation_STZ1110", true);
            }
            if ("B".equals(productionLine)) {
                map.put("area_B_1_8_revocation_STZ2107", true);
            }
            keyFieldsMap.put("点位值",JSON.toJSONString(map));//
            if (UtgardToKepserver.writeOPCServer(map)) {
                if (status == null) {
                    log.info(logService.formatMap("通知PLC【钢板上料】上料撤销成功", "ARACK", requestData, keyFieldsMap));
                }
            }
            if (status == null) {
                log.info(logService.formatMap("人工点击【撤销】按钮", "ARACK", requestData, keyFieldsMap));
            }
        } catch (Exception e) {
            keyFieldsMap.put("ERROR", e.getMessage());
            if (status == null) {
                log.error(logService.formatMap("人工点击【撤销】按钮失败", "ARACK", requestData, keyFieldsMap));
            }
        }finally {
            GlobalLock.queueLock.unlock();
        }

    }


    public boolean revokeForTop(JSONObject data) {//status 为1时不触发日志记录，原因是因为“置顶”时需要先移除再添加
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        String requestData = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue);
        try {
            String task_no = data.getString("task_no");
            String loading_time = data.getString("loading_time");
            String casing_model = data.getString("casing_model");
            LinkedHashMap<String, List<Map<String, Object>>> originalMap = (LinkedHashMap<String, List<Map<String, Object>>>) redisService.get(key);
            if (originalMap == null) {
                originalMap = new LinkedHashMap<String, List<Map<String, Object>>>();
            }
            boolean isBreak = false;
            if (task_no.contains("无钢板") || task_no.contains("叠料钢板")) {
                for (Map.Entry<String, List<Map<String, Object>>> originalEntry : originalMap.entrySet()) {
                    List<Map<String, Object>> value = originalEntry.getValue();
                    for (int i = 0; i < value.size(); i++) {
                        String time = value.get(i).get("loading_time").toString();
                        if (loading_time.equals(time)) {
                            String originalEntryKey = originalEntry.getKey();
                            originalMap.remove(originalEntryKey);
                            synxLoadPlatesService.delete(originalEntryKey);
                            isBreak = true;
                            break;
                        }
                    }
                    if (isBreak) {
                        break;
                    }
                }
                redisService.set(key, originalMap);
                String taskNoName = null;
                if (task_no.contains("无钢板")) {
                    taskNoName = "无钢板";
                    casing_model = "无钢板";
                } else {
                    taskNoName = "叠料钢板";
                    casing_model = "叠料钢板";
                }
                keyFieldsMap.put("TASK_NO", taskNoName);
                keyFieldsMap.put("CASING_MODEL", casing_model);
                keyFieldsMap.put("MODULE", "下发任务");
                if(isBreak){
                    log.debug(logService.formatMap("人工点击【置顶】按钮删除【无钢板】或【叠料钢板】", "ARACK", requestData, keyFieldsMap));
                }else{
                    log.debug(logService.formatMap("人工点击【置顶】按钮删除【无钢板】或【叠料钢板】,没有找到任务", "ARACK", requestData, keyFieldsMap));
                }
                return isBreak;
            }else{
                boolean isHaveTask = originalMap.containsKey(task_no);
                originalMap.remove(task_no);
                synxLoadPlatesService.delete(task_no);
                redisService.set(key, originalMap);
                keyFieldsMap.put("TASK_NO", task_no);
                keyFieldsMap.put("CASING_MODEL", casing_model);
                keyFieldsMap.put("MODULE", "下发任务");
                if(isHaveTask){
                    log.debug(logService.formatMap("人工点击【置顶】按钮删除任务", "ARACK", requestData, keyFieldsMap));
                }else{
                    log.debug(logService.formatMap("人工点击【置顶】按钮删除任务,没有找到任务", "ARACK", requestData, keyFieldsMap));
                }
                return isHaveTask;
            }

        } catch (Exception e) {
            keyFieldsMap.put("ERROR", e.getMessage());
            log.error(logService.formatMap("人工点击【置顶】按钮删除异常", "ARACK", requestData, keyFieldsMap));
        }
        return false;
    }

    /**
     * 置顶
     * @param data
     */
    @RequestMapping("/topping.do")
    @ResponseBody
    public void topping(@RequestBody JSONObject data) {
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        String requestData = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue);
        try {
            String task_no = data.getString("task_no");
            String casing_model = data.getString("casing_model");
            String loading_time = data.getString("loading_time");
            SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            Date loadingTime = simpleDateFormat.parse(loading_time);
            Map<String, List<Map<String, Object>>> newMap = new LinkedHashMap<>();//置顶后需要插入到redis的总数据
            GlobalLock.queueLock.lock();
            boolean isDel = revokeForTop(data);
            if(!isDel){
                return;
            }
            Map<String, List<Map<String, Object>>> originalMap = (Map) redisService.get(key);//置顶前从redis中拿出的数据
            if (task_no.contains("无钢板") || task_no.contains("叠料钢板")) {
                List<Map<String, Object>> dataList = new ArrayList<>();
                Map<String, Object> dataMap = data;
                dataList.add(dataMap);
                String keyName = UUIDGenerator.getUUID()+"_"+task_no;
                newMap.put(keyName, dataList);
                for (Map.Entry<String, List<Map<String, Object>>> entry : originalMap.entrySet()) {
                    newMap.put(entry.getKey(), entry.getValue());
                }
                String taskNoName = null;
                if (task_no.contains("无钢板")) {
                    taskNoName = "无钢板";
                    casing_model = "无钢板";
                } else {
                    taskNoName = "叠料钢板";
                    casing_model = "叠料钢板";
                }
                redisService.set(key, newMap);

                SynxLoadPlates synxLoadPlates = new SynxLoadPlates();
                synxLoadPlates.setId(keyName);
                synxLoadPlates.setTask_no(task_no);
                synxLoadPlates.setCasing_model(casing_model);
                synxLoadPlates.setStation_no("ARACK");
                synxLoadPlates.setStart_time(loadingTime);
                synxLoadPlatesService.save(synxLoadPlates);

                keyFieldsMap.put("TASK_NO", taskNoName);
                keyFieldsMap.put("CASING_MODEL", casing_model);
                keyFieldsMap.put("MODULE", "下发任务");
                log.info(logService.formatMap("人工点击【置顶】按钮", "ARACK", requestData, keyFieldsMap));
                return;
            }
            if (originalMap == null) {
                originalMap = new HashMap<String, List<Map<String, Object>>>();
            }
            ArrayList<Map<String, Object>> mapArrayList = new ArrayList<>();//List值
            Map<String, Object> hashMap = new HashMap<>();//List中的Map
            hashMap.put("task_no", task_no);
            hashMap.put("casing_model", casing_model);
            hashMap.put("loading_time", loading_time);
            mapArrayList.add(hashMap);
            newMap.put(task_no, mapArrayList);
            for (Map.Entry<String, List<Map<String, Object>>> entry : originalMap.entrySet()) {
                newMap.put(entry.getKey(), entry.getValue());
            }
            redisService.set(key, newMap);
            SynxLoadPlates synxLoadPlates = new SynxLoadPlates();
            synxLoadPlates.setId(task_no);
            synxLoadPlates.setTask_no(task_no);
            synxLoadPlates.setCasing_model(casing_model);
            synxLoadPlates.setStation_no("ARACK");
            synxLoadPlates.setStart_time(loadingTime);
            synxLoadPlatesService.save(synxLoadPlates);

            keyFieldsMap.put("TASK_NO", task_no);
            keyFieldsMap.put("CASING_MODEL", casing_model);
            keyFieldsMap.put("MODULE", "下发任务");
            log.info(logService.formatMap("人工点击【置顶】按钮", "ARACK", requestData, keyFieldsMap));
            return;
        } catch (Exception e) {
            keyFieldsMap.put("ERROR", e.getMessage());
            log.error(logService.formatMap("人工点击【置顶】按钮失败", "ARACK", requestData, keyFieldsMap));
        }finally {
            GlobalLock.queueLock.unlock();
        }

    }

    /**
     * 调用【分拣系统发送钢板上料已完成】接口
     * @param type
     */
    public void finished(String type,String casing_model) {
        HashMap<String, Object> keyFieldsMap = new HashMap<>();
        //调用【分拣系统发送钢板上料已完成】接口
        //a.	声明map对象并赋值。
        HashMap<String, Object> map = new HashMap<>();
        String production_line = SysConfig.getString("production_line");
        //	当配置文件中的产线为“A”，则key为“area_A_1_8_locked_STZ1110”，值为true。
        String data = null;
        if (production_line.equals("A")) {
            map.put("area_A_1_8_locked_STZ1110", true);
            keyFieldsMap.put("点位值",JSON.toJSONString(map));
            data = JSON.toJSONString(map);
        } else {
            //	当配置文件中的产线不为“A”，则key为“area_B_1_8_locked_STZ2107”，值为true。
            map.put("area_B_1_8_locked_STZ2107", true);
            keyFieldsMap.put("点位值",JSON.toJSONString(map));
            data = JSON.toJSONString(map);
        }
        Boolean result = UtgardToKepserver.writeOPCServer(map);
        keyFieldsMap.put("TASK_NO",type);
        keyFieldsMap.put("CASING_MODEL",casing_model);
        if (result){
            log.info(logService.formatMap("【转换】向PLC系统发送【分拣系统发送钢板上料已完成】接收成功","ARACK",data,keyFieldsMap));
        }else {
            log.error(logService.formatMap("【转换】向PLC系统发送【分拣系统发送钢板上料已完成】处理异常","ARACK",data,keyFieldsMap));
        }
        return;

    }

    /**
     * 2.4.	一键设置托盘规则----查询
     */
    @RequestMapping("/queryMes.do")
    @ResponseBody
    public JSONObject oneKeySetPalletStrategy() {
        HashMap<String, Object> keyFieldsMap = new HashMap<>();
        JSONObject jsonResult = new JSONObject();//结果集
        //(2)	声明“三级工位列表”变量。
        List<Station> station3List = new ArrayList<>();
        String pallet_strategy = null;
        //(3)	获取“机器人码盘工位三级工位”字符串：
        String productionLine = SysConfig.getString("production_line");
        //①　如果产线为“A”，
        //首先根据二级工位编号“A711”调用“BaseService”类“getStation3sByParentId”方法，获取“机器人中小件码盘1三级工位列表”。
        // 将该列表中除去最后一个三级工位都添加到“三级工位列表”变量。
        //其次根据二级工位编号“A721”调用“BaseService”类“getStation3sByParentId”方法，
        // 获取“机器人中小件码盘2三级工位列表”。将该列表中除去最后一个三级工位都添加到“三级工位列表”变量。
        //②　如果产线为“B”，根据二级工位编号“A711”调用“BaseService”类“getStation3sByParentId”方法，获取三级工位列表。将该列表中除去最后一个三级工位都添加到“三级工位列表”变量。
        if ("A".equals(productionLine)) {
            List<Station> stationList1 = stationService.getStation3sByParentId("A711");//机器人中小件码盘1三级工位列表
            if (stationList1.size() > 0){
                stationList1.remove(stationList1.size() - 1);
            }
            station3List.addAll(stationList1);
            List<Station> stationList2 = stationService.getStation3sByParentId("A721");//机器人中小件码盘2三级工位列表
            if (stationList2.size() > 0){
                stationList2.remove(stationList2.size() - 1);
            }
            station3List.addAll(stationList2);
        } else if ("B".equals(productionLine)) {
            List<Station> stationList1 = stationService.getStation3sByParentId("A711");
            if (stationList1.size() > 0){
                stationList1.remove(stationList1.size() - 1);
            }
            station3List.addAll(stationList1);
        }
        //(4)	获取当前非混码机器人的码盘策略。从“三级工位列表”中获取第一个三级工位编号，通过“工位托盘关系表”和“托盘位置配置表”联表查询，获取“码盘策略”
        if (station3List.size() > 0) {
            Station station = station3List.get(0);
            String stationNo = station.getStationNo();
            pallet_strategy = stationPalletRelationService.queryStrategyByStationNo(stationNo);
            if (pallet_strategy == null){
                log.debug(logService.formatMap("当前非混码机器人的码盘策略不存在","XTJK",null,keyFieldsMap));
            }
            jsonResult.put("pallet_strategy",pallet_strategy);
        }else {
            log.debug(logService.formatMap("三级工位列表为空","XTJK",null,keyFieldsMap));
        }
        jsonResult.put("station3List",station3List);
        String palletStrategy = dictionaryService.replace("pallet_strategy", pallet_strategy);
        jsonResult.put("pallet_strategy",palletStrategy);//当前策略名称
        jsonResult.put("pallet_strategy_code",pallet_strategy);//当前策略值
        return jsonResult;
    }
    /**
     * 2.4.	一键设置托盘规则 --- 确认更换按钮
     */
    @RequestMapping("/confirmReplacement.do")
    @ResponseBody
    public JSONObject queryStrategy(@RequestBody JSONObject jsonObject){
        Map<String, Object> keyFieldsMap = new HashMap<>();
        JSONArray station3List = jsonObject.getJSONArray("station3List");

        Integer palletStrategy = jsonObject.getInteger("pallet_strategy");
        Integer palletStrategyOld = jsonObject.getInteger("pallet_strategy_old");
        String palletStrategyNewStr = dictionaryService.replace("pallet_strategy", StringUtils.getStringValue(palletStrategy));//更换后
        String palletStrategyOldStr = dictionaryService.replace("pallet_strategy", StringUtils.getStringValue(palletStrategyOld));//更换前
        List<Map<String, Object>> palletPositionList = new ArrayList<>();
        JSONObject jsonResult = new JSONObject();
        //①　获取“托盘位置对于托盘信息”列表。根据“三级工位列表”，通过“工位托盘关系表”和“托盘位置配置表”左连接联表查询获取“托盘位置对于托盘信息”列表。
        for (Object station3 : station3List) {
            Station station = JSONObject.parseObject(JSON.toJSONString(station3), Station.class);
            String stationNo = station.getStationNo();
            List<Map<String, Object>> mapList = stationPalletRelationService.queryPalletMes(stationNo);
            palletPositionList.addAll(mapList);
        }
        //②　验证三级工位下的所有托盘是否都可以更换码盘策略，遍历“托盘位置对于托盘信息”列表，对每一个托盘位置都执行以下操作：
        //如果更新前的打码策略和更新后的打码策略，则提示“打码策略相同，无需更改”。--->交由前端处理
        //如果“托盘状态”为“已启用”，并且“（就绪）状态”为“已就绪”并且“预码放数量”大于0，则跳出循环，提示“存在有工件的托盘，请先拉走非空托盘，在进行尝试”。
        for (Map<String, Object> map : palletPositionList) {
            Integer pallet_state = StringUtils.getIntegerValue(map.get("pallet_state"));
            String pallet_position_no = StringUtils.getStringValue(map.get("pallet_position_no"));
            PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", pallet_position_no);
            if (palletBasic != null){
                Integer status = palletBasic.getStatus();
                Integer preQty = palletBasic.getPre_qty();
                if (status ==1 && preQty > 0){
                    jsonResult.put("code",0);//0失败
                    jsonResult.put("mes","存在有工件的托盘，请先拉走非空托盘，在进行尝试。");
                    return jsonResult;
                }else {
                    palletBasic.setPallet_strategy(palletStrategy);
                    palletBasicService.save(palletBasic);
                }
            }
            //③　如果上一步验证通过，则修改“托盘位置配置表”中“码盘策略”为新设置的码盘策略。
            palletPositionService.updatePalletStrategy(pallet_position_no,palletStrategy);
            jsonResult.put("code",1);//1成功
        }
        if (jsonResult.getInteger("code") == 1){
            String msg = "人工批量更换机器人码盘策略，更换前【"+palletStrategyOldStr+"】，更换后【"+palletStrategyNewStr+"】";
            log.info(logService.formatMap(msg,"XTJK",null,keyFieldsMap));
        }
        return jsonResult;
    }

    /**
     *  上料钢板数统计
     */
    @RequestMapping("/loadPlatesStatistics.do")
    @ResponseBody
    public String loadPlatesStatistics(@RequestBody QueryCondition condition){
        List<Map<String,Object>> loadPlatesList = synxLoadPlatesService.getByCondition(condition);
        return JSONUtil.getJson(loadPlatesList);
    }

    /**
     *  上料钢板数统计导出表格
     */
    @RequestMapping("/export.do")
    @ResponseBody
    public void export(@RequestBody QueryCondition condition, HttpServletResponse response){
        synxLoadPlatesService.export(condition,response);
    }

}
