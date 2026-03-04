package com.tjpd.extension.adlcfj.ccs;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.*;
import com.tjpd.platform.util.DateUtils;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.TaskParts;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskPartsService;
import com.tjpd.sortingMatching.ccs.startSortTask.controller.StartSortTaskController;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.sortingResults.domain.SortingResultParts;
import com.tjpd.sortingMatching.sortingResults.domain.SortingResultStations;
import com.tjpd.sortingMatching.sortingResults.domain.SortingResults;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultPartsService;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultStationsService;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultsService;
import com.tjpd.sortingMatching.vision.template.TemplateService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.*;

@Controller
@RequestMapping(value = "/adlcfj")
public class SortingSystemDataInterfaceTransitionADLCFJController extends BaseController<BusinessEntity> {
    private final static Logger log = LoggerFactory.getLogger(SortingSystemDataInterfaceTransitionADLCFJController.class);
    private LogService logService = new LogService();

    @Autowired
    private StationService stationService;
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    @Autowired
    private SortingResultsService sortingResultsService;
    @Autowired
    private SortingResultStationsService sortingResultStationsService;
    @Autowired
    private SortingResultPartsService sortingResultPartsService;
    @Autowired
    private StartSortTaskController startSortTaskController;
    @Autowired
    private TemplateService templateService;
    @Autowired
    private ReceiveTaskPartsService receiveTaskPartsService;

    @Override
    public BaseService<BusinessEntity> getService() {
        return null;
    }


    /**
     * 接收钢板就位（外挂）
     * 说明：当钢板到达人工分拣工位时，对于人工分拣到传送带并且配磁成功的工件，需要发送工件模板到码盘工位。
     * @param data
     * @return
     */
    @RequestMapping("/receiveSteelReady.do")
    @ResponseBody
    public IicpResponseBody startSortTask(@RequestBody IicpRequestBody data) {
        String interfaceUrl = "http://127.0.0.1/adlcfj/receiveSteelReady.do";
        data.setRESEND_URL(interfaceUrl);
        data.setResend_status(1); // 设置为不需要重发
        JSONObject jsonObject = JSON.parseObject(JSON.toJSONString(data, SerializerFeature.WriteMapNullValue));
        String jsonString = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue);
        JSONObject request_data = jsonObject.getJSONObject("request_data");
        String station_no = request_data.getString("station_no");
        Station station = stationService.getStationByNo(station_no);
        String logStationNo = station.getStationNoL1();
        Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
        keyFieldsMap.put("REQUEST_ID", jsonObject.getString("request_code"));
        keyFieldsMap.put("station_no2", station_no + "," + station.getStationShortName());
//        String logMsg = "【转换】从中控子系统接收【接收钢板就位】接收成功";
//        log.info(logService.formatMap(logMsg, logStationNo, toJSONString, keyFieldsMap));
        /**
         * (2)获取“二级工位实体”。调用“调取缓存数据通用方法”接口中的getStationByNo方法，工位编号为入参的data对象中获取“二级工位编号(停靠位)”。
         */
        String task_no = request_data.getString("task_no");
        String casing_model = request_data.getString("casing_model");
        keyFieldsMap.put("task_no", task_no);
        keyFieldsMap.put("casing_model", casing_model);
        String logMsg = "【转换】从中控子系统接收【接收钢板就位】接收成功";
        log.info(logService.formatMap(logMsg, logStationNo, jsonString, keyFieldsMap));
        /**
         * (1)调用内核的“接收钢板就位”。内部调用“StartSortTaskController”类中的“startSortTask”方法。
         */

