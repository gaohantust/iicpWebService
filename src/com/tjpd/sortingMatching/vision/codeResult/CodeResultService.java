package com.tjpd.sortingMatching.vision.codeResult;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.coding.codingResultParts.domain.CodingResultParts;
import com.tjpd.coding.codingResultParts.service.CodingResultPartsService;
import com.tjpd.coding.codingResults.dao.CodingResultsDao;
import com.tjpd.coding.codingResults.domain.CodingResults;
import com.tjpd.coding.codingResults.service.CodingResultsService;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.system.service.DictionaryService;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.IicpLock;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.platform.util.excel.Column;
import com.tjpd.platform.util.excel.ExportExcel;
import com.tjpd.setting.partSizeType.domain.PartSizeType;
import com.tjpd.setting.partSizeType.service.PartSizeTypeService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.PalletPreAllocatePartHistories.service.PalletPreAllocatePartHistoriesService;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskPartsService;
import com.tjpd.sortingMatching.ccs.startSortTask.servive.StartSortTaskService;
import com.tjpd.sortingMatching.gotPositionNotReturnResult.domain.GotPositionNotReturnResult;
import com.tjpd.sortingMatching.gotPositionNotReturnResult.service.GotPositionNotReturnResultService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.domain.PalletPreAllocatePartRealtimes;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.virtualPalletParts.domain.VirtualPalletParts;
import com.tjpd.sortingMatching.virtualPalletParts.service.VirtualPalletPartsService;
import com.tjpd.sortingMatching.virtualPallets.service.VirtualPalletsService;
import com.tjpd.sortingMatching.vision.finishSorting.FinishSortingService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpServletResponse;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

@Service
public class CodeResultService {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(CodeResultService.class);//新增
    private final LogService logService = new LogService();

    @Autowired
    private StandardPartsService standardPartsService;
    @Autowired
    private StationService stationService;
    @Autowired
    private CodingResultsService codingResultsService;
    @Autowired
    private CodingResultPartsService codingResultPartsService;
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    @Autowired
    private PalletPreAllocatePartHistoriesService palletPreAllocatePartHistoriesService;
    @Autowired
    private DictionaryService dictionaryService;
    @Autowired
    private VirtualPalletPartsService virtualPalletPartsService;
    @Autowired
    private VirtualPalletsService virtualPalletsService;
    @Autowired
    private FinishSortingService finishSortingService;
    @Autowired
    private StartSortTaskService startSortTaskService;
    @Autowired
    private GotPositionNotReturnResultService gotPositionNotReturnResultService;
    @Autowired
    private CodingResultsDao codingResultsDao;
    @Autowired
    private IicpLock iicpLock;
    @Autowired
    private PartSizeTypeService partSizeTypeService;
    @Autowired
    private ReceiveTaskPartsService receiveTaskPartsService;

