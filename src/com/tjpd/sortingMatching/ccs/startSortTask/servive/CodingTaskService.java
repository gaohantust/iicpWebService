package com.tjpd.sortingMatching.ccs.startSortTask.servive;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.coding.casingPartCodings.service.CasingPartCodingsService;
import com.tjpd.coding.codingResultParts.domain.CodingResultParts;
import com.tjpd.coding.codingResultParts.service.CodingResultPartsService;
import com.tjpd.coding.codingResults.domain.CodingResults;
import com.tjpd.coding.codingResults.service.CodingResultsService;
import com.tjpd.drawing.casing.domain.Casings;
import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.extension.plugin.sortingStrategy.bean.Part;
import com.tjpd.extension.plugin.sortingStrategy.bean.PartsOfStation3;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.CommonMethod;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.system.service.DictionaryCacheService;
import com.tjpd.platform.util.*;
import com.tjpd.setting.param.xinshanlian_coding_config.service.XinshanlianCodingConfigService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.notifySteelArriveCacheStation.service.NotifySteelArriveCacheStationService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.TaskParts;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskPartsService;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.ccs.sortingCompletedStation.SortingCompletedStationService;
import com.tjpd.sortingMatching.vision.returnPart.ReturnPartService;
import com.tjpd.sortingMatching.vision.startSorting.StartSortingService;
import com.tjpd.sortingMatching.vision.startSorting.TaskAndParts;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

@Service
@Transactional
public class CodingTaskService{
    protected final static Logger log = LoggerFactory.getLogger(CodingTaskService.class);
    private LogService logService = new LogService();
    @Autowired
    private CasingService casingService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private ReceiveTaskPartsService receiveTaskPartsService;
    @Autowired
    private CodingResultsService codingResultsService;
    @Autowired
    private CodingResultPartsService codingResultPartsService;
    @Autowired
    private CasingPartCodingsService casingPartCodingsService;
    @Autowired
    private ReturnPartService returnPartService;
    @Autowired
    private SortingCompletedStationService sortingCompletedStationService;
    @Autowired
    private XinshanlianCodingConfigService xinshanlianCodingConfigService;
    @Autowired
    private StartSortingService startSortingService;
    @Autowired
    private NotifySteelArriveCacheStationService notifySteelArriveCacheStationService;
    @Autowired
    private StationService stationService;
    @Autowired
    private StartSortTaskService startSortTaskService;
    @Autowired
    private RedisService redisService;


    /**
     * 8.1.4.3.	自动打码工位钢板就位 处理业务逻辑
     * @param jsonObject
     * @return
     */
    public IicpResponseBody process(JSONObject jsonObject, AtomicReference<String> atomicReference, LinkedHashMap<String, Object> keyFieldsMap,Station station2) {
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        iicpResponseBody.setRequest_code(jsonObject.getString("request_code"));
        JSONObject request_data = jsonObject.getJSONObject("request_data");
        iicpResponseBody.setResponse_data("从中控子系统接收【接收钢板就位】完成处理");
        iicpResponseBody.setResponse_result(0);
        String requestStr = JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue);
        keyFieldsMap.put("MODULE","打码");
        //获取停靠位
        String station_no = request_data.getString("station_no");
        //获取任务号
        String task_no_r = request_data.getString("task_no");
        //获取套料图型号
        String casing_model_r = request_data.getString("casing_model");
        //（3）获取二级工位实体。根据停靠位调用“BaseService”类中的“getStationByNo”方法
        Station stationByNo = casingService.getStationByNo(station_no);
        //（4）获取二级工位下的第一个三级工位实体。调用“BaseService”类中的“getStation3sByParentId”方法。
        List<Station> station3sByParentId = casingService.getStation3sByParentId(stationByNo.getId());
        Station stationL3 = station3sByParentId.get(0);
        List<Map<String, Object>> partsList = new ArrayList<>();

