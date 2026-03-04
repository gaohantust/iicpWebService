package com.tjpd.sorting.common.extension;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.drawing.casing.domain.Casings;
import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.CommonMethod;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.exception.CustomHttpServletRequestWrapper;
import com.tjpd.platform.util.DateUtils;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.notifySteelArriveCacheStation.service.NotifySteelArriveCacheStationService;
import com.tjpd.sortingMatching.ccs.startSortTask.servive.StartSortTaskService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.servlet.ServletInputStream;
import javax.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.net.SocketTimeoutException;
import java.util.*;

import static com.tjpd.platform.util.PostUtil.sendPost;

@Service
public class JiaqiangfjSortingTransceiverService extends CommonMethod{
    protected final static Logger log = LoggerFactory.getLogger(JiaqiangfjSortingTransceiverService.class);
    private final StationService stationService;
    private final PalletPositionService palletPositionService;
    private final StartSortTaskService startSortTaskService;
    private final CasingService casingService;

    private LogService logService = new LogService();

    public JiaqiangfjSortingTransceiverService(StationService stationService, PalletPositionService palletPositionService, StartSortTaskService startSortTaskService, CasingService casingService) {
        super();
        this.stationService = stationService;
        this.palletPositionService = palletPositionService;
        this.startSortTaskService = startSortTaskService;
        this.casingService = casingService;
    }