    /*
     *  8.4.7.接收工件打码结果
     * 入参： jsonObject  报文对象，
     *       fileName 打码内容文件名称
     * */
    public Map<String, Object> saveCodeResult(JSONObject jsonObject, String fileName, AtomicReference<String> atomicReference, AtomicReference<Map<String, Object>> keyFieldMap) {
        Map<String, Object> returnMap = new HashMap<>();
        Date date = new Date();
        AtomicReference<String> logStationNo = new AtomicReference<String>("XTJK");
        String logMsg = "";
        Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
        String logRequestString = JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue);
        Long request_file_time = jsonObject.getLong("request_file_time");
        try {
            //数据校验方法
            IicpResponseBody iicpResponseBody = saveCodeResultValidation(jsonObject, fileName, logStationNo, keyFieldsMap, returnMap);
            keyFieldsMap = (LinkedHashMap<String, Object>) iicpResponseBody.getResponse_data();
            keyFieldMap.set(keyFieldsMap);

            String visionInterfaceType = stationService.getParam("vision_interface_type");
            //如果不是HTTP交互
            if(!"1".equals(visionInterfaceType)) {
                keyFieldsMap.put("vision_interface_type","共享文件夹");
            }else {
                keyFieldsMap.put("vision_interface_type","HTTP");
            }


            if (iicpResponseBody.getResponse_result().equals("0")) {
                //工件型号
                String part_model = jsonObject.getString("part_model");
                //工位编号，三级工位
                String station = jsonObject.getString("station");
                Station stationL3 = stationService.getStationByNo(station);
                logStationNo.set(stationL3.getStationNoL1());
                atomicReference.set(stationL3.getStationNoL1());
                keyFieldsMap.put("STATION_NO2", stationL3.getParentId());
                //打码结果，0打码失败，1打码成功，2异常报警
                String coding_result = jsonObject.getString("coding_result");
                //打码内容
                String qr_code = jsonObject.getString("qr_code");
                //明码打码内容
                String plain_code_content = jsonObject.getString("plain_code_content");
                //工件序号
                String sort_no = jsonObject.getString("sort_no");
                //工位编号,停靠位
                String steel_station = jsonObject.getString("steel_station");
                //钢板编号，即任务编号task_no
                String steel_no = jsonObject.getString("steel_no");
                //接收切割前打码结果
                if (StringUtils.isNotEmpty(steel_no)) {
                    try {
                        iicpLock.taskLock(steel_no);
                        //(1)获取工位实体。根据入参的“steel_station”调用“BaseService”类的“getStationByNo”获取工位实体。
                        Station stationEntity = stationService.getStationByNo(steel_station);
                        //1)处理任务编号。如果任务编号中包含“$”字符，将获取“$”字符之前的数据为任务编号。
                        if (steel_no.contains("$")) {
                            int index = steel_no.indexOf("$");
                            steel_no = steel_no.substring(0, index);
                        }

                        CodingResults codingResults = codingResultsService.findByField("task_no", steel_no);
                        String codingResultsId = codingResults.getId();
                        //查询打码结果工件表
                        CodingResultParts codingResultPart = codingResultPartsService.findByParams(codingResultsId, part_model, sort_no);
                        if (codingResultPart == null) {
                            codingResultPart = new CodingResultParts();
                            codingResultPart.setId(UUIDGenerator.getUUID());
                        }
                        //更新“打码结果工件表”
                        codingResultPart.setStation_no3(station);
                        codingResultPart.setEnd_time(new Date());
                        codingResultPart.setPart_model(part_model);
                        codingResultPart.setSort_number(Integer.valueOf(sort_no));
                        codingResultPart.setCoding_result(Integer.parseInt(coding_result));
                        // codingResultPart.setGraph_code_content(qr_code);
                        // codingResultPart.setPlain_code_content(plain_code_content);
                        codingResultPartsService.save(codingResultPart);
                        //更新“打码结果基础表”中的结束时间。
                        codingResults.setEnd_time(new Date());
                        codingResultsService.save(codingResults);
                        //4)修改“虚拟托盘工件表”中打码状态。如果是否虚拟钢板为true，更新“虚拟托盘工件表”打码状态。

                        boolean isVirtualSteel = stationEntity.getIsVirtualSteel();
                        String task_no = steel_no;
                        int sort_number = Integer.parseInt(sort_no);
                        String subPalletNo = "";
                        int subPalletSortNumber = 0;
                        if (isVirtualSteel) {
                            VirtualPalletParts virtualPalletParts = virtualPalletPartsService.getByVirtualPalletIdAndNewSortNumber(steel_no, sort_number);
                            virtualPalletParts.setCoding_status(Integer.parseInt(coding_result));
                            virtualPalletPartsService.save(virtualPalletParts);
                            task_no = virtualPalletParts.getTask_no();
                            sort_number = virtualPalletParts.getSort_number();
                            subPalletNo = virtualPalletParts.getSub_pallet_no();
                            subPalletSortNumber = virtualPalletParts.getSub_pallet_sort_number();
                        }

                        //5)根据入参批次号和入参工件序号从“虚拟托盘工件表”中获取任务号和原钢板上的工件序号。
                        //修改“托盘预分配工件实时表”中打码状态。
                        // 根据任务号和原钢板上的工件序号修改“托盘预分配工件实时表”中“打码状态”为入参“（coding_result为1则值为1，coding_result不为1则值为2）”
                        PalletPreAllocatePartRealtimes realtimes = palletPreAllocatePartRealtimesService.getByTaskNoAndSortNo(task_no, sort_number);
                        if (realtimes != null) {
                            realtimes.setCode_status(Integer.parseInt(coding_result) == 1 ? 1 : 2);
                            palletPreAllocatePartRealtimesService.save(realtimes);
                        }
                        //
                        String requestId = StringUtils.getRequestId(stationEntity, steel_no, Integer.parseInt(sort_no), null);
                        GotPositionNotReturnResult gotPositionNotReturnResult = gotPositionNotReturnResultService.findByID(requestId);
                        if (gotPositionNotReturnResult != null) {
                            gotPositionNotReturnResultService.delete(gotPositionNotReturnResult.getId());
                        }

                        //7)修改“生产任务子表”打码结果。根据任务编号和工件序号修改“生产任务子表”中打码结果为入参打码结果。
                        // receiveTaskPartsService.updateByTaskNoAndSortNumber(steel_no, Integer.parseInt(sort_no), coding_result);
                        receiveTaskPartsService.updateByTaskNoAndPartModel(steel_no, sort_number, coding_result);
                        //7)调用“发送结束分拣钢板信号”公共方法。
                        //根据工件序号和批次号从“虚拟托盘工件表”中获取子托盘编号和子托盘顺序号。
                        //task_no：批次号。
                        //station_no：工位编号。
                        //station_type：工位类型。
                        //endSortingType：结束方式（1）。
                        //sub_pallet_no：子托盘编号。
                        //sub_pallet_sort_number：子托盘顺序号。
                        startSortTaskService.endSortingDispose(steel_no, steel_station, stationEntity.getStationTypeL1(), 1, "", subPalletNo, subPalletSortNumber);
                    } finally {
                        iicpLock.unTaskLock(steel_no);
                    }

                } else {     //接收切割后打码结果
                    PalletPreAllocatePartRealtimes partRealtimes = null;
                    if (StringUtils.isEmpty(qr_code) && StringUtils.isEmpty(plain_code_content)) {
                        logMsg = "从视觉子系统接收【接收工件打码结果】图形码内容与明码内容都是空";
                        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
                        linkedHashMap.put("qr_code", qr_code);
                        linkedHashMap.put("plain_code_content", plain_code_content);
                        linkedHashMap.put("part_model", part_model);
                        returnMap.put("response_result", "3");
                        returnMap.put("response_data", logMsg);
                        log.error(logService.formatMap(logMsg, logStationNo.get(), JSON.toJSONString(jsonObject) + JSONObject.toJSONString(returnMap), keyFieldsMap));
                        return returnMap;
                    }

                    /*
                    如果入参的二维码打码内容不为空，则根据二维码打码内容和工件型号从“托盘预分配工件实时表”获取“状态”为1（已分拣），
                    “打码状态”为0（未打码）的按分拣顺序号正序排序的第一条工件信息。如果入参的二维码打码内容为空、明码内容不为空，
                    则根据明码内容和工件型号，则根据工件型号从“托盘预分配工件实时表”获取状态为1（已分拣），
                    “打码状态”为0（未打码）的按分拣顺序号正序排序的第一条工件信息。如果入参的二维码打码内容、明码内容都不为空，
                    则根据二维码打码内容工件型号从“托盘预分配工件实时表”获取状态为1（已分拣），“打码状态”为0（未打码）的按分拣顺序号正序排序的第一条工件信息。
                    以上三个条件查询如果数据为空，则再从“托盘预分配工件历史表”获取。
                    */
                    partRealtimes = palletPreAllocatePartRealtimesService.findByCodeContentAndStatus(qr_code, plain_code_content, 1, part_model);
                    if (partRealtimes == null) {
                        partRealtimes = palletPreAllocatePartHistoriesService.findByCodeContentAndStatus(qr_code, plain_code_content, 1, part_model);
                    }
//                VirtualPalletParts virtualPalletParts = null;
//                if (sort_no!=null&&steel_no!=null){
//                    virtualPalletParts = virtualPalletPartsService.getByVirtualPalletIdAndNewSortNumber(steel_no, Integer.valueOf(sort_no));
//                }
//                if (virtualPalletParts!=null){
//                    virtualPalletParts.setCoding_status(Integer.parseInt(coding_result));
//                    virtualPalletPartsService.save(virtualPalletParts);
//                    VirtualPallets virtualPallets = virtualPalletsService.findByID(virtualPalletParts.getVirtual_pallet_id());
//                    virtualPallets.setEnd_time(new Date());
//                    virtualPalletsService.save(virtualPallets);
//                }
                    if (partRealtimes != null) {
                        String task_no = partRealtimes.getTask_no();
                        keyFieldsMap.put("TASK_NO", task_no);
                        keyFieldsMap.put("CASING_MODEL", partRealtimes.getCasing_model());
                        //获取打码结果基础表ID
                        CodingResults codingResults = codingResultsService.findByField("task_no", task_no);
                        if (codingResults == null) {
                            logMsg = "从视觉子系统接收【接收工件打码结果】异常";
                            keyFieldsMap.put("error", "未找到需要保存结果的打码工件，请检查该工件是否已进行打码");
                            keyFieldsMap.put("SPENT", (new Date().getTime() - (request_file_time == null ? date.getTime() : request_file_time)) + "ms");
                            returnMap.put("response_result", "3");
                            returnMap.put("response_data", logMsg);
                            log.error(logService.formatMap(logMsg, logStationNo.get(), JSON.toJSONString(jsonObject) + JSONObject.toJSONString(returnMap), keyFieldsMap));
                            return returnMap;
                        }
                        String codingResultsId = codingResults.getId();
                        int sort_number = partRealtimes.getSort_number();
                        keyFieldsMap.put("SORT_NUMBER", sort_number);
                        //插入“打码结果工件表”
                        // CodingResultParts codingResultParts = codingResultPartsService.findBySortNumber(qr_code, part_model, partRealtimes.getSort_number(), partRealtimes.getPart_no(), -1, codingForm);
                        CodingResultParts codingResultParts = codingResultPartsService.findByCodingResultIdAndSortNumber(codingResultsId, sort_number, -1);
                        if (codingResultParts != null) {
                            codingResultParts.setStation_no3(station);
                            codingResultParts.setEnd_time(new Date());
                            codingResultParts.setPart_model(part_model);
                            codingResultParts.setSort_number(partRealtimes.getSort_number());
                            codingResultParts.setPart_no(partRealtimes.getPart_no());
                            codingResultParts.setCoding_result(Integer.parseInt(coding_result));
                            codingResultParts.setGraph_code_content(qr_code);
                            codingResultParts.setPlain_code_content(plain_code_content);
                            codingResultPartsService.save(codingResultParts);
                        } else {
                            logMsg = "从视觉子系统接收【接收工件打码结果】异常";
                            keyFieldsMap.put("error", "未找到需要保存结果的打码工件，请检查该工件是否已进行打码");
                            keyFieldsMap.put("SPENT", (new Date().getTime() - (request_file_time == null ? date.getTime() : request_file_time)) + "ms");
                            returnMap.put("response_result", "3");
                            returnMap.put("response_data", logMsg);
                            log.error(logService.formatMap(logMsg, logStationNo.get(), JSON.toJSONString(jsonObject) + JSONObject.toJSONString(returnMap), keyFieldsMap));
                            return returnMap;
                        }


                        /**
                         * 4)	修改“托盘预分配工件实时表”中打码状态。根据第1）步获取的工件信息id，
                         * 修改“托盘预分配工件实时表”中“打码状态”为入参“（coding_result为1则值为1，coding_result不为1则值为2）”。
                         */
                        partRealtimes.setCode_status(Integer.parseInt(coding_result) == 1 ? 1 : 2);
                        palletPreAllocatePartRealtimesService.save(partRealtimes);
                        /**
                         * 5)	修改“生产任务子表”的打码结果。
                         * 根据“工件信息”中的任务编号和工件型号修改“生产任务子表”中“打码结果”为“-1 未打码”的“工件结果”属性值为（入参的“打码结果”为“0 打码失败”或“2 异常报警”则值为0，否则为1）。
                         */
                        receiveTaskPartsService.updateByTaskNoAndPartModel(partRealtimes.getTask_no(), sort_number, coding_result);
                    } else {
                        logMsg = "从视觉子系统接收【接收工件打码结果】异常";
                        keyFieldsMap.put("error", "未获取到预分配实时数据");
                        returnMap.put("response_result", "3");
                        returnMap.put("response_data", logMsg);
                        log.error(logService.formatMap(logMsg, logStationNo.get(), logRequestString + JSONObject.toJSONString(returnMap), keyFieldsMap));
                        return returnMap;
                    }
                }
                logMsg = "从视觉子系统接收【接收工件打码结果】" + ("1".equals(coding_result) ? "打码成功" : "打码失败"); //打码结果，0打码失败，1打码成功，2异常报警
                keyFieldsMap.put("SPENT", (new Date().getTime() - (request_file_time == null ? date.getTime() : request_file_time)) + "ms");
                returnMap.put("response_result", "1".equals(coding_result)?"0":"3");
                returnMap.put("response_data", logMsg);
                log.info(logService.formatMap(logMsg, logStationNo.get(), logRequestString + JSONObject.toJSONString(returnMap), keyFieldsMap));
                return returnMap;
            }


        } catch (Exception e) {
            keyFieldsMap.put("error", StringUtils.getExceptionInfo(e));
            keyFieldsMap.put("SPENT", (new Date().getTime() - (request_file_time == null ? date.getTime() : request_file_time)) + "ms");
            log.error(logService.formatMap("从视觉子系统接收【接收工件打码结果】异常", logStationNo.get(), "", keyFieldsMap));
            returnMap.put("response_result", "3");
            returnMap.put("response_data", logMsg);
            return returnMap;
        }