        //（1）整体用try,catch 包围，catch记录错误日志。
        try {
            Object[] obj = startSortTaskService.getStoppedSteelTask(request_data,iicpResponseBody,atomicReference,station2,keyFieldsMap,jsonObject);
            iicpResponseBody = (IicpResponseBody)obj[2];
            Casings nowCasing = new Casings();
            if(!"0".equals(iicpResponseBody.getResponse_result())){
                return iicpResponseBody;
            }else{
                Tasks nowTask = (Tasks)obj[0];
                task_no_r=nowTask.getTask_no();
                nowCasing = (Casings)obj[1];
                casing_model_r = nowCasing.getCasing_model();
            }
            String task_no = task_no_r;
            String casing_model = casing_model_r;
            Casings casings=nowCasing;

            Tasks tasks = receiveTaskService.findByID(task_no);
            notifySteelArriveCacheStationService.insertPalletPreAllocatePartRealtimes(tasks, casing_model, station_no);

            //（2）修改“生产任务表”数据。修改停靠位为当前工位，开始时间（当前时间），任务状态为1（执行中），
            // “强制结束任务状态”为0，“强制报工状态”为0，“结束任务后处理”属性为0。
            String others = tasks.getOthers();
            JSONObject otherObj = JSON.parseObject(others);

            String casing_url = tasks.getCasing_url();
            tasks.setStation_no(station_no);
            tasks.setTask_status(1);
            tasks.setForce_finish_status(0);
            tasks.setReport_status(0);
            tasks.setAction_after_finished(0);
            tasks.setPause_status(0);
            receiveTaskService.save(tasks);
            //（5）获取“生产任务工件列表”。根据任务编号从“生产任务子表”查询数据。
            List<TaskParts> taskPartsList = receiveTaskPartsService.findByTaskId(task_no);

            //（6）插入“打码结果基础表”和“打码结果工件表”数据。
            //①　清理“打码结果基础表”和“打码结果工件表”数据。
            // 根据任务编号和二级工位编号从“打码结果基础表”和“打码结果工件表”中删除数据。
            codingResultsService.clearCodingResults(task_no, station_no);
            //②　向“打码结果基础表”插入一条数据。
            // 开始时间为当前时间，任务编号为入参任务编号，工位编号为一级工位编号，二级工位编号为入参工位号，打码方式为1（自动），套料图型号为入参套料图型号。
            CodingResults codingResults = new CodingResults();
            codingResults.setTask_no(task_no);
            codingResults.setStation_no(stationByNo.getStationNoL1());
            codingResults.setStation_no2(station_no);
            codingResults.setCode_way(1);
            codingResults.setCasing_model(casing_model);
            Date startTime = new Date();
            codingResults.setStart_time(startTime);
            codingResultsService.save(codingResults);
            //③　向“打码结果工件表”插入数据。遍历“生产任务工件列表”，针对每一个任务工件执行以下步骤：
            String codingResultsId = codingResults.getId();
            redisService.delPrefix("iicpWeb:"+station_no+":returnPartInfo:*");
            int count = 0;
            partsList = getPartsList(casing_model, stationByNo,task_no);
            for (int i = 0; i < taskPartsList.size(); i++) {
                //	针对一个工件配置多个打码位置，则只存第一个打码位置坐标，剩余的打码位置则直接跳出
                //	如果当前任务工件的“打码位置配置状态”为“1（配置失败）”，则修改当前任务工件的“打码位置配置状态”为“3（配置打码失败）”。
                //	如果当前任务工件的“打码位置配置状态”为“-1（无需配置）”，则修改当前任务工件的“打码位置配置状态”为“4（无需打码）”。
                //	如果当前任务工件的“打码位置配置状态”为“2（配置成功）”，则修改当前任务工件的“打码位置配置状态”为“-1（未打码）”。
                //	将当前任务工件插入到“打码结果工件表”中，其中开始时间为当前时间。
                // “基于工位钢板托盘原点的打码中心点X坐标”和“基于工位钢板托盘原点的打码中心点Y坐标”从“工件配置打码坐标列表”获取，顺序号为索引+1
                TaskParts taskParts = taskPartsList.get(i);
                CodingResultParts codingResultParts = new CodingResultParts();
                codingResultParts.setCoding_result_id(codingResultsId);
                codingResultParts.setStation_no3(stationL3.getStationNo());
                codingResultParts.setStation_no(stationL3.getStationNoL1());
                codingResultParts.setStation_no2(stationL3.getParentId());
                codingResultParts.setPart_no(taskParts.getPart_no());
                codingResultParts.setPart_model(taskParts.getPart_model());
                codingResultParts.setSort_number(taskParts.getSort_number());
                codingResultParts.setPlain_code_content(taskParts.getPlain_code_content());
                codingResultParts.setGraph_code_content(taskParts.getGraph_code_content());
                int sort_number = taskParts.getSort_number();
                if (taskParts.getCoding_status() == 1){
                    codingResultParts.setCoding_result(3);
                }
                if (taskParts.getCoding_status() == -1){
                    codingResultParts.setCoding_result(4);
                }
                if (taskParts.getCoding_status() == 2){
                    codingResultParts.setCoding_result(-1);
                    count++;
                }
                int index = 0;
                for (int j = 0; j < partsList.size(); j++) {
                    Map<String, Object> map = partsList.get(j);
                    int sortNumber = StringUtils.getIntegerValue(map.get("sort_number"));
                    Double codeYSteel = StringUtils.getDoubleValue(map.get("code_y_steel"));
                    Double codeXSteel = StringUtils.getDoubleValue(map.get("code_x_steel"));
                    if (sortNumber==sort_number){
                        codingResultParts.setCode_x_steel(codeXSteel);
                        codingResultParts.setCode_y_steel(codeYSteel);
                        index = j+1;
                        break;

                    }
                }
                codingResultParts.setStart_time(startTime);
                codingResultParts.setCode_sort_number(index);
                codingResultPartsService.save(codingResultParts);
            }
            //如果 count 也就是打码配置成功的数量为0 直接报工
            if (count==0){
                iicpResponseBody.setResponse_data("从中控子系统接收【接收钢板就位】没有需要打码的工件");
                iicpResponseBody.setResponse_time(DateUtils.getDate());
                log.warn(logService.formatMap("从中控子系统接收【接收钢板就位】没有需要打码的工件", atomicReference.get(), requestStr, keyFieldsMap));
                sortingCompletedStationService.stationCompletionReport(tasks.getTask_group_no(),station_no,casing_model,1);
                return iicpResponseBody;
            }

            //如果所有工件的“打码位置配置状态”都不是2（配置成功），直接调用“反馈工位分拣/打码完成”接口。
            int num = 0;
            if (taskPartsList != null && taskPartsList.size()>0){
                for (TaskParts taskParts : taskPartsList) {
                    Integer coding_status = taskParts.getCoding_status();
                    if (coding_status != 2){
                        num ++;
                    }
                }
                if (num == taskPartsList.size()){
                    iicpResponseBody.setResponse_data("从中控子系统接收【接收钢板就位】没有需要打码的工件");
                    iicpResponseBody.setResponse_time(DateUtils.getDate());
                    sortingCompletedStationService.stationCompletionReport(tasks.getTask_group_no(),station_no,casing_model,1);
                    log.warn(logService.formatMap("从中控子系统接收【接收钢板就位】没有需要打码的工件", atomicReference.get(), requestStr, keyFieldsMap));
                    return iicpResponseBody;
                }
            }
            //（7）获取与打码机的交互方式。调用stationService.getParam("coding_machine_type")。
            String codingMachineType = casingService.getParam("coding_machine_type");
            //（8）如果与打码机的交互方式为“5（http）”则按以下方式处理。
            if ("5".equals(codingMachineType)){
                //①　获取发送URL。传入“7101”，
                // 调用“调取缓存数据通用方法”获取URL，没有接口URL地址无需发送：
                // 否则从二级工位实体中获取“打码系统接口网址前缀”+获取的接口URL组成“报文发送URL”。
                String interfaceUrl = casingService.getInterfaceUrl("7101");
                String newIterUrl = casingService.getInterfaceUrl("7101");
                if (StringUtils.isEmpty(interfaceUrl)){
                    iicpResponseBody.setResponse_result(2);
                    iicpResponseBody.setResponse_data("从中控子系统接收【接收钢板就位】未配置打码系统接口URL地址,无需发送任务内容");
                    iicpResponseBody.setResponse_time(DateUtils.getDate());
//                    log.warn(logService.formatMap("从中控子系统成功【接收钢板就位】--未配置打码系统接口URL地址,无需发送任务内容", atomicReference.get(), requestStr, keyFieldsMap));
                    return iicpResponseBody;
                }
                interfaceUrl = stationByNo.getCodeContentShareFolder()+interfaceUrl;
                //②　组织报文。
                //A.	获取任务信息。根据任务编号和套料图型号从“生产任务表”获取任务信息。
                //B.	获取“工件配置打码坐标列表”。调用“获取工件打码位置列表”子方法。
                //C.	根据《分拣子系统数据接口（与打码系统）.docx》接口文档组织报文。
                // Id为uuid，name为“分拣系统发送打码任务”，timestamp为当前系统时间。data下任务编号为入参任务编号，equCode为“三级工位实体”的工位编号，
                // steelLength，steelWidth，steelThickness从任务信息中获取，partsNum为“生产任务工件列表”中“打码位置配置状态”为“-1（未打码）”的总数量。
                //外层遍历“工件配置打码坐标列表”获取工件的打码坐标，
                // 内层遍历“生产任务工件列表”组织接口报文中detailed的数据。
                // “生产任务工件列表”当前工件如果“打码位置配置状态”为“-1（未打码）”，需要组织到报文中。
                // 其中partsCode、xCode和yCode从“工件配置打码坐标列表”获取，
                // otherCode和partsSn从“生产任务工件列表”获取，
                // codingForm从B步中获取（注：“工件配置打码坐标列表”中打码显示方式为1，值为3（二维码）；
                // “工件配置打码坐标列表”
                // 中打码显示方式为2，值为1（明码）；
                // “工件配置打码坐标列表”中打码显示方式为3、4、5和6，值为2（明码+二维码））。
                //mode字段根据打码框的长从“新闪联喷码模式配置表”获取。
                /**
                 * 2024.2.20 新修改逻辑
                 * ②　组织报文。
                 * A.	获取任务信息。根据任务编号和套料图型号从“生产任务表”获取任务信息。
                 * B.	根据《分拣子系统数据接口（与打码系统）.docx》接口文档组织报文。
                 * Id为uuid，name为“分拣系统发送打码任务”，timestamp为当前系统时间。
                 * data下任务编号为入参任务编号，equCode为“三级工位实体”的工位编号，steelLength，steelWidth，steelThickness从任务信息中获取，
                 * partsNum为“生产任务工件列表”中“打码位置配置状态”为“-1（未打码）”的总数量。
                 * 外层遍历“工件配置打码坐标列表”获取工件的打码坐标，内层遍历“生产任务工件列表”组织接口报文中detailed的数据。
                 * “生产任务工件列表”当前工件如果“打码位置配置状态”为“-1（未打码）”，
                 * 需要组织到报文中。其中partsCode、xCode和yCode从“工件配置打码坐标列表”获取，
                 * otherCode和partsSn从“生产任务工件列表”获取，codingForm为工件配置打码坐标列表”中打码显示方式
                 * 打码框长度和打码框宽度从“工件配置打码坐标列表”获取。
                 * mode字段根据打码框的长度从“新闪联喷码模式配置表”获取。
                 */
                //③　发送报文到打码机系统。
//                Casings casings = casingService.findByID(casing_model);
                JSONObject sendData = new JSONObject();
                sendData.put("id", UUIDGenerator.getUUID());
                sendData.put("name", "发送打码任务");
                sendData.put("timestamp", System.currentTimeMillis());
                JSONObject data = new JSONObject();
                sendData.put("data", data);
                String localIPAndPort = PostUtil.getLocalIPAndPort();
                String ID = UUIDGenerator.getUUID();
                String sendURL = "http://" + localIPAndPort + "/clearResendRecord.do?id=" + ID;
                sendData.put("CLEAR_URL", sendURL);
                sendData.put("RESEND_URL", newIterUrl);

                data.put("taskNo", task_no);
                data.put("stationNo", station_no);
                data.put("equCode", stationL3.getStationNo());
                double steelLength = casings.getSteel_length();
                data.put("steelLength", StringUtils.roundAndConvertToString(steelLength,0));
                double steelWidth = casings.getSteel_width();
                data.put("steelWidth", StringUtils.roundAndConvertToString(steelWidth,0));
                double steelThickness = casings.getSteel_thickness();
                data.put("steelThickness", StringUtils.roundAndConvertToString(steelThickness,0));
                data.put("dxfCasingFilePath", casing_url);
                data.put("partsNum", count);
                ArrayList<LinkedHashMap<String, Object>> detailed = new ArrayList<>();
                data.put("detailed", detailed);
                data.put("taskOthers", otherObj);

                Set<Integer> addedSortNumbers = new HashSet<>();

                for (Map<String, Object> partMap : partsList) {
                    String codingForm = StringUtils.getStringValue(partMap.get("coding_form"));
                    // 确保 codingForm 转换正确

                    /*if ("2".equals(codingForm)) {
                        codingForm = "1";
                    } else if ("3".equals(codingForm) || "4".equals(codingForm) || "5".equals(codingForm) || "6".equals(codingForm)) {
                        codingForm = "2";
                    }*/

                    int sortNumber = StringUtils.getIntegerValue(partMap.get("sort_number"));

                    // 检查当前 sort_number 是否已添加过
                    if (!addedSortNumbers.contains(sortNumber)) {
                        for (TaskParts taskParts : taskPartsList) {
                            if (taskParts.getSort_number() == sortNumber && taskParts.getCoding_status() == 2) {
                                double code_x_steel = Math.round(StringUtils.getDoubleValue(partMap.get("code_x_steel")) * 100) / 100.0;
                                double code_y_steel = Math.round(StringUtils.getDoubleValue(partMap.get("code_y_steel")) * 100) / 100.0;
                                LinkedHashMap<String, Object> detailedData = new LinkedHashMap<>();
                                detailedData.put("partsCode", String.valueOf(sortNumber));
                                /**
                                 * 其中“partNo”，如果系统代码为“wuyefj”，则取“生产任务工件列表”的“others”的“工件编号”属性值，否则取“partNo”属性值。
                                 */

//                                String sysCode = stationService.getParam("sys_code");
//                                if ("wuyefj".equals(sysCode)){
//                                    JSONObject othersObject = JSONObject.parseObject(taskParts.getOthers());
//                                    detailedData.put("partNo", othersObject.getString("工件编号"));
//                                }
                                detailedData.put("partsNo", taskParts.getPart_no());
                                detailedData.put("xCode", StringUtils.getStringValue(code_x_steel));
                                detailedData.put("yCode", StringUtils.getStringValue(code_y_steel));
                                detailedData.put("length", partMap.get("length"));
                                detailedData.put("others",taskParts.getOthers());
                                detailedData.put("width", partMap.get("width"));
                                detailedData.put("otherCode", taskParts.getPlain_code_content());
                                detailedData.put("partsSn", taskParts.getGraph_code_content());
                                detailedData.put("codingForm", StringUtils.getIntegerValue(codingForm));
                                double length = Double.parseDouble(StringUtils.getStringValue(partMap.get("length")));
                                int len = (int) Math.floor(length);
                                String model = xinshanlianCodingConfigService.findModeByLength(len);
                                detailedData.put("mode", model);
                                // 添加到详细列表并记录已添加的 sort_number
                                detailed.add(detailedData);
                                addedSortNumbers.add(sortNumber);
                                break;
                            }
                        }
                    }
                }
                keyFieldsMap.put("ACTION_VIEW_CASING_PART",casing_model);
                String response_result = "0";
                String jsonString = JSON.toJSONString(sendData, SerializerFeature.WriteMapNullValue);
                JSONObject responseObject = new JSONObject();
                String code = "true";
                Map<String, Object> sendPost = new HashMap<>();
                try {
                    sendPost = PostUtil.sendPost("7101",interfaceUrl, jsonString);
                    responseObject = JSONObject.parseObject(sendPost.get("response").toString());
                    code = responseObject.getString("success");
                } catch (ConnectException e) {//表示服务器请求超时
                 //   iicpResponseBody.setResponse_result(404);
                    response_result = "404";
                    keyFieldsMap.put("error","HTTP连接不通，connect timed out，请按以下步骤排查：（1）打码系统主机是否已开机（2）打码系统是否可以访问（3）分拣系统与打码系统间网络信号是否稳定");
                    code = "false";
                } catch (SocketTimeoutException e) {//表示服务器响应的超时
                 //   iicpResponseBody.setResponse_result(404);
                    response_result = "404";
                    keyFieldsMap.put("error","HTTP连接不通，connect timed out，请按以下步骤排查：（1）打码系统主机是否已开机（2）打码系统是否可以访问（3）分拣系统与打码系统间网络信号是否稳定");
                    code = "false";
                } catch (Exception e){
                    response_result = "404";
                    //iicpResponseBody.setResponse_result(1);
                    keyFieldsMap.put("error","HTTP连接不通，connect timed out，请按以下步骤排查：（1）打码系统主机是否已开机（2）打码系统是否可以访问（3）分拣系统与打码系统间网络信号是否稳定");
                    code = "false";
                }
                keyFieldsMap.put("DETAIL","请单击“查看工件”按钮，查看该套料图工件的图形码和明码的生成规则");
                String responseStr = ("404".equals(response_result)?"_":JSON.toJSONString(responseObject, SerializerFeature.WriteMapNullValue));
                if ("true".equals(code)){
                    iicpResponseBody.setResponse_data(responseObject.getString("message"));
                    logService.formatMap("向打码系统发送【发送打码任务】发送成功", atomicReference.get(), jsonString + responseStr, keyFieldsMap);
                }else{


                    // iicpResponseBody.setResponse_data("从中控子系统接收【接收钢板就位】完成处理，出现错误");
                    iicpResponseBody.setResponse_data(responseObject.getString("message"));
                    log.error(logService.formatMap("向打码系统发送【发送打码任务】发送失败", atomicReference.get(), jsonString + responseStr, keyFieldsMap));
                    keyFieldsMap.remove("error");
                }
                return iicpResponseBody;

            }else if("3".equals(codingMachineType)){
                //如果与打码机的交互方式为“3（视觉）”，则调用“发送钢板就位信号”。
                // 入参为：
                //   二级停靠位：入参的二级停靠位。
                //   任务编号：入参的任务编号。
                //   套料图型号：入参的套料图型号。
                //   工件列表：“工件配置打码坐标列表”。
                List<PartsOfStation3> partsOfStation3List = new ArrayList<>();
                List<Part> parts = new ArrayList<>();
                List<Integer> temp = new ArrayList<>();//去重用
                partsList.forEach(p ->{
                    Integer sortNumber = StringUtils.getIntegerValue(p.get("sort_number"));
                    if(!temp.contains(sortNumber)){
                        Part part = new Part();
                        part.setCasingId(StringUtils.getStringValue(p.get("casing_id")));
                        part.setPartModel(StringUtils.getStringValue(p.get("part_model")));
                        part.setSortNumber(sortNumber);
                        parts.add(part);
                        temp.add(sortNumber);
                    }

                });
                PartsOfStation3 partsOfStation3 = new PartsOfStation3();
                partsOfStation3.setSortingStationNo3(stationL3.getStationNo());
                partsOfStation3.setParts(parts);
                partsOfStation3List.add(partsOfStation3);
                List<TaskAndParts> taskAndParts = new ArrayList<>();
                TaskAndParts taskAndParts1 = new TaskAndParts();
                taskAndParts1.setTaskNo(task_no);
                taskAndParts1.setCasingModel(casing_model);
                taskAndParts1.setPartsOfStation3List(partsOfStation3List);
                taskAndParts.add(taskAndParts1);
                startSortingService.startSorting(station_no, taskAndParts,"");
                return iicpResponseBody;
            }else {
                //（9）如果与打码机的交互方式为“其他”，则等待设计。
                //TODO
                iicpResponseBody.setResponse_result(1);
                Map<String, String> codingInteractiveMode = DictionaryCacheService.getMapByGroup("coding_interactive_mode");
                if(codingInteractiveMode!=null){
                    codingMachineType = codingInteractiveMode.get(codingMachineType);
                }

              //  iicpResponseBody.setResponse_data("从中控子系统接收【接收钢板就位】 目前与打码机的交互方式仅支持http的交互方式，暂不支持其他方式："+codingMachineType);
                iicpResponseBody.setResponse_time(DateUtils.getDate());
                log.warn(logService.formatMap("从中控子系统接收【接收钢板就位】 目前与打码机的交互方式仅支持http的交互方式，暂不支持其他方式："+codingMachineType, atomicReference.get(), requestStr, keyFieldsMap));
                return iicpResponseBody;
            }

        }catch (Exception e){
            iicpResponseBody.setResponse_result(1);
            iicpResponseBody.setResponse_data("从中控子系统接收【接收钢板就位】完成处理，出现错误");
            iicpResponseBody.setResponse_time(DateUtils.getDate());
            keyFieldsMap.put("error",StringUtils.getExceptionInfo(e));
            receiveTaskService.writeLogInfo("从中控子系统接收【接收钢板就位】完成处理，出现错误",atomicReference.get(),requestStr,iicpResponseBody,keyFieldsMap, 2,100L,e);
            //（7）从redis缓存清理已请求工件的缓存。从redis中删除key为“iicpWeb:{入参的“二级工位编号”}:returnPartInfo:*”

            return iicpResponseBody;
        }
    }

    /**
     * 8.1.4.3.1.	获取工件打码位置列表
     * @param casing_model
     * @param station
     * @return
     */
    public List<Map<String,Object>> getPartsList(String casing_model,Station  station,String task_no){
        List<Map<String,Object>> taskPartsList = new ArrayList<>();
        //（1）获取套料图数据。根据套料图型号从“套料图表”获取。
        Casings casings = casingService.findByID(casing_model);
        //（2）根据打码顺序获取处理后的工件打码位置列表。
        //①　获取打码顺序。调用stationService.getParam("code_order")。
        String codeOrder = casingService.getParam("code_order");

        //②　获取工件打码位置列表。
        // 根据入参的套料图型号，通过“套料图工件表”、“套料图工件打码位置表”和“工件尺寸类型配置表”联表内联查询，获取工件打码位置列表。
        List<Map<String,Object>> mapList =  casingPartCodingsService.getPartCodingList(casing_model,task_no);
        //打码顺序为“1（从上到下并从左到右）”，
        // 首先根据“基于钢板的打码位置中心点Y坐标”正序排序，其次根据“基于工件的打码位置中心点X坐标”正序排序，
        // 并返回工件打码位置列表。
        if("1".equals(codeOrder)){
            taskPartsList = mapList.stream().sorted(Comparator.comparingDouble(ListMapSortUtils::comparingByCodeSteelY).thenComparingDouble(ListMapSortUtils::comparingByCodeSteelX)).collect(Collectors.toList());

        }
        //打码顺序为“2（从左到右并从上到下）”，
        // 首先根据“基于工件的打码位置中心点X坐标”正序排序，其次“基于钢板的打码位置中心点Y坐标”正序排序，
        // 并返回工件打码位置列表。
        if("2".equals(codeOrder)){
            taskPartsList = mapList.stream().sorted(Comparator.comparingDouble(ListMapSortUtils::comparingByCodeSteelX).thenComparingDouble(ListMapSortUtils::comparingByCodeSteelY)).collect(Collectors.toList());
        }
        //打码顺序为“3（从下到上并从左到右）”，
        // 首先根据“基于钢板的打码位置中心点Y坐标”倒序排序，其次根据“基于工件的打码位置中心点X坐标”正序排序，
        // 并返回工件打码位置列表。
        if("3".equals(codeOrder)){
            taskPartsList = mapList.stream().sorted(Comparator.comparingDouble(ListMapSortUtils::comparingByCodeSteelY).reversed().thenComparingDouble(ListMapSortUtils::comparingByCodeSteelX)).collect(Collectors.toList());
        }
        //打码顺序为“4（从左到右并从下到上）”，
        // 首先根据“基于工件的打码位置中心点X坐标”正序排序，其次根据“基于钢板的打码位置中心点Y坐标”倒序排序，
        // 并返回工件打码位置列表。
        if("4".equals(codeOrder)){
            Collections.sort(mapList, new Comparator<Map<String, Object>>() {
                @Override
                public int compare(Map<String, Object> o1, Map<String, Object> o2) {
                    int compare = Double.compare(StringUtils.getDoubleValue(o1.get("code_x_steel")), StringUtils.getDoubleValue(o2.get("code_x_steel")));
                    if (compare!=0){
                        return compare;
                    }else {
                        return Double.compare(StringUtils.getDoubleValue(o2.get("code_y_steel")), StringUtils.getDoubleValue(o1.get("code_y_steel")));
                    }
                }
            });
            taskPartsList = mapList;

        }
        //打码顺序为“5（从右到左并从上到下）”，
        // 首先根据“基于工件的打码位置中心点X坐标”倒序排序，其次根据“基于钢板的打码位置-中心点Y坐标”正序排序，
        // 并返回工件打码位置列表。
        if("5".equals(codeOrder)){
            taskPartsList = mapList.stream().sorted(Comparator.comparingDouble(ListMapSortUtils::comparingByCodeSteelX).reversed().thenComparingDouble(ListMapSortUtils::comparingByCodeSteelY)).collect(Collectors.toList());
        }
        //打码顺序为“6（从右到左并从下到上）”，
        // 首先根据“基于工件的打码位置中心点X坐标”倒序排序，其次根据“基于钢板的打码位置中心点Y坐标”倒序排序，
        // 并返回工件打码位置列表。
        if("6".equals(codeOrder)){
            Collections.sort(mapList, new Comparator<Map<String, Object>>() {
                @Override
                public int compare(Map<String, Object> o1, Map<String, Object> o2) {
                    int compare = Double.compare(StringUtils.getDoubleValue(o2.get("code_x_steel")), StringUtils.getDoubleValue(o1.get("code_x_steel")));
                    if (compare!=0){
                        return compare;
                    }else {
                        return Double.compare(StringUtils.getDoubleValue(o2.get("code_y_steel")), StringUtils.getDoubleValue(o1.get("code_y_steel")));
                    }
                }
            });
            taskPartsList = mapList;
        }

        if("9".equals(codeOrder)){
            //TODO
            log.warn(logService.formatMap("从中控子系统【接收分拣任务开始信号】--自动打码暂不支持当前打码顺序排序",station.getStationNoL1(), null,null));
        }

        //打码顺序为“10（Y方向递增）”，根据“基于工件的打码位置中心点Y坐标”正序排序并返回工件打码位置列表。
        if("10".equals(codeOrder)){
            taskPartsList = mapList.stream().sorted(Comparator.comparingDouble(ListMapSortUtils::comparingByCodeSteelY)).collect(Collectors.toList());
        }

        //打码顺序为“11（X方向递增）”，根据“基于工件的打码位置中心点X坐标”正序排序并返回工件打码位置列表。
        if("11".equals(codeOrder)){
            taskPartsList = mapList.stream().sorted(Comparator.comparingDouble(ListMapSortUtils::comparingByCodeSteelX)).collect(Collectors.toList());
        }

        //（3）工位坐标原点位置。根据入参工位实体中“工位坐标原点位置”获取。
        int originPosition = station.getOriginPosition();
        //（4）如果工位坐标原点为“0（左上角）”，返回工件打码位置列表。
        if (0==originPosition){
            return taskPartsList;
        }else {
            //（5）如果工位坐标原点不为“0（左上角）”，则根据钢板原点转换工件打码位置坐标。
            //遍历工件打码位置列表。调用“ReturnPartService”类中的“coordConvert”进行转换坐标，转换完成后返回工件打码位置坐标列表。
            //注：转换坐标入参X坐标和Y坐标为当前工件信息，钢板长宽为第（1）步获取，工位坐标原点为第（3）步获取，其他字段为空
            for (Map<String, Object> map : taskPartsList) {
                Double codeXSteel = StringUtils.getDoubleValue(map.get("code_x_steel"));
                Double codeYSteel = StringUtils.getDoubleValue(map.get("code_y_steel"));
                double[] doubles = returnPartService.coordConvert(codeXSteel, codeYSteel, casings.getSteel_length(), casings.getSteel_width(), originPosition, 0, null);
                map.put("code_x_steel", doubles[0]);
                map.put("code_y_steel", doubles[1]);
            }
        }
        return taskPartsList;
    }


}

