package com.tjpd.extension.synxfj;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.drawing.casing.domain.Casings;
import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.plc.kepserverConnector.UtgardToKepserver;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.ccs.startSortTask.controller.StartSortTaskController;
import com.tjpd.support.util.RedisUtil;
import com.tjpd.system.GlobalLock;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.*;

/**
 * @author hanyubao
 */
@Service
public class SteelPlatesFeedingService {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(SteelPlatesFeedingService.class);
    private final LogService logService = new LogService();

    @Autowired
    private RedisService redisService;
    @Autowired
    private StationService stationService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private StartSortTaskController startSortTaskController;
    @Autowired
    private SynxfjPalletReadyService  synxfjPalletReadyService;
    @Autowired
    private SteelPlateFeedingSYNXFJController steelPlateFeedingSYNXFJController;
    @Autowired
    private RedisUtil redisUtil;
    @Autowired
    private CasingService casingService;

    public JSONObject agvPalletReady(String pallet_position){
        //（2）处理业务逻辑：
        //调用“rfidPalletReady”方法并返回。入参为托盘编号。
        JSONObject jsonObject = new JSONObject();
        //TODO
        jsonObject = synxfjPalletReadyService.rfidPalletReady(pallet_position, null);
        return jsonObject;
    }

    /**
     * 接收钢板就位
     * @param parameters
     * @return
     */
    public boolean steelReady(Map parameters){
        String redis_loadedTaskQueue1 = Global.redis_loadedTaskQueue1;
        String redis_loadedTaskQueue2 = Global.redis_loadedTaskQueue2;
        String redis_loadedTaskQueue3 = Global.redis_loadedTaskQueue3;
        String key = null;
        HashMap<String, Object> keyFieldsMap = new HashMap<>();
        //1)	获取key。从入参parameters中获取key值。
        for (Object obj : parameters.keySet()) {
            if (obj!=null){
                key= obj.toString();
            }
        }
        //area_A_1_8_locked_STZ1110
        //2)	获取产线。从key中截取产线。
        String line = key.substring(key.indexOf("_") + 1, key.indexOf("_") + 2);//产线
        //3)	获取停靠位。从key中截取停靠位。
        String station2 = "";
        int length = key.split("_").length - 1;//下划线个数
        if (line.equals("A")){//A线下划线只有5个
            station2 = key.substring(key.lastIndexOf("_" )+ 1);
        }else {//B线下划线有5或6个
            if (length == 6){//6个则为这种形式：area_B_1_1_isReady_STZ2104_01
                int firstInterception = key.lastIndexOf("_", key.lastIndexOf("_") - 1);
                if (firstInterception != -1) {
                    station2 = key.substring(firstInterception + 1);
                } else {
                    station2 = "";
                }
            }else {//其余情况只有5个  如area_B_1_1_isReady_STZ2105
                station2 = key.substring(key.lastIndexOf("_" )+ 1);
            }
        }
        Station station = stationService.getStationByNo(station2);
        String logStationNo = "XTJK";
        if (station != null){
            logStationNo = station.getParentId();//1级工位
        }
        log.debug(logService.formatMap("【转换】从PLC系统接收【接收钢板就位】信号",logStationNo,JSON.toJSONString(parameters),keyFieldsMap));


        //4)	声明报文对象。IicpRequestBody data = new IicpRequestBody ()。
        IicpRequestBody data = new IicpRequestBody();
        //5)	给data添加“key”为“request_code”，值为UUID。
        data.setRequest_code(UUIDGenerator.getUUID());
        //6)	给data添加“key”为“request_name”，值为“钢板就位”。
        data.setRequest_name("钢板就位");
        //7)	给data添加“key”为“request_time”，值为当前系统时间。
        Date date = new Date();
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        String time = simpleDateFormat.format(date);
        data.setRequest_time(time);
        keyFieldsMap.put("STATION_NO2",station2);
        String point = null;
        String requestData = null;
        try{
            Tasks receiveTask = receiveTaskService.findByField("station_no", station2);
            if (receiveTask != null){
                int task_status = receiveTask.getTask_status();
                if (task_status == 1){
                    log.error(logService.formatMap("【转换】从PLC系统接收【接收钢板就位】存在正在执行中的任务",logStationNo,JSON.toJSONString(parameters),keyFieldsMap));
                    return false;
                }
            }
            GlobalLock.queueLock.lock();

            Map<String, List<Map<String, Object>>> originalMap1 = (Map) redisService.get(redis_loadedTaskQueue1);
            if (originalMap1 == null) {
                originalMap1 = new LinkedHashMap<String, List<Map<String, Object>>>();
            }
            Map<String, List<Map<String, Object>>> originalMap2 = (Map) redisService.get(redis_loadedTaskQueue2);
            if (originalMap2 == null) {
                originalMap2 = new LinkedHashMap<String, List<Map<String, Object>>>();
            }
            Map<String, List<Map<String, Object>>> originalMap3 = (Map) redisService.get(redis_loadedTaskQueue3);
            if (originalMap3 == null) {
                originalMap3 = new LinkedHashMap<String, List<Map<String, Object>>>();
            }
            Map<String,Object> logMap = new HashMap<>();
            logMap.put("originalMap1",originalMap1);
            logMap.put("originalMap2",originalMap2);
            logMap.put("originalMap3",originalMap3);
            log.debug(logService.formatMap("【转换】【接收钢板就位】上料缓存数据【修改队列前】", logStationNo, JSON.toJSONString(logMap, SerializerFeature.WriteMapNullValue), keyFieldsMap));

            //8)	如果工位为“STZ1104”和“STZ2104_01”时,为分拣工位第一次停靠，
            // 从redis中获取“iicpWeb:synxfj:loadedTaskQueue1”队列中的第一条任务编号和套料图型号。
            if (station2.equals("STZ1104") || station2.equals("STZ2104_01")){

                Object o = redisService.get(redis_loadedTaskQueue1);
                if (o == null){
                    log.warn(logService.formatMap("【转换】从PLC系统接收【接收钢板就位】无钢板",logStationNo,JSON.toJSONString(parameters),keyFieldsMap));
//                    steelPlateFeedingSYNXFJController.finished("无钢板","无钢板");
                    //①　声明map对象并赋值。key为“area_{产线}_1_1_isFinished_{工位编号}”，值为true。
                    HashMap<String, Object> map = new HashMap<>();
                    point ="area_"+line+"_1_1_isFinished_"+station2;
                    map.put(point,true);
                    requestData=JSON.toJSONString(map);
                    //②调用工具类的UtgardToKepserver.writeOPCServer（map），发送完成信号。
                    Boolean aBoolean = UtgardToKepserver.writeOPCServer(map);
                    keyFieldsMap.put("点位值",JSON.toJSONString(map));//
                    if (aBoolean){
                        log.info(logService.formatMap("【转换】向PLC系统发送【发送分拣工位分拣完成】发送成功",logStationNo, requestData,keyFieldsMap));
                    }else {
                        log.error(logService.formatMap("【转换】向PLC系统发送【发送分拣工位分拣完成】发送失败",logStationNo, requestData,keyFieldsMap));
                    }
                    return true;
                }

                Map<String, List<Map<String, Object>>> mapList = (Map<String, List<Map<String, Object>>>) o;
                if (mapList.isEmpty()){
                    log.warn(logService.formatMap("【转换】从PLC系统接收【接收钢板就位】无钢板",logStationNo,JSON.toJSONString(parameters),keyFieldsMap));
                    //①　声明map对象并赋值。key为“area_{产线}_1_1_isFinished_{工位编号}”，值为true。
                    HashMap<String, Object> map = new HashMap<>();
                    point ="area_"+line+"_1_1_isFinished_"+station2;
                    map.put(point,true);
                    requestData=JSON.toJSONString(map);
                    //②调用工具类的UtgardToKepserver.writeOPCServer（map），发送完成信号。
                    Boolean aBoolean = UtgardToKepserver.writeOPCServer(map);
                    keyFieldsMap.put("点位值",JSON.toJSONString(map));//
                    if (aBoolean){
                        log.info(logService.formatMap("【转换】向PLC系统发送【发送分拣工位分拣完成】发送成功",logStationNo, requestData,keyFieldsMap));
                    }else {
                        log.error(logService.formatMap("【转换】向PLC系统发送【发送分拣工位分拣完成】发送失败",logStationNo, requestData,keyFieldsMap));
                    }
                    return true;
                }
                log.debug(logService.formatMap("【转换】从PLC系统接收【接收钢板就位】获取到就位钢板信息",logStationNo,JSON.toJSONString(parameters)+JSON.toJSONString(mapList),keyFieldsMap));

                String mapKey = null;//key
                String task_no = null;
                String casing_model = null;
                String loadingTime = null;//上料时间
                for (Map.Entry<String, List<Map<String, Object>>> entry : mapList.entrySet()) {
                    List<Map<String, Object>> value = entry.getValue();
                    Map<String, Object> map = value.get(0);
                    mapKey = entry.getKey();
                    task_no = map.get("task_no").toString();//任务编号
                    casing_model = map.get("casing_model").toString();//套料图型号
                    loadingTime = map.get("loading_time").toString();
                    break;
                }

                //String task_no = mapList.get(0).get("task_no").toString();//任务编号
                List<Tasks> tasksList = receiveTaskService.findListByField("task_no", task_no);
                if (tasksList.size()>1){
                    StringBuilder stringBuilder = new StringBuilder();
                    for (Tasks task : tasksList) {
                        stringBuilder.append(task.getTask_no()+",");
                    }
                    String substring = stringBuilder.substring(0, stringBuilder.length() - 1);
                    String newStr = "("+substring+")";
                    keyFieldsMap.put("TASK_NO",newStr);
                }else {
                    keyFieldsMap.put("TASK_NO",task_no);
                }
                //String casing_model = mapList.get(0).get("casing_model").toString();//套料图型号
                keyFieldsMap.put("CASING_MODEL",casing_model);



                //如果获取的任务编号为“无钢板”或“叠料钢板”，则给PLC发送分拣完成信号并处理队列数据。
                if (task_no.contains("无钢板") || task_no.contains("叠料钢板")){
                    //①　声明map对象并赋值。key为“area_{产线}_1_1_isFinished_{工位编号}”，值为true。
                    HashMap<String, Object> map = new HashMap<>();
                    point ="area_"+line+"_1_1_isFinished_"+station2;
                    map.put(point,true);
                    requestData=JSON.toJSONString(map);
                    //②调用工具类的UtgardToKepserver.writeOPCServer（map），发送完成信号。
                    UtgardToKepserver.writeOPCServer(map);
                    //③　将“无钢板”或“叠料钢板”添加到key为“iicpWeb:synxfj:loadedTaskQueue2”的redis缓存中。
                    // 存储到redis的任务编号为“无钢板”或“叠料钢板”，套料图型号为“无钢板”或“叠料钢板”，上料时间为当前系统时间。
                    String name = null;
                    if (task_no.contains("无钢板")){
                        name="无钢板";
                    }else {
                        name="叠料钢板";
                    }
                    //List<Map<String, Object>> redisMapList = RedisUtil.redisMapList(name, casing_model, time);
                    //LinkedHashMap<String, Object> redisMap = new LinkedHashMap<>();
                    //redisMap.put(UUIDGenerator.getUUID()+"_"+task_no,redisMapList);
                    List<Map<String, Object>> redisValue = RedisUtil.redisMapList(name, casing_model, loadingTime);//实际该list中只有一个map
                    LinkedHashMap<String, Object> hashMap = (LinkedHashMap<String, Object>) redisService.get(redis_loadedTaskQueue2);
                    if (hashMap == null){
                        hashMap = new LinkedHashMap<>();
                    }
                    hashMap.put(mapKey,redisValue);
                    redisService.set(redis_loadedTaskQueue2,hashMap);
                    //④　将当前的“无钢板”或“叠料钢板”数据，从redis中移除key为“iicpWeb:synxfj:loadedTaskQueue1”。
                    JSONObject jsonObject = JSON.parseObject(JSON.toJSONString(redisValue.get(0)));
                    redisUtil.revoke(jsonObject,redis_loadedTaskQueue1);
                    //redisService.del(redis_loadedTaskQueue1);
                    //⑤　记录正常的分拣完成信号日志。结束处理。
                    keyFieldsMap.put("点位值",JSON.toJSONString(parameters));//【接收钢板就位】接收成功  点位值
                    log.info(logService.formatMap("【转换】从PLC系统接收【接收钢板就位】接收成功",logStationNo, JSON.toJSONString(parameters),keyFieldsMap));
                    //复位
                    keyFieldsMap.put("点位值",JSON.toJSONString(map));////【发送分拣工位分拣完成】发送成功  点位值
                    map.put(key,false);
                    Boolean aBoolean = UtgardToKepserver.writeOPCServer(map);
                    keyFieldsMap.put("点位值",JSON.toJSONString(map));//
                    if (aBoolean){
                        log.info(logService.formatMap("【转换】向PLC系统发送【发送分拣工位分拣完成】发送成功",logStationNo, requestData,keyFieldsMap));
                    }else {
                        log.error(logService.formatMap("【转换】向PLC系统发送【发送分拣工位分拣完成】发送失败",logStationNo, requestData,keyFieldsMap));
                    }
                    return true;
                }else {
                    // 如果钢板的长度小于 6000，长度大于 11000，或者钢板的宽度小于 800，宽度大于 2400，则不自动分拣。
                    Casings casings = casingService.findByID(casing_model);
                    double steelLength = casings.getSteel_length();
                    double steelWidth = casings.getSteel_width();
                    if (steelLength<6000 || steelLength>11000 || steelWidth<800 || steelWidth>2400){
                        log.warn(logService.formatMap("【转换】从PLC系统接收【接收钢板就位】钢板的长度小于 6000，长度大于 11000，或者钢板的宽度小于 800，宽度大于 2400，不自动分拣",logStationNo,JSON.toJSONString(parameters),keyFieldsMap));
                        //①　声明map对象并赋值。key为“area_{产线}_1_1_isFinished_{工位编号}”，值为true。
                        HashMap<String, Object> map = new HashMap<>();
                        point ="area_"+line+"_1_1_isFinished_"+station2;
                        map.put(point,true);
                        requestData=JSON.toJSONString(map);
                        //②调用工具类的UtgardToKepserver.writeOPCServer（map），发送完成信号。
                        UtgardToKepserver.writeOPCServer(map);
                        //③　将“无钢板”或“叠料钢板”添加到key为“iicpWeb:synxfj:loadedTaskQueue2”的redis缓存中。
                        // 存储到redis的任务编号为“无钢板”或“叠料钢板”，套料图型号为“无钢板”或“叠料钢板”，上料时间为当前系统时间。
                        String name="无钢板";


                        //List<Map<String, Object>> redisMapList = RedisUtil.redisMapList(name, casing_model, time);
                        //LinkedHashMap<String, Object> redisMap = new LinkedHashMap<>();
                        //redisMap.put(UUIDGenerator.getUUID()+"_"+task_no,redisMapList);
                        List<Map<String, Object>> redisValue = RedisUtil.redisMapList(name, name, loadingTime);//实际该list中只有一个map
                        LinkedHashMap<String, Object> hashMap = (LinkedHashMap<String, Object>) redisService.get(redis_loadedTaskQueue2);
                        if (hashMap == null){
                            hashMap = new LinkedHashMap<>();
                        }
                        String keyName = UUIDGenerator.getUUID() + "_无钢板";
                        hashMap.put(keyName,redisValue);
                        redisService.set(redis_loadedTaskQueue2,hashMap);
                        //④　将当前的“无钢板”或“叠料钢板”数据，从redis中移除key为“iicpWeb:synxfj:loadedTaskQueue1”。
//                        JSONObject jsonObject = JSON.parseObject(JSON.toJSONString(redisValue.get(0)));
                        redisUtil.revokeNew(task_no,redis_loadedTaskQueue1);
                        //redisService.del(redis_loadedTaskQueue1);
                        //⑤　记录正常的分拣完成信号日志。结束处理。
                        keyFieldsMap.put("点位值",JSON.toJSONString(parameters));//【接收钢板就位】接收成功  点位值
                        log.info(logService.formatMap("【转换】从PLC系统接收【接收钢板就位】接收成功",logStationNo, JSON.toJSONString(parameters),keyFieldsMap));
                        //复位
                        keyFieldsMap.put("点位值",JSON.toJSONString(map));////【发送分拣工位分拣完成】发送成功  点位值
                        map.put(key,false);
                        Boolean aBoolean = UtgardToKepserver.writeOPCServer(map);
                        keyFieldsMap.put("点位值",JSON.toJSONString(map));//
                        if (aBoolean){
                            log.info(logService.formatMap("【转换】向PLC系统发送【发送分拣工位分拣完成】发送成功",logStationNo, requestData,keyFieldsMap));
                        }else {
                            log.error(logService.formatMap("【转换】向PLC系统发送【发送分拣工位分拣完成】发送失败",logStationNo, requestData,keyFieldsMap));
                        }
                        return true;
                    }
                    Station stationByNo = casingService.getStationByNo(station2);
                    int status = stationByNo.getStatus();
                    if (status==0){
                        log.warn(logService.formatMap("【转换】从PLC系统接收【接收钢板就位】当前工位已禁用,流到下一个工位分拣",logStationNo,JSON.toJSONString(parameters),keyFieldsMap));
//                    steelPlateFeedingSYNXFJController.finished("无钢板","无钢板");
                        //①　声明map对象并赋值。key为“area_{产线}_1_1_isFinished_{工位编号}”，值为true。
                        HashMap<String, Object> map = new HashMap<>();
                        point ="area_"+line+"_1_1_isFinished_"+station2;
                        map.put(point,true);
                        requestData=JSON.toJSONString(map);
                        //②调用工具类的UtgardToKepserver.writeOPCServer（map），发送完成信号。
                        Boolean aBoolean = UtgardToKepserver.writeOPCServer(map);
                        keyFieldsMap.put("点位值",JSON.toJSONString(map));//
                        if (aBoolean){
                            log.info(logService.formatMap("【转换】向PLC系统发送【发送分拣工位分拣完成】发送成功",logStationNo, requestData,keyFieldsMap));
                        }else {
                            log.error(logService.formatMap("【转换】向PLC系统发送【发送分拣工位分拣完成】发送失败",logStationNo, requestData,keyFieldsMap));
                        }

                        List<Map<String, Object>> redisValue = RedisUtil.redisMapList(task_no, casing_model, loadingTime);//实际该list中只有一个map
                        LinkedHashMap<String, Object> hashMap = (LinkedHashMap<String, Object>) redisService.get(redis_loadedTaskQueue2);
                        if (hashMap == null){
                            hashMap = new LinkedHashMap<>();
                        }
//                        String keyName = UUIDGenerator.getUUID() + "_无钢板";
                        hashMap.put(task_no,redisValue);
                        redisService.set(redis_loadedTaskQueue2,hashMap);
                        //④　将当前的“无钢板”或“叠料钢板”数据，从redis中移除key为“iicpWeb:synxfj:loadedTaskQueue1”。
//                        JSONObject jsonObject = JSON.parseObject(JSON.toJSONString(redisValue.get(0)));
                        redisUtil.revokeNew(task_no,redis_loadedTaskQueue1);

                        return true;
                    }
                    //如果获取的任务编号不为为“无钢板”和“叠料钢板”，执行以下逻辑：
                    //①　获取任务数据。根据任务编号从“生产任务表”获取任务数据。
//                    Tasks tasks = receiveTaskService.findByField("task_no", task_no);
                    //②　组织报文。JSONObject obj = new JSONObject()。
                    JSONObject obj = new JSONObject();
                    //③　obj添加key为“task_no”，值为上面获取的任务编号。
                    obj.put("task_no",task_no);
                    //④　obj添加key为“casing_model”，值为上面获取的套料图型号。
                    obj.put("casing_model",casing_model);
                    //⑤　obj添加key为“station_no”，值为入参停靠位。
                    obj.put("station_no",station2);
                    //⑥　给data添加“key”为“request_data”，值为“任务对象（obj）”。
                    data.setRequest_data(obj);
                    //⑦　调用核心“接收钢板就位（StartSortTaskController）”。
                    keyFieldsMap.put("点位值",JSON.toJSONString(parameters));
                    startSortTaskController.startSortTask(data);
                    log.info(logService.formatMap("【转换】从PLC系统接收【接收钢板就位】接收成功",logStationNo, JSON.toJSONString(data),keyFieldsMap));
                }
            }
            //9)	如果工位为“STZ1105”、“STZ2104_02”时，为分拣工位第二次停靠，从redis中获取“iicpWeb:synxfj:loadedTaskQueue2”队列中的第一条任务编号和套料图型号。
            if (station2.equals("STZ1105") || station2.equals("STZ2104_02")){//STZ2104_02
                Object o = redisService.get(redis_loadedTaskQueue2);
//                Map<String, List<Map<String, Object>>> mapList = (Map<String, List<Map<String, Object>>>) o;
//                if (mapList.size()<0){
//                    log.error(logService.formatMap("【转换】从PLC系统接收【接收钢板就位】处理异常",logStationNo,JSON.toJSONString(parameters),keyFieldsMap));
//                    return false;
//                }
                Map<String, List<Map<String, Object>>> mapList = (Map<String, List<Map<String, Object>>>) o;
                if (o == null){
                    log.warn(logService.formatMap("【转换】从PLC系统接收【接收钢板就位】无钢板",logStationNo,JSON.toJSONString(parameters),keyFieldsMap));
                    //①　声明map对象并赋值。key为“area_{产线}_1_1_isFinished_{工位编号}”，值为true。
                    HashMap<String, Object> map = new HashMap<>();
                    point ="area_"+line+"_1_1_isFinished_"+station2;
                    map.put(point,true);
                    requestData=JSON.toJSONString(map);
                    //②调用工具类的UtgardToKepserver.writeOPCServer（map），发送完成信号。
                    Boolean aBoolean = UtgardToKepserver.writeOPCServer(map);
                    keyFieldsMap.put("点位值",JSON.toJSONString(map));//
                    if (aBoolean){
                        log.info(logService.formatMap("【转换】向PLC系统发送【发送分拣工位分拣完成】发送成功",logStationNo, requestData,keyFieldsMap));
                    }else {
                        log.error(logService.formatMap("【转换】向PLC系统发送【发送分拣工位分拣完成】发送失败",logStationNo, requestData,keyFieldsMap));
                    }
//                    steelPlateFeedingSYNXFJController.finished("无钢板","无钢板");
                    return true;
                }
                if (mapList.isEmpty()){
                    log.warn(logService.formatMap("【转换】从PLC系统接收【接收钢板就位】无钢板",logStationNo,JSON.toJSONString(parameters),keyFieldsMap));
                    //①　声明map对象并赋值。key为“area_{产线}_1_1_isFinished_{工位编号}”，值为true。
                    HashMap<String, Object> map = new HashMap<>();
                    point ="area_"+line+"_1_1_isFinished_"+station2;
                    map.put(point,true);
                    requestData=JSON.toJSONString(map);
                    //②调用工具类的UtgardToKepserver.writeOPCServer（map），发送完成信号。
                    Boolean aBoolean = UtgardToKepserver.writeOPCServer(map);
                    keyFieldsMap.put("点位值",JSON.toJSONString(map));//
                    if (aBoolean){
                        log.info(logService.formatMap("【转换】向PLC系统发送【发送分拣工位分拣完成】发送成功",logStationNo, requestData,keyFieldsMap));
                    }else {
                        log.error(logService.formatMap("【转换】向PLC系统发送【发送分拣工位分拣完成】发送失败",logStationNo, requestData,keyFieldsMap));
                    }
//                    steelPlateFeedingSYNXFJController.finished("无钢板","无钢板");
                    return true;
                }
                log.debug(logService.formatMap("【转换】从PLC系统接收【接收钢板就位】获取到就位钢板信息",logStationNo,JSON.toJSONString(parameters)+JSON.toJSONString(mapList),keyFieldsMap));

                String mapKey = null;//key
                String task_no = null;
                String casing_model = null;
                String loadingTime = null;
                for (Map.Entry<String, List<Map<String, Object>>> entry : mapList.entrySet()) {
                    List<Map<String, Object>> value = entry.getValue();
                    Map<String, Object> map = value.get(0);
                    mapKey = entry.getKey();
                    task_no = map.get("task_no").toString();//任务编号
                    casing_model = map.get("casing_model").toString();//套料图型号
                    loadingTime = map.get("loading_time").toString();
                    break;
                }
                List<Tasks> tasksList = receiveTaskService.findListByField("task_no", task_no);
                if (tasksList.size()>1){
                    StringBuilder stringBuilder = new StringBuilder();
                    for (Tasks task : tasksList) {
                        stringBuilder.append(task.getTask_no()+",");
                    }
                    String substring = stringBuilder.substring(0, stringBuilder.length() - 1);
                    String newStr = "("+substring+")";
                    keyFieldsMap.put("TASK_NO",newStr);
                }else {
                    keyFieldsMap.put("TASK_NO",task_no);
                }
                keyFieldsMap.put("CASING_MODEL",casing_model);
                if (task_no.contains("无钢板") || task_no.contains("叠料钢板")){
                    //①　声明map对象并赋值。key为“area_{产线}_1_1_isFinished_{工位编号}”，值为true。
                    HashMap<String, Object> map = new HashMap<>();
                    point = "area_"+line+"_1_1_isFinished_"+station2;
                    map.put(point,true);
                    requestData=JSON.toJSONString(map);
                    //②调用工具类的UtgardToKepserver.writeOPCServer（map），发送完成信号。
                    UtgardToKepserver.writeOPCServer(map);
                    //③　将“无钢板”或“叠料钢板”添加到key为“iicpWeb:synxfj:loadedTaskQueue3”的redis缓存中。
                    // 存储到redis的任务编号为“无钢板”或“叠料钢板”，套料图型号为“无钢板”或“叠料钢板”，上料时间为当前系统时间。
                    String name = null;
                    if (task_no.contains("无钢板")){
                        name="无钢板";
                    }else {
                        name="叠料钢板";
                    }
                    //List<Map<String, Object>> redisMapList = RedisUtil.redisMapList(name, casing_model, time);
                    //LinkedHashMap<String, Object> redisMap = new LinkedHashMap<>();
                    //redisMap.put(UUIDGenerator.getUUID()+"_+task_no",redisMapList);
                    List<Map<String, Object>> redisValue = RedisUtil.redisMapList(name, casing_model, loadingTime);
                    LinkedHashMap<String, Object> hashMap = (LinkedHashMap<String, Object>) redisService.get(redis_loadedTaskQueue3);
                    if (hashMap == null){
                        hashMap = new LinkedHashMap<>();
                    }
                    hashMap.put(mapKey,redisValue);
                    redisService.set(redis_loadedTaskQueue3,hashMap);
                    //redisService.set(redis_loadedTaskQueue3,hashMap);
                    //④　将当前的“无钢板”或“叠料钢板”数据，从redis中移除key为“iicpWeb:synxfj:loadedTaskQueue2”。
                    JSONObject jsonObject = JSON.parseObject(JSON.toJSONString(redisValue.get(0)));
                    redisUtil.revoke(jsonObject,redis_loadedTaskQueue2);
                    //redisService.del(redis_loadedTaskQueue2);
                    //⑤　记录正常的分拣完成信号日志。结束处理。
                    keyFieldsMap.put("点位值",JSON.toJSONString(parameters));//【接收钢板就位】接收成功  点位值
                    log.info(logService.formatMap("【转换】从PLC系统接收【接收钢板就位】接收成功",logStationNo, JSON.toJSONString(parameters),keyFieldsMap));
                    keyFieldsMap.put("点位值",JSON.toJSONString(map));//【发送分拣工位分拣完成】发送成功  点位值
                    //复位
                    map.put(key,false);
                    Boolean aBoolean = UtgardToKepserver.writeOPCServer(map);
                    keyFieldsMap.put("点位值",JSON.toJSONString(map));//
                    if (aBoolean){
                        log.info(logService.formatMap("【转换】向PLC系统发送【发送分拣工位分拣完成】发送成功",logStationNo, requestData,keyFieldsMap));
                    }else {
                        log.error(logService.formatMap("【转换】向PLC系统发送【发送分拣工位分拣完成】发送失败",logStationNo, requestData,keyFieldsMap));
                    }
                    return true;
                }else {
                    Station stationByNo = casingService.getStationByNo(station2);
                    int status = stationByNo.getStatus();
                    if (status==0){
                        log.warn(logService.formatMap("【转换】从PLC系统接收【接收钢板就位】当前工位已禁用,流到下一个工位分拣",logStationNo,JSON.toJSONString(parameters),keyFieldsMap));
//                    steelPlateFeedingSYNXFJController.finished("无钢板","无钢板");
                        //①　声明map对象并赋值。key为“area_{产线}_1_1_isFinished_{工位编号}”，值为true。
                        HashMap<String, Object> map = new HashMap<>();
                        point ="area_"+line+"_1_1_isFinished_"+station2;
                        map.put(point,true);
                        requestData=JSON.toJSONString(map);
                        //②调用工具类的UtgardToKepserver.writeOPCServer（map），发送完成信号。
                        Boolean aBoolean = UtgardToKepserver.writeOPCServer(map);
                        keyFieldsMap.put("点位值",JSON.toJSONString(map));//
                        if (aBoolean){
                            log.info(logService.formatMap("【转换】向PLC系统发送【发送分拣工位分拣完成】发送成功",logStationNo, requestData,keyFieldsMap));
                        }else {
                            log.error(logService.formatMap("【转换】向PLC系统发送【发送分拣工位分拣完成】发送失败",logStationNo, requestData,keyFieldsMap));
                        }

                        List<Map<String, Object>> redisValue = RedisUtil.redisMapList(task_no, casing_model, loadingTime);//实际该list中只有一个map
                        LinkedHashMap<String, Object> hashMap = (LinkedHashMap<String, Object>) redisService.get(redis_loadedTaskQueue3);
                        if (hashMap == null){
                            hashMap = new LinkedHashMap<>();
                        }
//                        String keyName = UUIDGenerator.getUUID() + "_无钢板";
                        hashMap.put(task_no,redisValue);
                        redisService.set(redis_loadedTaskQueue3,hashMap);
                        //④　将当前的“无钢板”或“叠料钢板”数据，从redis中移除key为“iicpWeb:synxfj:loadedTaskQueue1”。
//                        JSONObject jsonObject = JSON.parseObject(JSON.toJSONString(redisValue.get(0)));
                        redisUtil.revokeNew(task_no,redis_loadedTaskQueue1);

                        return true;
                    }
                    //如果获取的任务编号不为为“无钢板”和“叠料钢板”，执行以下逻辑：
                    //②　组织报文。JSONObject obj = new JSONObject()。
                    JSONObject obj = new JSONObject();
                    //③　obj添加key为“task_no”，值为上面获取的任务编号。
                    obj.put("task_no",task_no);
                    //④　obj添加key为“casing_model”，值为上面获取的套料图型号。
                    obj.put("casing_model",casing_model);
                    //⑤　obj添加key为“station_no”，值为入参停靠位。
                    obj.put("station_no",station2);
                    //⑥　给data添加“key”为“request_data”，值为“任务对象（obj）”。
                    data.setRequest_data(obj);
                    //⑦　调用核心“接收钢板就位（StartSortTaskController）”。
                    startSortTaskController.startSortTask(data);
                    keyFieldsMap.put("点位值",JSON.toJSONString(parameters));
                    log.info(logService.formatMap("【转换】从PLC系统接收【接收钢板就位】接收成功",logStationNo, JSON.toJSONString(data),keyFieldsMap));
                }
            }
            //10)	如果工位为“STZ1106”和“STZ2105”时，为桁架分拣工位第一次停靠，从redis中获取“iicpWeb:synxfj:loadedTaskQueue3”队列中的第一条任务编号和套料图型号。
            if (station2.equals("STZ1106") || station2.equals("STZ2105")){
                Object o = redisService.get(redis_loadedTaskQueue3);
                Map<String, List<Map<String, Object>>> mapList = (Map<String, List<Map<String, Object>>>) o;
                if (o == null){
                    log.warn(logService.formatMap("【转换】从PLC系统接收【接收钢板就位】无钢板",logStationNo,JSON.toJSONString(parameters),keyFieldsMap));
                    //①　声明map对象并赋值。key为“area_{产线}_1_1_isFinished_{工位编号}”，值为true。
                    HashMap<String, Object> map = new HashMap<>();
                    point ="area_"+line+"_1_1_isFinished_"+station2;
                    map.put(point,true);
                    requestData=JSON.toJSONString(map);
                    //②调用工具类的UtgardToKepserver.writeOPCServer（map），发送完成信号。
                    Boolean aBoolean = UtgardToKepserver.writeOPCServer(map);
                    keyFieldsMap.put("点位值",JSON.toJSONString(map));//
                    if (aBoolean){
                        log.info(logService.formatMap("【转换】向PLC系统发送【发送分拣工位分拣完成】发送成功",logStationNo, requestData,keyFieldsMap));
                    }else {
                        log.error(logService.formatMap("【转换】向PLC系统发送【发送分拣工位分拣完成】发送失败",logStationNo, requestData,keyFieldsMap));
                    }
//                    steelPlateFeedingSYNXFJController.finished("无钢板","无钢板");
                    return true;
                }
                if (mapList.isEmpty()){
                    log.warn(logService.formatMap("【转换】从PLC系统接收【接收钢板就位】无钢板",logStationNo,JSON.toJSONString(parameters),keyFieldsMap));

                    //①　声明map对象并赋值。key为“area_{产线}_1_1_isFinished_{工位编号}”，值为true。
                    HashMap<String, Object> map = new HashMap<>();
                    point ="area_"+line+"_1_1_isFinished_"+station2;
                    map.put(point,true);
                    requestData=JSON.toJSONString(map);
                    //②调用工具类的UtgardToKepserver.writeOPCServer（map），发送完成信号。
                    Boolean aBoolean = UtgardToKepserver.writeOPCServer(map);
                    keyFieldsMap.put("点位值",JSON.toJSONString(map));//
                    if (aBoolean){
                        log.info(logService.formatMap("【转换】向PLC系统发送【发送分拣工位分拣完成】发送成功",logStationNo, requestData,keyFieldsMap));
                    }else {
                        log.error(logService.formatMap("【转换】向PLC系统发送【发送分拣工位分拣完成】发送失败",logStationNo, requestData,keyFieldsMap));
                    }
//                    steelPlateFeedingSYNXFJController.finished("无钢板","无钢板");
                    return true;
                }
                log.debug(logService.formatMap("【转换】从PLC系统接收【接收钢板就位】获取到就位钢板信息",logStationNo,JSON.toJSONString(parameters)+JSON.toJSONString(mapList),keyFieldsMap));

                String mapKey = null;//key
                String task_no = null;
                String casing_model = null;
                String loadingTime = null;
                for (Map.Entry<String, List<Map<String, Object>>> entry : mapList.entrySet()) {
                    List<Map<String, Object>> value = entry.getValue();
                    Map<String, Object> map = value.get(0);
                    mapKey = entry.getKey();
                    task_no = map.get("task_no").toString();//任务编号
                    casing_model = map.get("casing_model").toString();//套料图型号
                    loadingTime = map.get("loading_time").toString();
                    break;
                }
                List<Tasks> tasksList = receiveTaskService.findListByField("task_no", task_no);
                if (tasksList.size()>1){
                    StringBuilder stringBuilder = new StringBuilder();
                    for (Tasks task : tasksList) {
                        stringBuilder.append(task.getTask_no()+",");
                    }
                    String substring = stringBuilder.substring(0, stringBuilder.length() - 1);
                    String newStr = "("+substring+")";
                    keyFieldsMap.put("TASK_NO",newStr);
                }else {
                    keyFieldsMap.put("TASK_NO",task_no);
                }
                keyFieldsMap.put("CASING_MODEL",casing_model);
                if (task_no.contains("无钢板") || task_no.contains("叠料钢板")){
                    //①　声明map对象并赋值。key为“area_{产线}_1_1_isFinished_{工位编号}”，值为true。
                    HashMap<String, Object> map = new HashMap<>();
                    point = "area_"+line+"_1_1_isFinished_"+station2;
                    map.put(point,true);
                    requestData=JSON.toJSONString(map);
                    //②调用工具类的UtgardToKepserver.writeOPCServer（map），发送完成信号。
                    UtgardToKepserver.writeOPCServer(map);
                    String name = null;
                    if (task_no.contains("无钢板")){
                        name="无钢板";
                    }else {
                        name="叠料钢板";
                    }
                    //④　将当前的“无钢板”或“叠料钢板”数据，从redis中移除key为“iicpWeb:synxfj:loadedTaskQueue3”。
                    List<Map<String, Object>> redisValue = RedisUtil.redisMapList(name, casing_model, loadingTime);
                    LinkedHashMap<String, Object> hashMap = new LinkedHashMap<>();
                    hashMap.put(mapKey,redisValue);
                    JSONObject jsonObject = JSON.parseObject(JSON.toJSONString(redisValue.get(0)));
                    redisUtil.revoke(jsonObject,redis_loadedTaskQueue3);
                    //redisService.del(redis_loadedTaskQueue3);
                    //⑤　记录正常的分拣完成信号日志。结束处理。
                    keyFieldsMap.put("点位值",JSON.toJSONString(parameters));//【接收钢板就位】接收成功  点位值
                    log.info(logService.formatMap("【转换】从PLC系统接收【接收钢板就位】接收成功",logStationNo, JSON.toJSONString(parameters),keyFieldsMap));
                    keyFieldsMap.put("点位值",JSON.toJSONString(map));//【发送分拣工位分拣完成】发送成功  点位值
                    //复位
                    map.put(key,false);
                    Boolean aBoolean = UtgardToKepserver.writeOPCServer(map);
                    keyFieldsMap.put("点位值",JSON.toJSONString(map));//
                    if (aBoolean){
                        log.info(logService.formatMap("【转换】向PLC系统发送【发送分拣工位分拣完成】发送成功",logStationNo, requestData,keyFieldsMap));
                    }else {
                        log.error(logService.formatMap("【转换】向PLC系统发送【发送分拣工位分拣完成】发送失败",logStationNo, requestData,keyFieldsMap));
                    }
                    return true;
                }else {
                    //如果获取的任务编号不为为“无钢板”和“叠料钢板”，执行以下逻辑：
                    //②　组织报文。JSONObject obj = new JSONObject()。
                    JSONObject obj = new JSONObject();
                    //③　obj添加key为“task_no”，值为上面获取的任务编号。
                    obj.put("task_no",task_no);
                    //④　obj添加key为“casing_model”，值为上面获取的套料图型号。
                    obj.put("casing_model",casing_model);
                    //⑤　obj添加key为“station_no”，值为入参停靠位。
                    obj.put("station_no",station2);
                    //⑥　给data添加“key”为“request_data”，值为“任务对象（obj）”。
                    data.setRequest_data(obj);
                    //⑦　调用核心“接收钢板就位（StartSortTaskController）”。
                    startSortTaskController.startSortTask(data);
                    keyFieldsMap.put("点位值",JSON.toJSONString(parameters));
                    log.info(logService.formatMap("【转换】从PLC系统接收【接收钢板就位】接收成功",logStationNo, JSON.toJSONString(data),keyFieldsMap));
                }
            }
            return true;
        }catch (Exception e){
            e.printStackTrace();
            HashMap<String, Object> map = new HashMap<>();
            map.put(key,false);
            UtgardToKepserver.writeOPCServer(map);
            keyFieldsMap.put("ERROR", StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap("【转换】从PLC系统接收【接收钢板就位】处理异常",logStationNo, point,keyFieldsMap));
            return false;
        }finally {
            //11)	将PLC【分拣系统接收分拣工位开始分拣】接口复位。
            //①　声明map对象并赋值。key为第1）步中key，值为0。
            HashMap<String, Object> map = new HashMap<>();
            map.put(key,false);
            //②调用工具类的UtgardToKepserver.writeOPCServer（map），进行复位。
            Boolean aBoolean = UtgardToKepserver.writeOPCServer(map);

            Map<String, List<Map<String, Object>>> afterOriginalMap1 = (Map) redisService.get(redis_loadedTaskQueue1);
            if (afterOriginalMap1 == null) {
                afterOriginalMap1 = new LinkedHashMap<String, List<Map<String, Object>>>();
            }
            Map<String, List<Map<String, Object>>> afterOriginalMap2 = (Map) redisService.get(redis_loadedTaskQueue2);
            if (afterOriginalMap2 == null) {
                afterOriginalMap2 = new LinkedHashMap<String, List<Map<String, Object>>>();
            }
            Map<String, List<Map<String, Object>>> afterOriginalMap3 = (Map) redisService.get(redis_loadedTaskQueue3);
            if (afterOriginalMap3 == null) {
                afterOriginalMap3 = new LinkedHashMap<String, List<Map<String, Object>>>();
            }

            Map<String,Object> afterLogMap = new HashMap<>();
            afterLogMap.put("originalMap1",afterOriginalMap1);
            afterLogMap.put("originalMap2",afterOriginalMap2);
            afterLogMap.put("originalMap3",afterOriginalMap3);
            log.debug(logService.formatMap("【转换】【接收钢板就位】上料缓存数据【修改队列后】", logStationNo,  JSON.toJSONString(afterLogMap, SerializerFeature.WriteMapNullValue), keyFieldsMap));
            GlobalLock.queueLock.unlock();
        }
    }
}