        return returnMap;
    }

    public IicpResponseBody saveCodeResultValidation(JSONObject jsonObject, String fileName, AtomicReference<String> logStationNo,
                                                     Map<String, Object> keyFieldsMap, Map<String, Object> returnMap) {

        String logMsg = "从视觉子系统成功接收【接收工件打码结果】";
        String logRequestString = JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue);
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        iicpResponseBody.setResponse_result(0);

        //工件型号
        String part_model = jsonObject.getString("part_model");
        //工位编号，三级工位
        String station = jsonObject.getString("station");
        //打码结果，0打码失败，1打码成功，2异常报警
        String coding_result = jsonObject.getString("coding_result");
        //打码时间
        String coding_time = jsonObject.getString("coding_time");
        //打码内容
        String qr_code = jsonObject.getString("qr_code");
        String plain_code_content = jsonObject.getString("plain_code_content");
        //工件序号
        String sort_no = jsonObject.getString("sort_no");
        //工位编号,停靠位
        String steel_station = jsonObject.getString("steel_station");
        //钢板编号，即任务编号task_no
        String steel_no = jsonObject.getString("steel_no");
        //套料图型号
        String model = jsonObject.getString("model");
        //工件SN号
        String part_no = jsonObject.getString("part_no");

        keyFieldsMap.put("MODULE", "打码");
        keyFieldsMap.put("STATION_NO3", station);
        keyFieldsMap.put("PART_MODEL", part_model);
        keyFieldsMap.put("FILE", fileName);


        if (StringUtils.isEmpty(station)) {
            iicpResponseBody.setResponse_result(1);

            logMsg = "从视觉子系统接收【接收工件打码结果】打码工位编号（station）不能为空";
            returnMap.put("response_result", "3");
            returnMap.put("response_data", logMsg);
            log.error(logService.formatMap(logMsg, logStationNo.get(), logRequestString + JSONObject.toJSONString(returnMap), keyFieldsMap));
            return iicpResponseBody;
        }

        if (StringUtils.isEmpty(steel_station)) {
            iicpResponseBody.setResponse_result(1);

            logMsg = "从视觉子系统接收【接收工件打码结果】打码钢板工位号（steel_station）不能为空";
            returnMap.put("response_result", "3");
            returnMap.put("response_data", logMsg);
            log.error(logService.formatMap(logMsg, logStationNo.get(), logRequestString + JSONObject.toJSONString(returnMap), keyFieldsMap));
            return iicpResponseBody;
        }

        //验证“工位编号”是否存在。
        Station stationByNo = stationService.getStationByNo(station);
        if (stationByNo == null) {
            iicpResponseBody.setResponse_result(1);
            logMsg = "视觉子系统【发送打码结果】工位编号（station）在分拣系统不存在";
            returnMap.put("response_result", "3");
            returnMap.put("response_data", logMsg);
            log.error(logService.formatMap(logMsg, logStationNo.get(), logRequestString + JSONObject.toJSONString(returnMap), keyFieldsMap));
            return iicpResponseBody;
        }
        logStationNo.set(stationByNo.getStationNoL1());
        int stationTypeL1 = stationByNo.getStationTypeL1();
        if (stationTypeL1 != 1601 && stationTypeL1 != 1602 && stationTypeL1 != 1603) {
            iicpResponseBody.setResponse_result(1);
            logMsg = "从视觉子系统接收【接收工件打码结果】打码工位编号（station）应为打码工位";
            returnMap.put("response_result", "3");
            returnMap.put("response_data", logMsg);
            log.error(logService.formatMap(logMsg, logStationNo.get(), logRequestString + JSONObject.toJSONString(returnMap), keyFieldsMap));
            return iicpResponseBody;
        }

        if (StringUtils.isEmpty(part_model)) {
            logMsg = "从视觉子系统接收【接收工件打码结果】工件型号（part_model）不能为空";
            iicpResponseBody.setResponse_result(1);
            returnMap.put("response_result", "3");
            returnMap.put("response_data", logMsg);
            log.error(logService.formatMap(logMsg, logStationNo.get(), logRequestString + JSONObject.toJSONString(returnMap), keyFieldsMap));
            return iicpResponseBody;
        }
        StandardParts standardParts = standardPartsService.findByField("part_model", part_model);
        if (null == standardParts) {
            logMsg = "从视觉子系统接收【接收工件打码结果】工件型号（part_model）不存在";
            iicpResponseBody.setResponse_result(1);
            returnMap.put("response_result", "3");
            returnMap.put("response_data", logMsg);
            log.error(logService.formatMap(logMsg, logStationNo.get(), logRequestString + JSONObject.toJSONString(returnMap), keyFieldsMap));
            return iicpResponseBody;
        }

        List<PartSizeType> partSizeTypeList = partSizeTypeService.findListByField("sizeTypeNo", standardParts.getSize_type_no());
        if (partSizeTypeList != null && partSizeTypeList.size() > 0) {
            for (PartSizeType partSizeType : partSizeTypeList) {
                if (1 == partSizeType.getStatus()) {
                    keyFieldsMap.put("SIZE_TYPE_NO", partSizeType.getSizeTypeName());
                    break;
                }
            }
        }
        if (stationByNo.getStatus() == 0) {
            iicpResponseBody.setResponse_result(1);
            logMsg = "从视觉子系统接收【接收工件打码结果】打码工位编号（station）已禁用";
            returnMap.put("response_result", "3");
            returnMap.put("response_data", logMsg);
            log.error(logService.formatMap(logMsg, logStationNo.get(), logRequestString + JSONObject.toJSONString(returnMap), keyFieldsMap));
            return iicpResponseBody;
        }


        if (StringUtils.isEmpty(coding_result)) {
            iicpResponseBody.setResponse_result(1);
            logMsg = "从视觉子系统接收【接收工件打码结果】打码结果（coding_result）不能为空";
            returnMap.put("response_result", "3");
            returnMap.put("response_data", logMsg);
            log.error(logService.formatMap(logMsg, logStationNo.get(), logRequestString + JSONObject.toJSONString(returnMap), keyFieldsMap));
            return iicpResponseBody;
        }
        Integer codingResult = null;
        try {
            codingResult = Integer.parseInt(coding_result);
        } catch (NumberFormatException e) {
            e.printStackTrace();
            iicpResponseBody.setResponse_result(1);
            logMsg = "从视觉子系统接收【接收工件打码结果】报文格式错误";
            returnMap.put("response_result", "3");
            returnMap.put("response_data", logMsg);
            log.error(logService.formatMap(logMsg, logStationNo.get(), logRequestString + JSONObject.toJSONString(returnMap), keyFieldsMap));
            return iicpResponseBody;
        }


        List<Map<String, Object>> dic = dictionaryService.findDicSub(coding_result, "coding_result");
        if (!dic.isEmpty()) {
            keyFieldsMap.put("CODING_RESULT", StringUtils.getStringValue(dic.get(0).get("name")));
        }

        if (StringUtils.isEmpty(coding_time)) {
            iicpResponseBody.setResponse_result(1);
            logMsg = "从视觉子系统接收【接收工件打码结果】打码时间（coding_time）不能为空";
            returnMap.put("response_result", "3");
            returnMap.put("response_data", logMsg);
            log.error(logService.formatMap(logMsg, logStationNo.get(), logRequestString + JSONObject.toJSONString(returnMap), keyFieldsMap));
            return iicpResponseBody;
        }


        if (stationByNo.getStationTypeL1() != Global.stationType_1601 && StringUtils.isEmpty(qr_code) && StringUtils.isEmpty(plain_code_content)) {
            iicpResponseBody.setResponse_result(1);
            logMsg = "从视觉子系统接收【接收工件打码结果】二维码打码内容（qr_code）和明码打码内容（plain_code_content）不能同时为空";
            returnMap.put("response_result", "3");
            returnMap.put("response_data", logMsg);
            log.error(logService.formatMap(logMsg, logStationNo.get(), logRequestString + JSONObject.toJSONString(returnMap), keyFieldsMap));
            return iicpResponseBody;
        }

        //根据打码方式添加不同的关键字