        IicpResponseBody iicpResponseBody = startSortTaskController.startSortTask(data);
        /**
         * (3)如果“二级工位实体”的“是否人工分拣工位”为“true”，则需要发送人工分拣到传送带的工件模板，则执行以下逻辑：
         */
        if (station.getIsManualSortingType()) {
            /**
             * ①　获取“任务编号”。从入参的data中获取“任务编号”。
             */
            String visionTemplatesShareFolders = station.getVisionTemplatesShareFolders();

            /**
             * 获取“需发送模板的工件列表”。
             */
            /**
             * 从“托盘预分配工件实时表”和“标准工件表”联表查询去重后的工件型号。
             * 联表查询条件为工件型号。
             * 查询条件：任务编号为上面获取的“任务编号”，分拣状态不等于“1 已分拣”，
             * 工位编号   ---不为----     当前“二级工位实体”的工位编号，工件状态为“2 解析配置成功”，。
             */
            List<Map<String, Object>> modelPartsAndPalletPreAllocatePart = palletPreAllocatePartRealtimesService.findModelPartsAndPalletPreAllocatePart(task_no, station_no);
            /**
             * ③　发送工件模板。
             */
            /**
             * 调用内核的“发送工件匹配模板”。如果“需发送模板的工件列表”不为空，则启用线程异步调用内核的“发送工件匹配模板”模块，
             * 即为“TemplateService”类中的“autoSendPartTemplate”方法。入参说明：
             * 任务编号：上面获取的“任务编号”。
             * 工位编号:“二级工位实体”中的工位编号。
             * 工件列表:将上面的“需发送模板的工件列表”。
             * 套料图型号：上面获取的“套料图型号”。
             * 视觉模板共享文件夹根目录：第（1）步获取到的视觉模板共享文件夹根目录。
             */
            Thread thread = new Thread(() ->{
                LinkedHashMap<String, Object> hashMap = new LinkedHashMap<>();
                hashMap.put("DETAIL","共享文件夹目录为["+visionTemplatesShareFolders+"]");
                log.debug(logService.formatMap("向视觉子系统发送【工件模板】开始", station.getStationNoL1(), null, hashMap));

                templateService.autoSendPartTemplate(task_no,station_no,casing_model,modelPartsAndPalletPreAllocatePart,visionTemplatesShareFolders);
                log.debug(logService.formatMap("向视觉子系统发送【工件模板】结束", station.getStationNoL1(), null, hashMap));
            });
            thread.start();
        }
        return iicpResponseBody;
    }


    /**
     * 2.1.2.反馈工位分拣完成（外挂）
     * 如果人工工位分拣完成时，只会上报人工分拣到托盘的工件，在此转换器中需要将人工分拣到传送带的工件处理后也进行报工。
     * @param data
     * @return
     */
    @RequestMapping("/sortingCompletedStation.do")
    @ResponseBody
    public IicpResponseBody sortingCompletionReport(@RequestBody IicpRequestBody data) {
        /**
         * (1)获取发送URL。传入“5201”，调用“调取缓存数据通用方法”获取URL,没有接口URL地址无需发送。
         */
        String postUrl = stationService.getExtendInterfaceUrl("1105");
//        if (StringUtils.isEmpty(postUrl)){
//            IicpResponseBody responseBody = new IicpResponseBody();
//            responseBody.setResponse_data("没有获取到访问路径");
//            return responseBody;
//        }
        Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
        JSONObject jsonObject = JSON.parseObject(JSON.toJSONString(data, SerializerFeature.WriteMapNullValue));
        keyFieldsMap.put("REQUEST_ID", jsonObject.getString("request_code"));
        JSONObject request_data = jsonObject.getJSONObject("request_data");
        keyFieldsMap.put("END_FORM", request_data.getInteger("end_form") == 1 ? "正常结束" : "强制结束");
        String station_no = request_data.getString("station_no");
        /**
         * ②　获取“二级工位实体”。
         * 调用“调取缓存数据通用方法”接口中的getStationByNo方法，工位编号为入参的data对象中获取“二级工位编号(停靠位)”。
         */
        Station station = stationService.getStationByNo(station_no);
        String logStationNo = station.getStationNoL1();
        keyFieldsMap.put("station_no2", station_no + "," + station.getStationShortName());
        /**
         *④　获取“任务编号”。从入参的data中获取“任务编号”。
         */
        String task_no = request_data.getString("task_no");
        String casing_model = request_data.getString("casing_model");
        keyFieldsMap.put("task_no", task_no);
        keyFieldsMap.put("casing_model", casing_model);
        /**
         * (2)如果“分拣工位号（停靠位）”为人工分拣工位（A61A00），则为人工分拣工位分拣完成，执行以下逻辑：
         */
        boolean isManualSortingType = station.getIsManualSortingType();
        if (isManualSortingType){
            /**
             * ①　修改“request_data”下“工件列表”中“工件”的“分拣结果”。
             * 如果“part_sort_result”的属性值不为“1 成功”，则设置为“1 成功”。
             */
            List<LinkedHashMap> partJsonArray = new ArrayList<>();
            JSONArray parts = request_data.getJSONArray("parts");
            if (parts != null && parts.size() > 0) {
                for (int i = 0; i < parts.size(); i++) {
                    JSONObject partsJSONObject = parts.getJSONObject(i);
                    partsJSONObject.put("part_sort_result", 1);
                    LinkedHashMap partJsonObject = new LinkedHashMap();
                    partJsonObject.put("sort_number", partsJSONObject.get("sort_number"));
                    partJsonObject.put("part_no", partsJSONObject.get("part_no"));
                    partJsonObject.put("part_model", partsJSONObject.get("part_model"));
                    partJsonObject.put("graph_code_content", partsJSONObject.get("graph_code_content"));
                    partJsonObject.put("plain_code_content", partsJSONObject.get("plain_code_content"));
                    partJsonObject.put("part_start_time", partsJSONObject.get("part_start_time"));
                    partJsonObject.put("part_end_time", partsJSONObject.get("part_end_time"));
                    partJsonObject.put("station_no3", partsJSONObject.get("station_no3"));
                    partJsonObject.put("process_route", partsJSONObject.get("process_route"));
                    partJsonObject.put("xCode", partsJSONObject.get("xCode"));
                    partJsonObject.put("yCode", partsJSONObject.get("yCode"));
                    partJsonObject.put("part_sort_result", partsJSONObject.get("part_sort_result"));
                    partJsonObject.put("weight", partsJSONObject.get("weight"));
                    partJsonObject.put("others", partsJSONObject.get("others"));
                    partJsonObject.put("pallet_position_no",partsJSONObject.get("pallet_position_no"));
                    partJsonObject.put("pallet_no",partsJSONObject.get("pallet_no"));
                    partJsonObject.put("pallet_type_no",partsJSONObject.get("pallet_type_no"));
                    partJsonArray.add(partJsonObject);
                }
            }
            /**
             * ③　获取“人工分拣到传送带的工件列表”。
             * 从“托盘预分配工件实时表”查询不是当前工位，任务编号为报文中获取的任务编号
             * ，分拣状态不为“1 已分拣”的工件（排除自动分拣成功的工件）。
             */
            List<Map<String, Object>> taskNoAndPartModel = palletPreAllocatePartRealtimesService.findTaskNoAndPartModel(task_no, station_no);
            /**
             * ⑤　获取“分拣结果工位记录ID”。
             * “分拣结果工位记录表”和“分拣结果基础表”联表查询获取“分拣结果工位记录表”的id。
             * 查询条件：任务编号为上面获取的“任务编号”，停靠位为“二级工位实体”的id。
             */
            List<Map<String, Object>> taskNoAndStationNo = sortingResultsService.findTaskNoAndStationNo(task_no, station_no);
            /**
             * ⑥　如果“分拣结果工位记录ID”为空，则向“分拣结果工位记录表”插入一条数据并给“分拣结果工位记录ID”赋值。
             */
            String uuid = UUIDGenerator.getUUID();
            if (taskNoAndStationNo==null||taskNoAndStationNo.size()==0){
                String sortingResultsId = UUIDGenerator.getUUID();
                SortingResults sortingResults = new SortingResults();
                sortingResults.setTask_no(task_no);
                sortingResults.setCasing_model(casing_model);
                sortingResults.setId(sortingResultsId);
                sortingResultsService.save(sortingResults);
                SortingResultStations sortingResultStations = new SortingResultStations();
                sortingResultStations.setSorting_results_id(sortingResultsId);
                sortingResultStations.setStation_no(station.getSortingStationNoL1());
                sortingResultStations.setStation_no2(station_no);
                sortingResultStations.setStart_time(new Date());
                sortingResultStations.setEnd_time(new Date());
                sortingResultStations.setId(uuid);
                sortingResultStationsService.save(sortingResultStations);
            }else{
                uuid = StringUtils.getStringValue(taskNoAndStationNo.get(0).get("id"));
                SortingResultStations sortingResultStations = sortingResultStationsService.findByID(uuid);
                sortingResultStations.setEnd_time(new Date());
                sortingResultStationsService.update(sortingResultStations);
            }

            /**
             *⑦　遍历“人工分拣到传送带的工件列表”，执行一下逻辑：
             * A.将当前工件信息增加到“request_data”下“工件列表”中“工件”下，
             * 分拣结果为“1 成功”，开始时间和结束时间为当前系统时间。
             */
            Date date = new Date();
            for (Map<String, Object> map : taskNoAndPartModel) {
                LinkedHashMap object = new LinkedHashMap();
                Integer sort_number = StringUtils.getIntegerValue(map.get("sort_number"));
                object.put("sort_number",sort_number);
                object.put("part_no",map.get("part_no"));
                object.put("part_model",map.get("part_model"));
                object.put("graph_code_content",map.get("graph_code_content"));
                object.put("plain_code_content",map.get("plain_code_content"));
                object.put("part_start_time", DateUtils.getCurrentYYYYMMDDHHMMSS(date));
                object.put("part_end_time",DateUtils.getCurrentYYYYMMDDHHMMSS(date));
                object.put("station_no3","A61A01");
                TaskParts taskParts = receiveTaskPartsService.findByTaskIdAndSortNum(task_no, sort_number);
                object.put("process_route",taskParts.getProcess_route());
                object.put("xCode",0.0);
                object.put("yCode",0.0);
                object.put("part_sort_result",1);
                object.put("weight",taskParts.getPart_weight());
//                LinkedHashMap linkedHashMap = new LinkedHashMap();
//                linkedHashMap.put("pallet_no","");
//                linkedHashMap.put("plain_code_content","");
//                linkedHashMap.put("is_pk","");
//                linkedHashMap.put("pallet_nopallet_no","");
//                linkedHashMap.put("pd_type","");
                object.put("others",JSON.parseObject(taskParts.getOthers()));
                object.put("pallet_position_no",map.get("pallet_position_no")==null?"":map.get("pallet_position_no"));
                object.put("pallet_no",map.get("pallet_no")==null?"":map.get("pallet_no"));
                object.put("pallet_type_no",map.get("pallet_type_no")==null?"":map.get("pallet_type_no"));
                partJsonArray.add(object);
                /**
                 * B.将当前工件信息插入到“分拣/码盘结果工件记录表”。其中字段如下：
                 */
                SortingResultParts sortingResultParts = new SortingResultParts();
                sortingResultParts.setId(UUIDGenerator.getUUID());
                sortingResultParts.setSorting_result_station_id(uuid);
                sortingResultParts.setData_type(1);
                sortingResultParts.setStation_no(station.getStationNoL1());
                sortingResultParts.setStation_no2(station_no);
                sortingResultParts.setStation_no3("A61A01");
                sortingResultParts.setStart_time(new Date());
                sortingResultParts.setEnd_time(new Date());
                sortingResultParts.setTask_no(task_no);
                sortingResultParts.setSort_number(StringUtils.getIntegerValue(map.get("sort_number")));
                sortingResultParts.setPart_model(StringUtils.getStringValue(map.get("part_model")));
                sortingResultParts.setPart_no(StringUtils.getStringValue(map.get("part_no")));
                sortingResultParts.setSorted_state(5);
                sortingResultParts.setSize_type_no(StringUtils.getIntegerValue(map.get("size_type_no")));
                sortingResultParts.setSize_type_id(StringUtils.getStringValue(map.get("size_type_no")));
                sortingResultPartsService.save(sortingResultParts);
            }
            /**
             * ⑧　修改“request_data”下“当前钢板工位的需分拣工件总数量”为
             * （原先报文中的“当前钢板工位的需分拣工件总数量”＋“人工分拣到传送带的工件列表”数量），
             * 成功分拣数量为（原先报文中的“成功分拣数量”＋“人工分拣到传送带的工件列表”数量）。
             */
            Integer total_qty = request_data.getInteger("total_qty");
            total_qty = total_qty==null?0:total_qty;
            Integer success_qty = request_data.getInteger("success_qty");
            success_qty = success_qty==null?0:success_qty;
            request_data.put("total_qty",total_qty+taskNoAndPartModel.size());
            request_data.put("success_qty",parts.size()+taskNoAndPartModel.size());
//            jsonObject.put("request_data",request_data);
            LinkedHashMap<String,Object> requestDataJsonObject = new LinkedHashMap<>();
            requestDataJsonObject.put("task_no", task_no);
            requestDataJsonObject.put("casing_model", casing_model);
            requestDataJsonObject.put("station_no", station_no);
            requestDataJsonObject.put("total_qty", total_qty+taskNoAndPartModel.size());
            requestDataJsonObject.put("success_qty", parts.size()+taskNoAndPartModel.size());
            requestDataJsonObject.put("end_form", request_data.getInteger("end_form"));
            requestDataJsonObject.put("start_time", DateUtils.getCurrentYYYYMMDDHHMMSS(request_data.getDate("start_time")));
            requestDataJsonObject.put("end_time", DateUtils.getCurrentYYYYMMDDHHMMSS(request_data.getDate("end_time")));
            requestDataJsonObject.put("parts", partJsonArray);
            data.setRequest_data(requestDataJsonObject);
        }
        String jsonString = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue);
        if (!StringUtils.isEmpty(postUrl)) {
            IicpResponseBody returnMap = stationService.sendMESReportPost(postUrl, data, "1105");
            String returnJsonString;
            String response_result = returnMap.getResponse_result();
            if ("0".equals(response_result)) {
                returnJsonString = JSON.toJSONString(returnMap, SerializerFeature.WriteMapNullValue);
                log.info(logService.formatMap("【转换】向中控子系统发送【反馈工位分拣完成】发送成功", logStationNo, jsonString + returnJsonString, keyFieldsMap));
            } else {
                returnJsonString =  ("404".equals(returnMap.getResponse_result())?(String)returnMap.getResponse_data():JSON.toJSONString(returnMap, SerializerFeature.WriteMapNullValue));
                keyFieldsMap.put("ERROR",StringUtils.getLogErrorKey(returnMap,postUrl));
                log.error(logService.formatMap("【转换】向中控子系统发送【反馈工位分拣完成】发送失败", logStationNo, jsonString + returnJsonString, keyFieldsMap));
            }
            return returnMap;
        }
        return null;
    }
}