    /**
     * 4.1.1.将嘉强中控请求报文转为标准请求报文
     * 方法名称：ccsToSortingRequestData
     * 输入参数：
     * String dataInterfaceNo 数据接口编号
     * HttpServletRequest request
     * 返回值：
     * 转换后的标准请求数据 IicpRequestBody requestData
     */
    public Object[] ccsToSortingRequestData(String dataInterfaceNo,  JSONObject jsonObject) {
        Object[] obj = new Object[2];
        IicpRequestBody iicpRequestBody = new IicpRequestBody();
        iicpRequestBody.setRequest_code(UUIDGenerator.getUUID());
        iicpRequestBody.setRequest_time(DateUtils.getCurrentYYYYMMDDHHMMSS());
        iicpRequestBody.setResend_status(1);

        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        iicpResponseBody.setRequest_code(iicpRequestBody.getRequest_code());
        iicpResponseBody.setResponse_time(DateUtils.getCurrentYYYYMMDDHHMMSS());
        /**
         * 如果入参“数据接口编号”为“1101”，则为“下发图纸任务”接口。
         */
        String logMsg = "";
        String interfaceUrl = "";
        String logStationNo = "XTJK";
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();

        List<JSONObject> list = new ArrayList<>();
        if (dataInterfaceNo.equals("1101")) {
            logStationNo = "TZJX";
            logMsg = "【转换】从中控子系统接收【下发图纸任务】接收成功";
            interfaceUrl = stationService.getInterfaceUrl("1101");
            String taskNo = jsonObject.getString("task_no");
            String casingModel = jsonObject.getString("draw_code");
            keyFieldsMap.put("TASK_NO",taskNo);
            keyFieldsMap.put("CASING_MODEL",casingModel);

            iicpRequestBody.setRequest_name("下发任务");
            JSONObject tasks = new JSONObject();
//            tasks.put("task_no",jsonObject.getString("task_no"));
            tasks.put("task_no","");
            tasks.put("casing_model",jsonObject.getString("draw_code"));
//            tasks.put("steel_length",jsonObject.getDoubleValue("length"));
//            tasks.put("steel_width",jsonObject.getDoubleValue("width"));
            tasks.put("steel_thickness",jsonObject.getDoubleValue("thickness"));
            tasks.put("casing_data",jsonObject.getString("json_map"));
            tasks.put("casing_url",jsonObject.getString("file_name"));
            tasks.put("steelDegrees",0);
            tasks.put("is_auto_sorting",1);
            tasks.put("source",4);
            tasks.put("others",new JSONObject());
            tasks.put("part_list_type",1);
            HashMap<String, Object> map = new HashMap<>();
            list.add(tasks);
            map.put("tasks",list);
            map.put("oldRequestData",jsonObject);
            iicpRequestBody.setRequest_data(map);
        }
        /**
         * (2)如果入参“数据接口编号”为“1104”，则为“接收钢板就位”接口，执行以下逻辑：
         * ①　数据验证
         */
        if (dataInterfaceNo.equals("1104")) {
            logMsg = "【转换】从中控子系统接收【钢板到位信号】接收成功";
            interfaceUrl = stationService.getInterfaceUrl("1104");
            /**
             * A.如果“巡边数据”为空，则记录错误信息日志，日志信息为“【转换】从中控子系统接收【钢板到位信号】巡边数据不能为空！”，返回null，结束处理。
             */
            JSONArray plateList = jsonObject.getJSONArray("plate_list");
            String stationId = jsonObject.getString("station_id");
            String taskNo = jsonObject.getString("task_no");
            if (StringUtils.isEmpty(stationId)) {
                logMsg= "【转换】从中控子系统接收【钢板到位信号】分拣工位编号（station_id）不能为空！";
                log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(jsonObject),keyFieldsMap));
                iicpResponseBody.setResponse_data(logMsg);
                iicpResponseBody.setResponse_result(-1);
                obj[0] = iicpRequestBody;
                obj[1] = iicpResponseBody;
                return obj;
            }else{
                Station station = getStationByNo(stationId);
                if(null==station){
                    logMsg= "【转换】从中控子系统接收【钢板到位信号】分拣工位编号（station_id）不存在！";
                    log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(jsonObject),keyFieldsMap));
                    iicpResponseBody.setResponse_data(logMsg);
                    iicpResponseBody.setResponse_result(-1);
                    obj[0] = iicpRequestBody;
                    obj[1] = iicpResponseBody;
                    return obj;
                }
                int stationType = station.getStationType();
                if (!(Global.stationType_2101 == stationType || Global.stationType_2201 == stationType)) {
                    logMsg= "【转换】从中控子系统接收【钢板到位信号】分拣工位编号（station_id）工位类型不是分拣停靠位！";
                    log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(jsonObject),keyFieldsMap));
                    iicpResponseBody.setResponse_data(logMsg);
                    iicpResponseBody.setResponse_result(-1);
                    obj[0] = iicpRequestBody;
                    obj[1] = iicpResponseBody;
                    return obj;
                }
                int station_status = station.getStatus();
                if (0 == station_status) {
                    logMsg= "【转换】从中控子系统接收【钢板到位信号】分拣工位编号（station_id）已禁用！";
                    log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(jsonObject),keyFieldsMap));
                    iicpResponseBody.setResponse_data(logMsg);
                    iicpResponseBody.setResponse_result(-1);
                    obj[0] = iicpRequestBody;
                    obj[1] = iicpResponseBody;
                    return obj;
                }
                logStationNo = station.getStationNoL1();
            }

            for (int i = 0; i < plateList.size(); i++) {
                JSONObject object = plateList.getJSONObject(i);
                String casingModel = object.getString("draw_code");
                keyFieldsMap.put("TASK_NO",taskNo);
                keyFieldsMap.put("CASING_MODEL",casingModel);
                keyFieldsMap.put("STATION_NO3",stationId);
                if(StringUtils.isEmpty(casingModel)){
                    logMsg= "【转换】从中控子系统接收【钢板到位信号】套料图型号（draw_code）不能为空！";
                    log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(jsonObject),keyFieldsMap));
                    iicpResponseBody.setResponse_data(logMsg);
                    iicpResponseBody.setResponse_result(-1);
                    obj[0] = iicpRequestBody;
                    obj[1] = iicpResponseBody;
                    return obj;
                }else{
                    Casings casings = casingService.findByField("casing_model", casingModel);
                    if(null == casings){
                        logMsg= "【转换】从中控子系统接收【钢板到位信号】套料图型号（casing_model）不存在！";
                        log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(jsonObject),keyFieldsMap));
                        iicpResponseBody.setResponse_data(logMsg);
                        iicpResponseBody.setResponse_result(-1);
                        obj[0] = iicpRequestBody;
                        obj[1] = iicpResponseBody;
                        return obj;
                    }
                }
                String placeLocation = object.getString("place_location");
                if (StringUtils.isEmpty(placeLocation)) {
                    logMsg= "【转换】从中控子系统接收【钢板到位信号】巡边数据不能为空！";
                    log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(jsonObject),keyFieldsMap));
                    iicpResponseBody.setResponse_data(logMsg);
                    iicpResponseBody.setResponse_result(-1);
                    obj[0] = iicpRequestBody;
                    obj[1] = iicpResponseBody;
                    return obj;
                }
                /**
                 * B.获取“巡边数据数组”，将“巡边数据”通过“,”拆分。
                 */
                String[] placeLocationArray = placeLocation.split(",");
                /**
                 * C.如果“巡边数据数组”长度不为3，则记录错误信息日志，日志信息为“【转换】从中控子系统接收【钢板到位信号】巡边数据不正确，必须为3个！”，返回null，结束处理。
                 */
                if (placeLocationArray.length != 3) {
                    logMsg= "【转换】从中控子系统接收【钢板到位信号】巡边数据不正确，必须为3个！";
                    log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(jsonObject),keyFieldsMap));
                    iicpResponseBody.setResponse_data(logMsg);
                    iicpResponseBody.setResponse_result(-1);
                    obj[0] = iicpRequestBody;
                    obj[1] = iicpResponseBody;
                    return obj;
                }
                /**
                 * D.验证“巡边数据数组”的第一个元素是否正确。将“巡边数据数组”中的第一个元素转换成double，如果不能转换提示“【转换】从中控子系统接收【钢板到位信号】巡边数据的X坐标不是数字！”，返回null，结束处理。
                 */
                double placeLocationX = 0;
                try {
                    placeLocationX = Double.parseDouble(placeLocationArray[0]);
                } catch (Exception e) {
                    logMsg= "【转换】从中控子系统接收【钢板到位信号】巡边数据的X坐标不是数字！";
                    log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(jsonObject),keyFieldsMap));
                    iicpResponseBody.setResponse_data(logMsg);
                    iicpResponseBody.setResponse_result(-1);
                    obj[0] = iicpRequestBody;
                    obj[1] = iicpResponseBody;
                    return obj;
                }
                /**
                 * E.验证“巡边数据数组”的第二个元素是否正确。将“巡边数据数组”中的第二个元素转换成double，如果不能转换提示“【转换】从中控子系统接收【钢板到位信号】巡边数据的Y坐标不是数字！”，返回null，结束处理。
                 */
                double placeLocationY = 0;
                try {
                    placeLocationY = Double.parseDouble(placeLocationArray[1]);
                }
                catch (Exception e) {
                    logMsg= "【转换】从中控子系统接收【钢板到位信号】巡边数据的Y坐标不是数字！";
                    log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(jsonObject),keyFieldsMap));
                    iicpResponseBody.setResponse_data(logMsg);
                    iicpResponseBody.setResponse_result(-1);
                    obj[0] = iicpRequestBody;
                    obj[1] = iicpResponseBody;
                    return obj;
                }
                /**
                 * F.验证“巡边数据数组”的第三个元素是否正确。将“巡边数据数组”中的第三个元素转换成double，如果不能转换提示“【转换】从中控子系统接收【钢板到位信号】巡边数据的旋转角度不是数字！”，返回null，结束处理。
                 */
                double placeLocationDegrees = 0;
                try {
                    placeLocationDegrees = Double.parseDouble(placeLocationArray[2]);
                } catch (Exception e) {
                    logMsg= "【转换】从中控子系统接收【钢板到位信号】巡边数据的旋转角度不是数字！";
                    log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(jsonObject),keyFieldsMap));
                    iicpResponseBody.setResponse_data(logMsg);
                    iicpResponseBody.setResponse_result(-1);
                    obj[0] = iicpRequestBody;
                    obj[1] = iicpResponseBody;
                    return obj;
                }
                //创建生产任务
                //调用“根据套料图生成生产任务”。入参为任务编号和套料图型号
                startSortTaskService.generateTaskByCasingModel(jsonObject.getString("task_no"),object.getString("draw_code"), placeLocationX, placeLocationY, placeLocationDegrees,0.0,0.0);
                /**
                 * ③　转换“接收钢板就位”的相关字段明细：
                 */
                iicpRequestBody.setRequest_name("接收钢板就位");
                JSONObject tasks = new JSONObject();
                tasks.put("task_no",taskNo);
                tasks.put("casing_model",object.getString("draw_code"));
                tasks.put("station_no",jsonObject.getString("station_id"));
                tasks.put("offset_x",placeLocationX);
                tasks.put("offset_y",placeLocationY);
                tasks.put("offset_angle",placeLocationDegrees);
                iicpRequestBody.setRequest_data(tasks);
            }
        }
        /**
         * 如果入参“数据接口编号”为“1107”，则为“接收托盘就绪”接口。
         */
        if ("1107".equals(dataInterfaceNo)) {
            logMsg = "【转换】从中控子系统接收【接收托盘就绪】接收成功";
            interfaceUrl = stationService.getInterfaceUrl("1107");
            String palletPositionNo = jsonObject.getString("frame_id");
            if(StringUtils.isNotEmpty(palletPositionNo)){
                List<Map<String,Object>> stationList = palletPositionService.getStationByPalletPositionId(palletPositionNo);
                if(stationList != null && !stationList.isEmpty()){
                    logStationNo = StringUtils.getStringValue(stationList.get(0).get("layer_one_no"));
                }
                keyFieldsMap.put("PALLET_POSITION_NO",palletPositionNo);
            }

            iicpRequestBody.setRequest_name("接收托盘就绪");
            JSONObject pallets = new JSONObject();
            pallets.put("pallet_position_no",jsonObject.getString("frame_id"));
            pallets.put("pallet_status",0);
            HashMap<String, Object> map = new HashMap<>();
            list.add(pallets);
            map.put("pallets",list);
            iicpRequestBody.setRequest_data(map);
        }
        if(StringUtils.isNotEmpty(interfaceUrl)){
            jsonObject.put("RESEND_URL",interfaceUrl);
            log.info(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(jsonObject),keyFieldsMap));
        }
        iicpResponseBody.setResponse_result(0);
        obj[0] = iicpRequestBody;
        obj[1] = iicpResponseBody;
        return obj;
    }
    /**
     * 4.2.1.将标准响应报文转为嘉强中控响应报文
     * 方法名称：sortingToCcsResponseData
     * 输入参数：
     * String dataInterfaceNo 数据接口编号
     * IicpResponseBody responseBody 标准响应数据报文实体
     * 返回值：
     * 响应数据 Map<String,Object> responseData
     */
    public Map<String,Object> sortingToCcsResponseData(String dataInterfaceNo, JSONObject jsonObject,JSONObject requestJsonObject) {
        /**
         * 如果入参“数据接口编号”为“1101”、“1104”或者“1107”，
         */
        Map<String, Object> map = new HashMap<>();
        map.put("request_code",jsonObject.getString("request_code"));
        map.put("response_time",jsonObject.getString("response_time"));
        map.put("msg",jsonObject.getString("response_data"));
        if ("1101".equals(dataInterfaceNo) || "1104".equals(dataInterfaceNo) || "1107".equals(dataInterfaceNo)) {
            String responseResult = jsonObject.getString("response_result");
            if ("0".equals(responseResult)){
                map.put("code",200);
            }else {
                map.put("code",400);
            }
        }

        if("1104".equals(dataInterfaceNo)){
            /**
             * ②　向嘉强中控系统发送“分拣状态报工”数据报文。组织报文，调用“分拣状态报工”接口。
             */
            /**
             * A.获取发送URL。传入“4001”，调用“调取缓存数据通用方法”获取URL。
             */

            String postUrl = getInterfaceUrl("1105");
            Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
            /**
             * B.如果没有接口URL地址，记录信息日志，日志信息为“没有配置“分拣状态报工”数据接口参数，无需发送”。
             */
            String logStationNo = "XTJK";
            String stationId = requestJsonObject.getString("station_id");
            if (StringUtils.isNotEmpty(stationId)){
                Station station = getStationByNo(stationId);
                if(station != null){
                    logStationNo = station.getStationNoL1();
                }
            }
            String taskNo = requestJsonObject.getString("task_no");
            keyFieldsMap.put("TASK_NO",taskNo);
            keyFieldsMap.put("robot_station",stationId);
            keyFieldsMap.put("data_interface","1105");
            if (StringUtils.isEmpty(postUrl)) {
                log.info(logService.formatMap("【转换】没有配置“分拣状态报工”数据接口参数，无需发送！", logStationNo, null,keyFieldsMap));
                return map;
            }

            String returnCode = StringUtils.getStringValue(map.get("code"));
            if(!"200".equals(returnCode)){
                log.info(logService.formatMap("【转换】从中控子系统接收【钢板到位信号】未处理成功，不发送【分拣状态报工】数据", logStationNo,null,keyFieldsMap));
                return map;
            }
            /**
             * 如果接口URL地址不为空，根据下面截图组织报文。任务状态为0（任务开始）
             */
            JSONObject jsonObjectNew = new JSONObject();
            jsonObjectNew.put("rece_time", DateUtils.getCurrentYYYYMMDDHHMMSS());
            jsonObjectNew.put("task_no", taskNo);
            jsonObjectNew.put("task_status",0);
            jsonObjectNew.put("station_id", stationId);
            /**
             * D.调用分拣收发器类的“sendPost”方法发送数据报文。如果方法的返回结果中response_result属性不是“0”，则返回null，结束处理。
             */
            String finalLogStationNo = logStationNo;
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        Thread.sleep(500);
                        Map<String, Object> stringObjectMap = sendPost("1105",postUrl, JSON.toJSONString(jsonObjectNew));
                        JSONObject parsedObject = JSONObject.parseObject(StringUtils.getStringValue(stringObjectMap.get("response")));
                        if (!"0".equals(parsedObject.getString("response_result"))) {
                            log.error(logService.formatMap("【转换】从中控子系统接收【钢板到位信号】发送【分拣状态报工】数据失败",
                                    finalLogStationNo, JSON.toJSONString(jsonObjectNew) + JSON.toJSONString(parsedObject) ,keyFieldsMap));
                        }else{
                            log.info(logService.formatMap("【转换】从中控子系统接收【钢板到位信号】发送【分拣状态报工】数据成功",
                                    finalLogStationNo, JSON.toJSONString(jsonObjectNew) + JSON.toJSONString(parsedObject) ,keyFieldsMap));
                        }
                    } catch (SocketTimeoutException e) {//表示服务器响应的超时
                        keyFieldsMap.put("ERROR","HTTP连接不通，connect timed out，请按以下步骤排查：（1）中控系统主机是否已开机（2）中控系统是否可以访问（3）分拣系统与中控系统间网络信号是否稳定");
                        log.error(logService.formatMap("【转换】从中控子系统接收【钢板到位信号】发送【分拣状态报工】数据失败",
                                finalLogStationNo, JSON.toJSONString(jsonObjectNew),keyFieldsMap));
                    }catch (Exception e) {
                        keyFieldsMap.put("ERROR",StringUtils.getExceptionInfo(e));
                        log.error(logService.formatMap("【转换】从中控子系统接收【钢板到位信号】发送【分拣状态报工】数据异常",
                                finalLogStationNo, JSON.toJSONString(jsonObjectNew),keyFieldsMap));
                    }
                }
            }).start();
        }
        return map;
    }
    /**
     * 4.3.1.将标准请求报文转为嘉强中控请求报文
     * 方法名称：sortingToCcsRequestData
     * 输入参数：
     * String dataInterfaceNo //数据接口编号
     * String sendContent //原始发送内容
     * IicpResponseBody responseData // 标准响应对象
     * 返回值：
     * String newSendContent //转换后发送内容
     */
    public String sortingToCcsRequestData(String dataInterfaceNo, String sendContent, IicpResponseBody responseData) {
        /**
         * (1)创建“标准请求对象”JSONObject requestJson=null。
         */
        JSONObject requestJson = null;
        /**
         * (2)如果入参“数据接口编号”为“1102”、“1105”、“1119”或“1108”，则：
         */
        if ("1102".equals(dataInterfaceNo) || "1105".equals(dataInterfaceNo) || "1119".equals(dataInterfaceNo) || "1108".equals(dataInterfaceNo)) {
            /**
             * ①　实例化“标准请求对象”requestJson = new JSONObject();
             */
            requestJson = new JSONObject();
            /**
             * ②　获取“原始发送内容对象”。JSONObject sendContentJson = JSON.parseObject({入参的原始发送内容});//解析请求内容
             */
            JSONObject sendContentJson = JSON.parseObject(sendContent);
            /**
             * 将“原始发送内容对象”赋值给“标准请求对象”。
             */
            requestJson = sendContentJson;
            /**
             * ④　给入参的“标准响应对象”赋值请求code。responseData.setRequest_code({“标准请求对象”的请求code});TODO
             */
            responseData.setRequest_code(requestJson.getString("request_code"));
            /**
             * 如果入参“数据接口编号”为“1102”，则为“反馈任务解析结果”接口。
             */
            JSONObject jsonObject = new JSONObject();
            JSONObject requestData = requestJson.getJSONObject("request_data");
            if ("1102".equals(dataInterfaceNo)) {
                jsonObject.put("task_no",requestData.getString("task_no"));
                String string = requestData.getString("result");
                if ("0".equals(string)||"1".equals(string)){
                    jsonObject.put("resolve_code",0);
                }else{
                    jsonObject.put("resolve_code",requestData.getString("result"));
                }
                jsonObject.put("draw_code",requestData.getString("casing_model"));
                jsonObject.put("resolve_msg",requestData.getString("err_msg"));
                jsonObject.put("resolve_start_time",null);
                jsonObject.put("resolve_end_time",null);
            }
            /**
             * (4)如果“数据接口参数实体”的id为“1105”，则为“反馈工位分拣完成”
             */
            if ("1105".equals(dataInterfaceNo)) {
                jsonObject.put("rece_time",DateUtils.getCurrentYYYYMMDDHHMMSS());
                if ("0".equals(sendContentJson.getString("task_status"))){
                    jsonObject.put("task_status",0);
                    return sendContent;
                }else {
                    jsonObject.put("task_status",1);
                    jsonObject.put("station_id",requestData.getString("station_no"));
                    jsonObject.put("task_no",requestData.getString("task_no"));
                }
            }
            /**
             * 如果“数据接口参数实体”的id为“1119”，则为“反馈分拣单工件报工”接口
             */
            if ("1119".equals(dataInterfaceNo)) {
                jsonObject.put("station_id",requestData.getString("station_no"));
                jsonObject.put("sort_start_time",requestData.getString("start_time"));
                jsonObject.put("sort_end_time",requestData.getString("end_time"));
                jsonObject.put("task_no",requestData.getString("task_no"));
                jsonObject.put("plate_id","");
                jsonObject.put("part_code",requestData.getString("part_model"));
                jsonObject.put("frame_id",requestData.getString("pallet_position_no"));
                jsonObject.put("rfid","");
                jsonObject.put("rece_time",DateUtils.getCurrentYYYYMMDDHHMMSS());
            }
            /**
             * 如果“数据接口参数实体”的id为“1108”，则为“通知更换/呼叫托盘”接口
             */
            if ("1108".equals(dataInterfaceNo)) {
                JSONArray takeAwayPalletsJsonArray = requestData.getJSONArray("take_away_pallets");
                JSONObject takeAwayPallets = takeAwayPalletsJsonArray.getJSONObject(0);
                jsonObject.put("frame_id",takeAwayPallets.getString("pallet_position_no"));
                jsonObject.put("frame_state",1);
                List<JSONObject> list = new ArrayList<>();
                JSONArray palletizedParts = takeAwayPallets.getJSONArray("palletized_parts");
                for (int i = 0; i < palletizedParts.size(); i++) {
                    JSONObject parts = new JSONObject();
                    JSONObject palletizedPartsJSONObject = palletizedParts.getJSONObject(i);
                    parts.put("part_code", palletizedPartsJSONObject.getString("part_model"));
                    parts.put("part_num", palletizedPartsJSONObject.getString("part_model_qty"));
                    list.add(parts);
                }
                jsonObject.put("part_list",list);
            }
            return JSON.toJSONString(jsonObject);
        }
        return sendContent;
    }
    /**
     * 4.4.1.将嘉强中控响应报文转为标准响应报文
     * 方法名称：ccsToSortingResponseData
     * 输入参数：
     * String dataInterfaceNo 数据接口编号
     * String responseText // 原始响应文本
     * IicpResponseBody responseData // 标准响应对象
     * 返回值：
     * String  // 标准响应文本
     */
    public String ccsToSortingResponseData(String dataInterfaceNo, String responseText, IicpResponseBody responseData) {
        /**
         * 如果入参“数据接口编号”为“1102”、“1105”、“1119”或者“1108”，则执行以下逻辑：
         */
        if ("1102".equals(dataInterfaceNo) || "1105".equals(dataInterfaceNo) || "1119".equals(dataInterfaceNo) || "1108".equals(dataInterfaceNo)) {
            /**
             * ①　将入参“标准响应对象”的“response_time”设置为当前时间字符串“yyyy-MM-dd hh:mm:ss”。
             */
            responseData.setResponse_time(DateUtils.getCurrentYYYYMMDDHHMMSS());
            /**
             * ②　获取“响应对象”。将入参“原始响应文本”转换为Map对象。
             */
            JSONObject jsonObject = JSON.parseObject(responseText);
            /**
             * ③　如果“响应对象”不包含key为“code”，则将“转换后的响应对象”的“response_result”设置为“-1”，“转换后的响应对象”的“response_data”设置为“对方系统的响应报文中未找到code属性”。
             */
            if (!jsonObject.containsKey("code")) {
                responseData.setResponse_result(-1);
                responseData.setResponse_data("对方系统的响应报文中未找到code属性");
                return JSON.toJSONString(responseData);
            }
            /**
             * ④　如果“响应对象”的“code”为“200”，则将“转换后的响应对象”的“response_result”设置为“0”，否则设置成“1”。将“转换后的响应对象”的“response_data”设置为“响应对象”的“msg”。
             */
            if ("200".equals(jsonObject.getString("code"))) {
                responseData.setResponse_result(0);
            }else{
                responseData.setResponse_result(1);
            }
            responseData.setResponse_data(jsonObject.getString("msg"));
            /**
             * ⑤　将“转换后的响应对象”转换为JSON字符串并返回。
             */
            return JSON.toJSONString(responseData);
        }
        return responseText;
    }
}