/*        String codeForm = stationService.getParam("coding_form");
        if ("2".equals(codeForm)) {
            keyFieldsMap.put("PLAIN_CODE_CONTENT", qr_code);
        } else {
            keyFieldsMap.put("GRAPH_CODE_CONTENT", qr_code);
        }*/


        if (StringUtils.isEmpty(part_model)) {
            iicpResponseBody.setResponse_result(1);
            logMsg = "视觉子系统【发送打码结果】工件型号（part_model）不能为空";
            returnMap.put("response_result", "3");
            returnMap.put("response_data", logMsg);
            log.error(logService.formatMap(logMsg, logStationNo.get(), logRequestString + JSONObject.toJSONString(returnMap), keyFieldsMap));
            return iicpResponseBody;
        }
        //验证工件型号是否存在
        StandardParts standardPart = standardPartsService.findByID(part_model);
        if (standardPart == null) {
            iicpResponseBody.setResponse_result(1);
            logMsg = "从视觉子系统接收【接收工件打码结果】工件型号（part_model）不存在";
            returnMap.put("response_result", "3");
            returnMap.put("response_data", logMsg);
            log.error(logService.formatMap(logMsg, logStationNo.get(), logRequestString + JSONObject.toJSONString(returnMap), keyFieldsMap));
            return iicpResponseBody;
        }

        //验证“打码结果”是否正确
        if (!"0".equals(coding_result) && !"1".equals(coding_result) && !"2".equals(coding_result)) {
            iicpResponseBody.setResponse_result(1);
            logMsg = "从视觉子系统接收【接收工件打码结果】打码结果（coding_result）不正确，打码结果为0(打码失败)、1(打码成功)、2(异常报警)";
            returnMap.put("response_result", "3");
            returnMap.put("response_data", logMsg);
            log.error(logService.formatMap(logMsg, logStationNo.get(), logRequestString + JSONObject.toJSONString(returnMap), keyFieldsMap));
            return iicpResponseBody;
        }
        if (StringUtils.isNotEmpty(steel_no)) { //钢板编号为任务编号。如果任务编号不为空，为切割前打码结果
            if (StringUtils.isEmpty(steel_no)) {
                iicpResponseBody.setResponse_result(1);
                logMsg = "视觉子系统【发送打码结果】任务编号（task_no）不能为空";
                returnMap.put("response_result", "3");
                returnMap.put("response_data", logMsg);
                log.error(logService.formatMap(logMsg, logStationNo.get(), logRequestString + JSONObject.toJSONString(returnMap), keyFieldsMap));
                return iicpResponseBody;
            }
            keyFieldsMap.put("task_no", steel_no);
            if (StringUtils.isEmpty(model)) {
                iicpResponseBody.setResponse_result(1);
                logMsg = "视觉子系统【发送打码结果】套料图型号（model）不能为空";
                returnMap.put("response_result", "3");
                returnMap.put("response_data", logMsg);
                log.error(logService.formatMap(logMsg, logStationNo.get(), logRequestString + JSONObject.toJSONString(returnMap), keyFieldsMap));
                return iicpResponseBody;
            }
            keyFieldsMap.put("CASING_MODEL", model);
            if (StringUtils.isEmpty(sort_no)) {
                iicpResponseBody.setResponse_result(1);
                logMsg = "视觉子系统【发送打码结果】工件序号（sort_no）不能为空";
                returnMap.put("response_result", "3");
                returnMap.put("response_data", logMsg);
                log.error(logService.formatMap(logMsg, logStationNo.get(), logRequestString + JSONObject.toJSONString(returnMap), keyFieldsMap));
                return iicpResponseBody;
            }
        }

        keyFieldsMap.put("SORT_NUMBER", sort_no);
        iicpResponseBody.setResponse_result(0);
        iicpResponseBody.setResponse_data(keyFieldsMap);
        returnMap.put("response_result", "0");
        returnMap.put("response_data", logMsg);
        return iicpResponseBody;
    }

    public String getPartCodingList(QueryCondition condition, boolean needPage) {
        Page<Map<String, Object>> partCodingList = codingResultsDao.getPartCodingList(condition, needPage);
        return partCodingList.toJson();
    }

    public void exportCode(QueryCondition queryCondition, HttpServletResponse response) {
        //JSONArray data = jsonObject.getJSONArray("data");
        Page<Map<String, Object>> partCodingList = codingResultsDao.getPartCodingList(queryCondition, false);
        List<Map<String, Object>> data = partCodingList.getData();
        List<Map<String, Object>> datas = new ArrayList<>();
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        if (null != data && data.size() > 0) {
            for (int i = 0; i < data.size(); i++) {
                Map<String, Object> objectMap = data.get(i);
                Date start_timeStr = (Date) objectMap.get("start_time");
                Date end_timeStr = (Date) objectMap.get("end_time");
                if (start_timeStr != null) {
                    // 使用 SimpleDateFormat 格式化 Date 对象
                    String formattedStartTime = simpleDateFormat.format(start_timeStr);
                    objectMap.put("start_time", formattedStartTime);
                }
                if (end_timeStr != null) {
                    String formattedStartTime = simpleDateFormat.format(end_timeStr);
                    objectMap.put("end_time", formattedStartTime);
                }
                // 将JSONObject转换为Map
                //Map<String, Object> map = JSON.parseObject(objectMap.toJSONString(), Map.class);
                datas.add(objectMap);
            }
        }
        String title = "工件打码结果查询统计表";
        List<Column> cs = new ArrayList<>();
        cs.add(new Column("no", "序号"));
        cs.add(new Column("task_no", "任务编号"));
        cs.add(new Column("station_name", "工位名称"));
        cs.add(new Column("station_no", "一级工位"));
        cs.add(new Column("station_no2", "二级工位"));
        cs.add(new Column("station_no3", "三级工位"));
        cs.add(new Column("casing_model", "套料图型号"));
        cs.add(new Column("sort_number", "工件序号"));
        cs.add(new Column("part_no", "工件SN"));
        cs.add(new Column("part_model", "工件型号"));
        cs.add(new Column("codeResultStr", "打码结果"));
        cs.add(new Column("graph_code_content", "图形码内容"));
        cs.add(new Column("plain_code_content", "明码内容"));
        cs.add(new Column("start_time", "开始时间"));
        cs.add(new Column("end_time", "结束时间"));
        cs.add(new Column("failed_message", "失败原因"));
        ExportExcel excel = new ExportExcel(title, cs, datas);
        try {
            excel.export(response);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
