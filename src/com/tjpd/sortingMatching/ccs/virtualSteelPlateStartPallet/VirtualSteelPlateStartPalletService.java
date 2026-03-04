package com.tjpd.sortingMatching.ccs.virtualSteelPlateStartPallet;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.common.visionAbnormalResend.domain.SendFailureMessages;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.extension.plugin.sortingStrategy.SortingStrategy;
import com.tjpd.extension.plugin.sortingStrategy.bean.PartsOfStation3;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.*;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationRunStatusService;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskPartsService;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultPartsService;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultStationsService;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultsService;
import com.tjpd.sortingMatching.virtualPalletParts.domain.VirtualPalletParts;
import com.tjpd.sortingMatching.virtualPalletParts.service.VirtualPalletPartsService;
import com.tjpd.sortingMatching.virtualPallets.domain.VirtualPallets;
import com.tjpd.sortingMatching.virtualPallets.service.VirtualPalletsService;
import com.tjpd.sortingMatching.vision.returnPart.ReturnPartService;
import com.tjpd.sortingMatching.vision.startSorting.StartSortingService;
import com.tjpd.sortingMatching.vision.startSorting.TaskAndParts;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

@Service
public class VirtualSteelPlateStartPalletService {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(PalletPositionService.class);
    private LogService logService = new LogService();

    @Autowired
    private StationService stationService;
    @Autowired
    private VirtualPalletsService virtualPalletsService;
    @Autowired
    private VirtualPalletPartsService virtualPalletPartsService;
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    @Autowired
    private SortingStrategy sortingStrategy;
    @Autowired
    private ReturnPartService returnPartService;
    @Autowired
    private SortingResultPartsService sortingResultPartsService;
    @Autowired
    private StationRunStatusService stationRunStatusService;
    @Autowired
    private SortingResultsService sortingResultsService;
    @Autowired
    private SortingResultStationsService sortingResultStationsService;
    @Autowired
    private StandardPartsService standardPartsService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private StartSortingService startSortingService;
    @Autowired
    private ReceiveTaskPartsService receiveTaskPartsService;
    @Autowired
    private VirtualSteelPlateStartCodingService virtualSteelPlateStartCodingService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;

    /*
     * @param    JSONObject 主方法RequestBody转换后的对象，
     *           stationNo 一级工位，
     *           keyFieldsMap 关键字
     * */
    public IicpResponseBody validate(JSONObject jsonObject, AtomicReference<String> logStationNo, LinkedHashMap<String, Object> keyFieldsMap) throws Exception {
        //1：工位编号不能为空；2：分拣批次号不能为空；3：工位编号不正确；4：分拣批次号不正确；5：工位编号与分拣批次号不匹配。
        String logMsg;
        String dataString = JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue);
        JSONObject requestData = jsonObject.getJSONObject("request_data");
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        iicpResponseBody.setRequest_code(jsonObject.getString("request_code"));
        iicpResponseBody.setResponse_time(StringUtils.getDateTimeString());


        String stationAndName = "";
        //工位编号(二级工位)
        String station_no = requestData.getString("station_no");

        //分拣批次号
        String sort_batch_no = requestData.getString("sort_batch_no");

        keyFieldsMap.put("TASK_NO", sort_batch_no);

        keyFieldsMap.put("VIRTUAL_STEEL_NO", sort_batch_no);
        //（1）验证“码盘工位编号”是否为空。如果为空，则提示“从中控子系统接收【接收虚拟钢板就位】码盘工位编号（station_no）不能为空”
        if (StringUtils.isEmpty(station_no)) {
            logMsg = "从中控子系统接收【接收虚拟钢板就位】码盘工位编号（station_no）不能为空";
            iicpResponseBody.setResponse_result(1);
            iicpResponseBody.setResponse_data(logMsg);
            log.error(logService.formatMap(logMsg, logStationNo.toString(),
                    dataString + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
            return iicpResponseBody;
        }
        Station station = stationService.getStationByNo(station_no);

        //（3）验证“码盘工位编号”是否存在。根据工位编号调用“调取缓存数据通用方法”中getStationByNo方法，
        // 获取当前工位信息。如果为空，则提示“从中控子系统接收【接收虚拟钢板就位】码盘工位编号（station_no）不存在”。

        if (station == null) {
            logMsg = "从中控子系统接收【接收虚拟钢板就位】工位编号（station_no）不存在";
            iicpResponseBody.setResponse_result(3);
            iicpResponseBody.setResponse_data(logMsg);
            log.error(logService.formatMap(logMsg, logStationNo.get(),
                    dataString + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
            return iicpResponseBody;
        }
        logStationNo.set(station.getStationNoL1());
        if (!StringUtils.isEmpty(station_no)){
            Station stationByNo = stationService.getStationByNo(station_no);
            String stationShortName = stationByNo.getStationShortName();
            stationAndName = station_no + ","+stationShortName;
        }
        keyFieldsMap.put("STATION_NO2", stationAndName);
        //（2）验证“分拣虚拟托盘编号”是否为空。如果为空，则提示“从中控子系统接收【接收虚拟钢板就位】分拣虚拟托盘编号（sort_batch_no）不能为空”。
        if (StringUtils.isEmpty(sort_batch_no)) {
            logMsg = "从中控子系统接收【接收虚拟钢板就位】分拣批次号（sort_batch_no）不能为空";
            iicpResponseBody.setResponse_result(2);
            iicpResponseBody.setResponse_data(logMsg);
            log.error(logService.formatMap(logMsg, logStationNo.get(),
                    dataString + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
            return iicpResponseBody;
        }
        //（4）验证“码盘工位编号”是否禁用。根据第（3）步获取的工位信息中的状态，如果为禁用，
        // 则提示“从中控子系统接收【接收虚拟钢板就位】码盘工位编号（station_no）已禁用”。
        if (station.getStatus() == 0) {
            logMsg = "从中控子系统接收【接收虚拟钢板就位】工位编号（station_no）已禁用";
            iicpResponseBody.setResponse_result(1);
            iicpResponseBody.setResponse_data(logMsg);
            log.error(logService.formatMap(logMsg, logStationNo.get(),
                    dataString + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
            return iicpResponseBody;
        }
        boolean isCodingType = station.getIsCodingType();
        boolean isStackType = station.getIsStackType();
        if (!isStackType && !isCodingType){
            logMsg = "从中控子系统接收【接收虚拟钢板就位】工位编号（station_no）不是码盘工位或者打码工位";
            iicpResponseBody.setResponse_result(3);
            iicpResponseBody.setResponse_data(logMsg);
            log.error(logService.formatMap(logMsg, logStationNo.get(),
                    dataString + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
            return iicpResponseBody;
        }
        //（5）验证“分拣虚拟托盘编号”是否存在。根据入参分拣虚拟托盘编号从“虚拟托盘基础信息表”中获取数据。
        // 如果为空，则提示“从中控子系统接收【接收虚拟钢板就位】分拣虚拟托盘编号（sort_batch_no）不存在”。
        VirtualPallets virtualPallets = virtualPalletsService.findByID(sort_batch_no);
        if (virtualPallets == null) {
            logMsg = "从中控子系统接收【接收虚拟钢板就位】分拣批次号（sort_batch_no）不存在";
            iicpResponseBody.setResponse_result(4);
            iicpResponseBody.setResponse_data(logMsg);
            log.error(logService.formatMap(logMsg, logStationNo.get(),
                    dataString + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
            return iicpResponseBody;
        }
//        //（6）验证当前任务是否正在执行。如果第（5）步状态为5（码盘进行中），
//        // 则提示“从中控子系统接收【接收虚拟钢板就位】当前任务正在执行”。
//        if (virtualPallets.getStatus() == 5) {
//            logMsg = "从中控子系统接收【接收虚拟钢板就位】分拣批次号（sort_batch_no）正在码盘中";
//            iicpResponseBody.setResponse_result(1);
//            iicpResponseBody.setResponse_data(logMsg);
//            log.error(logService.formatMap(logMsg, logStationNo.get(),
//                    dataString + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
//            return iicpResponseBody;
//        }
        //（6）验证当前任务是否正在执行。
        //如果第（3）的工位类型为“1603（分拣后中大件打码）”，并且第（5）步状态为3（打码进行中），则提示“从中控子系统接收【接收虚拟钢板就位】当前任务正在执行”。
        //如果第（3）的工位类型不为“1603（分拣后中大件打码）”，并且第（5）步状态为5（码盘进行中），则提示“从中控子系统接收【接收虚拟钢板就位】当前任务正在执行”。
        int stationTypeL1 = station.getStationTypeL1();
        if (stationTypeL1== Global.stationType_1603){
            if (virtualPallets.getStatus()==3) {
                logMsg = "从中控子系统接收【接收虚拟钢板就位】分拣批次号（sort_batch_no）正在打码中";
                iicpResponseBody.setResponse_result(5);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo.get(),
                        dataString + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                return iicpResponseBody;
            }
        }else {
            if (virtualPallets.getStatus()==5) {
                logMsg = "从中控子系统接收【接收虚拟钢板就位】分拣批次号（sort_batch_no）正在码盘中";
                iicpResponseBody.setResponse_result(5);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo.get(),
                        dataString + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                return iicpResponseBody;
            }
        }

//        //（7）验证当前工位是否有正在执行的任务。根据码盘工位编号从“虚拟托盘基础信息表”中查找状态，如果状态为5（码盘进行中），
//        // 则提示“从中控子系统接收【接收虚拟钢板就位】当前工位已经有任务正在执行”。
//        // virtualPallets = virtualPalletsService.findByStackStationNoAndStatus(sort_batch_no, 5);
        if (virtualPallets.getStatus() == 1) {
            logMsg = "从中控子系统接收【接收虚拟钢板就位】分拣批次号（sort_batch_no）仍在分拣中";
            iicpResponseBody.setResponse_result(5);
            iicpResponseBody.setResponse_data(logMsg);
            log.error(logService.formatMap(logMsg, logStationNo.get(),
                    dataString + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
            return iicpResponseBody;
        }
        List<VirtualPallets> virtualPalletsList = virtualPalletsService.findListByField("stack_station_no",station_no);
        if(virtualPalletsList != null && virtualPalletsList.size() > 0){
            for(VirtualPallets vp : virtualPalletsList){
                if(vp.getStatus() == 1 || vp.getStatus() == 5){
                    logMsg = "从中控子系统接收【接收虚拟钢板就位】码盘工位编号（station_no）有正在码盘的任务";
                    iicpResponseBody.setResponse_result(5);
                    iicpResponseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo.get(),
                            dataString + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                    return iicpResponseBody;
                }
            }
        }

        //（8）对于码盘工位 验证停靠位下是否有启用的三级工位。根据停靠位调用“BaseService”中的“getStation3sByParentId”方法获取启用的三级工位列表，
        // 如果列表为空，则提示“从中控子系统接收【接收虚拟钢板就位】当前工位没有未启用的三级工位”。
        if (isStackType){
            List<Station> station3s = stationService.getStation3sByParentId(station_no);
            if(station3s.isEmpty()){
                logMsg = "从中控子系统接收【接收虚拟钢板就位】当前工位没有启用的三级工位";
                iicpResponseBody.setResponse_result(5);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo.get(),
                        dataString + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                return iicpResponseBody;
            }
        }

        boolean isVirtualSteel = station.getIsVirtualSteel();

        log.debug(logService.formatMap( "从中控子系统接收【接收虚拟钢板就位】isStackType=========="+isStackType+",isVirtualSteel=========="+isVirtualSteel+",isCodingType=========="+isCodingType, logStationNo.get(),
                dataString + JSON.toJSONString(iicpResponseBody), keyFieldsMap));

        if (isCodingType&& isVirtualSteel){
            iicpResponseBody = virtualSteelPlateStartCodingService.process(requestData);
            return iicpResponseBody;
        }
       /* logMsg = "从中控子系统接收【虚拟钢板就位信号】接收成功";

        log.info(logService.formatMap(logMsg, logStationNo.get(),
                JSON.toJSONString(jsonObject) + JSON.toJSONString(iicpResponseBody), keyFieldsMap));*/

        if (isStackType&&isVirtualSteel){
            return  process(jsonObject,logStationNo.get(),keyFieldsMap);
        }
//        iicpResponseBody.setResponse_result(0);
        return iicpResponseBody;
    }

    /**
     * 虚拟钢板码盘
     * @param jsonObject
     * @param logStation
     * @return
     * @throws Exception
     */
    public IicpResponseBody process(JSONObject jsonObject, String logStation, LinkedHashMap<String, Object> keyFieldsMap) throws Exception {
        log.debug(logService.formatMap("从中控子系统接收【接收虚拟钢板就位】开始处理", logStation,null, null));
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        iicpResponseBody.setRequest_code(jsonObject.getString("request_code"));
        iicpResponseBody.setResponse_time(StringUtils.getDateTimeString());
        iicpResponseBody.setResponse_data("从中控子系统成功接收【接收虚拟钢板就位】处理成功");
        iicpResponseBody.setResponse_result(0);// 0成功  1 失败
        try{
            JSONObject requestData = jsonObject.getJSONObject("request_data");
            String sort_batch_no = requestData.getString("sort_batch_no");
            VirtualPallets virtualPallets = virtualPalletsService.findByID(sort_batch_no);
            keyFieldsMap.put("TASK_NO", virtualPallets.getTask_no());
            //实际的开始处理日志（从中控子系统接收【接收虚拟钢板就位】开始处理）为debug级别，在当前方法的第一行，这里是为了打印任务编号关键字不得已才这样处理
            log.info(logService.formatMap("从中控子系统接收【接收虚拟钢板就位】开始处理", logStation,null, keyFieldsMap));
            //工位编号(二级工位)
            String station_no = requestData.getString("station_no");
            Station stationLevel2 = stationService.getStationByNo(station_no);
            String logStationNo = stationLevel2.getStationNoL1();
            String stationShortName = stationLevel2.getStationShortName();
            String partSizes = stationLevel2.getPartSizeTypeNos();
            //（1）修改“工位运行状态表”数据。根据停靠位修改“工位运行状态表”中“已接收安全标志”字段为0（清除）：
            stationRunStatusService.updateSafetyMarkByParentId(station_no,0);
            log.debug(logService.formatMap("从中控子系统接收【接收虚拟钢板就位】修改“工位运行状态表”中“已接收安全标志”字段为0（清除）", logStation, JSON.toJSONString(jsonObject), null));
            //（2）修改“虚拟托盘基础信息表”数据。
            // 修改停靠位为当前工位，开始时间（当前时间），状态为5（码盘进行中），“强制结束任务状态”为0，“强制报工状态”为0。
            virtualPallets.setStart_time(new Date());
            virtualPallets.setStack_station_no(station_no);
            virtualPallets.setStatus(5);
            virtualPallets.setForce_finish_status(0);
            virtualPallets.setReport_status(0);
            virtualPalletsService.save(virtualPallets);
            log.debug(logService.formatMap("从中控子系统接收【接收虚拟钢板就位】修改停靠位为当前工位，开始时间（当前时间），状态为5（码盘进行中），“强制结束任务状态”为0，“强制报工状态”为0。", logStation, JSON.toJSONString(jsonObject), null));
            String sql = "update VIRTUAL_PALLET_PARTS set sub_pallet_no = '' where virtual_pallet_id = '"+sort_batch_no+"' ";
            virtualPalletsService.execteSql(sql,null);

            keyFieldsMap.put("TASK_NO", virtualPallets.getTask_no());

            //（3）获取工件数据列表。从“虚拟托盘工件表”中获取所有工件数据,查询条件：虚拟托盘基础信息表ID为入参虚拟托盘编号，
            //工件尺寸类型编号在“当前一级工位可分拣工件尺寸类型”中。遍历工件数据列表，执行以下逻辑：
            List<VirtualPalletParts> virtualPalletPartsList = virtualPalletPartsService.
                    findListByField("virtual_pallet_id", sort_batch_no);

            String station_no3 = null;                 //三级码盘工位编号
            String task_no = null;              //任务编号
            String casing_model = null;           //套料图型号
            int sort_number;                    //原钢板上工件序号
            Station station = null;             //三级工位信息
            String pallet_position_no = null;   //虚拟托盘位置编号
            String visionShareFolder = null;           //视觉报文共享文件夹根目录
            Integer return_part_info_type = null;          //返回工件信息方式
            String virtual_pallet_id = null;

          /*  double leftXCoord = 0;
            double rightXCoord = 0;
            String sql2 = "select min(vpp.left_top_x) lx,max(vpp.left_top_x+sp.part_length) rx from VIRTUAL_PALLET_PARTS vpp LEFT JOIN STANDARD_PARTS sp on vpp.part_model = sp.part_model " +
                    " where vpp.virtual_pallet_id = '"+sort_batch_no+"' ";
            List<Map<String, Object>> mapList2 =  standardPartsService.findListBySql(sql2, null);
            if(!mapList2.isEmpty()){
                leftXCoord = StringUtils.getDoubleValue(mapList2.get(0).get("lx"));
                rightXCoord = StringUtils.getDoubleValue(mapList2.get(0).get("rx"));
            }*/
            int count = 0;
            //（4）遍历工件数据列表，执行以下逻辑：
            log.debug(logService.formatMap("从中控子系统接收【接收虚拟钢板就位】virtualPalletPartsList.size======="+virtualPalletPartsList.size(), logStation, JSON.toJSONString(jsonObject), null));
            int partInterval = Integer.parseInt(stationService.getParam("part_interval"));
            int vp_interval_multiple = Integer.parseInt(stationService.getParam("vp_interval_multiple"));
            double virtualPartInterval = 0;
            //TODO:因为之后用这个字段都是为了计算坐标，所以在左撞线停的时候要把安全距离减去
            if (stationLevel2.getVirtualPalletStopMode() == 2){
                virtualPartInterval = partInterval*vp_interval_multiple;
            }
            for (VirtualPalletParts virtualPalletPart : virtualPalletPartsList) {
                int size_type_no = virtualPalletPart.getSize_type_no();
                if (!partSizes.contains(size_type_no+",")){
                    count++;
                    continue;
                }
                //①　获取三级码盘工位编号。调用“获取抓取虚拟钢板工件的三级工位”方法获取抓取工件的三级码盘工位编号。
                station = getStation3OfVirtualPart(virtualPalletPart,logStationNo,stationLevel2);
                if(station == null) continue;
                station_no3 = station.getStationNo();
                virtualPalletPart.setStation_no3(station_no3);

                //②　更新“托盘预分配工件实时表”。根据任务编号和原钢板上工件序号更新“托盘预分配工件实时表
                // ”中“分配码盘机器人”为上一步获取的三级工位编号。
                String virtualPalletPartId = virtualPalletPart.getId();
                task_no = virtualPalletPart.getTask_no();
                casing_model = virtualPalletPart.getCasing_model();
                sort_number = virtualPalletPart.getSort_number();
                pallet_position_no = virtualPalletPart.getPallet_position_no();
                virtual_pallet_id = virtualPalletPart.getVirtual_pallet_id();
                palletPreAllocatePartRealtimesService.updateStackStation(task_no, sort_number, station_no3);

                //③　更新“虚拟托盘工件表”。根据工件数据中的“虚拟托盘工件表ID”更新“虚拟托盘工件表
                // ”中“二级码盘工位编号”为入参工位编号，“三级码盘工位编号”为第①步获取的三级工位编号。
                virtualPalletPartsService.updateStationInfo(virtualPalletPartId, station_no, station_no3,virtualPartInterval);
            }

            if (count == virtualPalletPartsList.size()){
                String localIPAndPort = PostUtil.getLocalIPAndPort();
                String ID = UUIDGenerator.getUUID();
                String sendURL = "http://"+localIPAndPort+"/clearResendRecord.do?id="+ID;
                //调用小中控【发送虚拟钢板码盘完成】接口。
                IicpRequestBody iicpRequestBody = new IicpRequestBody();
                iicpRequestBody.setRequest_code(UUIDGenerator.getUUID());
                iicpRequestBody.setRequest_name("发送虚拟钢板码盘完成");
                iicpRequestBody.setRequest_time(DateUtils.getDate());
                JSONObject json = new JSONObject();
                json.put("station_no",station_no);
                json.put("sort_batch_no",sort_batch_no);
                iicpRequestBody.setRequest_data(json);
                iicpRequestBody.setStationNo1(logStationNo);
                String  portUrl = virtualPalletsService.getInterfaceUrl("3107");
                iicpRequestBody.setRESEND_URL(portUrl);
                iicpRequestBody.setCLEAR_URL(sendURL);
                if(StringUtils.isNotEmpty(portUrl)){
                    LinkedHashMap<String, Object> keyFieldsMap2 = new LinkedHashMap<>();
                    keyFieldsMap2.put("MODULE","中控系统");
                    keyFieldsMap2.put("STATION_NO2",station_no+", "+stationShortName);
                    keyFieldsMap2.put("VIRTUAL_STEEL_NO",sort_batch_no);
                    keyFieldsMap2.put("DETAIL","当前码盘工位没有需要码盘的工件");
                    try {
                        iicpResponseBody = virtualPalletsService.sendMESReportPost(portUrl, iicpRequestBody,"3107");// PostUtil.sendPost(portUrl, s);
                        String response_result = iicpResponseBody.getResponse_result();

                        if ("0".equals(response_result)){
                            log.info(logService.formatMap("向中控子系统发送【发送虚拟钢板码盘完成】发送成功",logStationNo,JSON.toJSONString(iicpRequestBody)+JSON.toJSONString(iicpResponseBody),keyFieldsMap2));
                        }else {
                            keyFieldsMap2.put("ERROR",StringUtils.getLogErrorKey(iicpResponseBody,portUrl));
                            log.error(logService.formatMap("向中控子系统发送【发送虚拟钢板码盘完成】发送失败",logStationNo,JSON.toJSONString(iicpRequestBody)+ ("404".equals(iicpResponseBody.getResponse_result())?(String)iicpResponseBody.getResponse_data():JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue)),keyFieldsMap2));
                            if("404".equals(iicpResponseBody.getResponse_result())) {
                                //发送失败将当前信息存入“发送失败报文记录表”中
                                SendFailureMessages sendFailureMessages = new SendFailureMessages();
                                sendFailureMessages.setId(ID);
                                sendFailureMessages.setSend_to_system(21);
                                sendFailureMessages.setInterface_id("3107");
                                sendFailureMessages.setBusiness_key(sort_batch_no);
                                sendFailureMessages.setPending_content(JSON.toJSONString(iicpRequestBody));
                                sendFailureMessages.setPending_url(portUrl);
                                sendFailureMessages.setNeed_send(1);
                                sendFailureMessages.setLast_sent_time(new Date());
                                sendFailureMessages.setStation_no1(logStationNo);
                                keyFieldsMap.remove("ERROR");
                                sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap));
                                sendFailureMessagesService.save(sendFailureMessages);
                            }
                        }
                    } catch (Exception e) {
                        keyFieldsMap2.put("ERROR",StringUtils.getExceptionInfo(e));
                        log.error(logService.formatMap("向中控子系统发送【发送虚拟钢板码盘完成】出现问题",logStationNo,JSON.toJSONString(iicpRequestBody)+JSON.toJSONString(iicpResponseBody),keyFieldsMap2));
                    }

                }
                //②根据虚拟托盘编号，从“虚拟托盘工件表”和“虚拟托盘基础信息表”中删除相关数据。
                virtualPalletPartsService.deleteVirtualPalletId(sort_batch_no);
                virtualPalletsService.delete(sort_batch_no);
                return iicpResponseBody;
            }

            visionShareFolder = stationLevel2.getVisionShareFolder();
            return_part_info_type = stationLevel2.getReturnPartInfoType();

            //（5）获取工件列表。调用“虚拟钢板就位时执行的分拣策略”的公共方法,
            // 得到机器人/桁架工位的按码盘策略排序后的工件列表。
            List<PartsOfStation3> partsOfStation3List = sortingStrategy.execute(stationLevel2, pallet_position_no);

            //插入“分拣结果基础表”说明：根据入参分拣虚拟托盘编号和工位编号存入“分拣结果基础表”。
            // SortingResults sortingResults = new SortingResults();
            // sortingResults.setId(UUIDGenerator.getUUID());
            // sortingResults.setTask_no(sort_batch_no);
            // sortingResults.setTask_group_no(sort_batch_no);
            // sortingResults.setCasing_model(casing_model);
            //
            // sortingResultsService.save(sortingResults);
    //        log.debug(logService.formatMap("从中控子系统接收【接收虚拟钢板就位】插入“分拣结果基础表”说明：根据入参分拣虚拟托盘编号和工位编号存入“分拣结果基础表”。", logStation, JSON.toJSONString(jsonObject), null));
            //插入“分拣结果工位记录表”说明：插入一级工位、停靠位、开始分拣时间（当前时间），
            // 根据第（1）步获取需抓取数量和工件总数，无需抓取数量等于工件总数-需抓取数量。
            // SortingResultStations sortingResultStations = new SortingResultStations();
            // sortingResultStations.setId(UUIDGenerator.getUUID());
            // sortingResultStations.setSorting_results_id(sortingResults.getId());
            // sortingResultStations.setStation_no(logStationNo);
            // sortingResultStations.setStation_no2(station_no);
            // sortingResultStations.setStart_time(new Date());
            // sortingResultStations.setQty(virtualPalletPartsList.size());
            // sortingResultStations.setNeed_grab_qty(virtualPalletPartsList.size());
            // sortingResultStations.setNoneed_grab_qty(0);

            // sortingResultStationsService.save(sortingResultStations);
    //        log.debug(logService.formatMap("从中控子系统接收【接收虚拟钢板就位】插入“分拣结果工位记录表”说明：插入一级工位、停靠位、开始分拣时间（当前时间）”。", logStation, JSON.toJSONString(jsonObject), null));
            //插入“分拣/码盘结果工件记录表”说明：遍历第（1）步获取的工件数据列表，插入到此表。
    //        SortingResultParts sortingResultParts;
    //        String part_model;
    //        StandardParts standardParts;        //标准工件
    //        PalletBasic palletBasic;            //托盘基础信息表
    //        String pallet_no = "";                   //托盘编号

            // virtualPalletPartsList = virtualPalletPartsService.findListByField("virtual_pallet_id", sort_batch_no);
            for (VirtualPalletParts virtualPalletPart : virtualPalletPartsList) {

    //            task_no = virtualPalletPart.getTask_no();
                casing_model = virtualPalletPart.getCasing_model();
    //            sort_number = virtualPalletPart.getSort_number();
    //            pallet_position_no = virtualPalletPart.getPallet_position_no();
                virtual_pallet_id = virtualPalletPart.getVirtual_pallet_id();
    //            Integer sort_order_num = virtualPalletPart.getSort_order_num()==null?0:virtualPalletPart.getSort_order_num();
    //            int new_sort_number = virtualPalletPart.getNew_sort_number();

                //从“生产任务子表”中获取工件SN号
    //            TaskParts receiveTaskParts = receiveTaskPartsService.findByTaskIdAndSortNum(task_no,sort_number);
    //            String part_no = "";
    //            if (receiveTaskParts!= null ){
    //                part_no = receiveTaskParts.getPart_no();
    //            }

    //            palletBasic = palletBasicService.findByField("pallet_position_id", pallet_position_no);
    //            if(palletBasic != null)
    //                pallet_no = palletBasic.getPallet_no();

    //            part_model = virtualPalletPart.getPart_model();
    //            standardParts = standardPartsService.findByID(part_model);

                // sortingResultParts = new SortingResultParts();
                // sortingResultParts.setSorting_result_station_id(sortingResultStations.getId());
                // sortingResultParts.setStation_no(logStationNo);
                // sortingResultParts.setStation_no2(station_no);
                // sortingResultParts.setStation_no3(virtualPalletPart.getStation_no3());
                // sortingResultParts.setStart_time(new Date());
                // sortingResultParts.setSort_number(new_sort_number);
                // sortingResultParts.setPart_model(part_model);
                // sortingResultParts.setSorted_state(-1);
                // sortingResultParts.setSize_type_no(standardParts.getSize_type_no());
                // sortingResultParts.setSize_type_id(standardParts.getSize_type_id());
                // sortingResultParts.setPallet_no(pallet_no);
                // sortingResultParts.setPart_no(part_no);
                //
                // sortingResultPartsService.save(sortingResultParts);
            }

            //（6）调用“下发startSorting文件公共方法”。根据第（1）步获取到的视觉报文共享文件夹根目录，
            // 调用“下发startSorting文件公共方法”。
            //入参说明：工位编号（二级工位），任务编号，套料图型号，工件列表，视觉报文共享文件夹根目录。

            //startSorting的partsOfStation3List类型应该用List<PartsOfStation3>，
            // startSorting（）中暂时是List<Map<String, Object>>，先注释
            boolean b = false;
            if(StringUtils.isNotEmpty(sort_batch_no)){
                List<TaskAndParts> taskAndParts = new ArrayList<>();
                TaskAndParts taskAndParts1 = new TaskAndParts();
                taskAndParts1.setTaskNo(sort_batch_no);
                taskAndParts1.setCasingModel(virtualPallets.getCasing_model());
                taskAndParts1.setPartsOfStation3List(partsOfStation3List);
                taskAndParts.add(taskAndParts1);
                b = startSortingService.startSorting(station_no, taskAndParts, visionShareFolder,"");
            }
            //（7）按照返回工件信息方式调用方法。根据上面获取的工位数据实体中返回工件信息方式，
            // 如果为2分拣主动发送工件且第（3）步返回值为true，调用“返回钢板的工件信息（发送下一个可分拣的工件）”。
            // 其中入参已分拣工件ID为空，任务编号为空。

            if (b && 2 == return_part_info_type) {
                returnPartService.invokeReturnPart(stationLevel2, "", "", virtual_pallet_id, casing_model,null);
            }
            //（8）插入“分拣结果基础表”、“分拣结果工位记录表”和“分拣/码盘结果工件记录表”数据。

            //打印日志---下发桁架码盘任务后，虚拟托盘表状态没有更新成5----start
            VirtualPallets virtualPallets1 = virtualPalletsService.findByID(virtualPallets.getId());
            log.debug(logService.formatMap("从中控子系统接收【接收虚拟钢板就位】virtualPallet.status======="+virtualPallets1.getStatus(), logStation, JSON.toJSONString(jsonObject), keyFieldsMap));
            //打印日志---下发桁架码盘任务后，虚拟托盘表状态没有更新成5----end
            log.info(logService.formatMap("从中控子系统接收【接收虚拟钢板就位】完成处理", logStation, JSON.toJSONString(jsonObject), keyFieldsMap));
        }catch (Exception e){
            iicpResponseBody.setResponse_data("从中控子系统成功接收【接收虚拟钢板就位】完成处理，出现错误");
            iicpResponseBody.setResponse_result(1);// 0成功  1 失败
            keyFieldsMap.put("error",StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap("从中控子系统接收【接收虚拟钢板就位】完成处理，出现错误", logStation, JSON.toJSONString(jsonObject), keyFieldsMap));
        }
        return iicpResponseBody;
    }

    /**
     * 9.2.获取抓取虚拟钢板工件的三级工位（第四批）
     * @param virtualPalletPart virtualPalletPart 虚拟托盘工件实体
     * @return
     */
    public Station getStation3OfVirtualPart(VirtualPalletParts virtualPalletPart,String logStationNo,Station station2) {
        //（1）声明变量Stations station,表示当前工件由哪个三级工位分拣。
        String station;
        String virtual_pallet_id = virtualPalletPart.getVirtual_pallet_id();
        //（2）获取三级工位信息。根据二级码盘工位作为parent_id调用“调取缓存数据通用方法”接口中的getStation3sByParentId方法获得三级工位实体列表。
        String stationNo2 = station2.getStationNo(); //二级码盘工位编号
        // Station station2 = stationService.getStationByNo(stationNo2);
//        List<Station> station3s = sortingResultPartsService.getStation3sByParentId(stationNo2);
        List<Station> station3s = sortingResultPartsService.cloudStations(-3, stationNo2, null,null);
        if(station3s.isEmpty()){
            log.warn(logService.formatDetail("获取抓取虚拟钢板工件的三级工位", logStationNo, "公共方法",
                    "没有符合条件的三级工位 根据停靠位【"+stationNo2+"】获取三级工位列表为空"));
            return null;
        }
        Integer virtualPalletStopMode = station3s.get(0).getVirtualPalletStopMode();
        //如果入参虚拟托盘工件实体中的“抓取工件类型”为2（双抓），将第（2）步中“是否双桁架”为true的工位实体赋值给station变量。
        int grab_type = virtualPalletPart.getGrab_type(); // 抓取工件类型
        if(grab_type == 2){
            for (Station s : station3s){
                boolean isDoubleTruss = s.getIsDoubleTruss(); // 是否双桁架
                if(isDoubleTruss)
                    return s;
            }
        }
        //单抓
        //①　获取工件左上角的抓取点位置坐标。根据入参虚拟托盘工件实体中获取工件左上角的抓取点位置x坐标、工件左上角的抓取点位置y坐标。
        double left_top_x = virtualPalletPart.getLeft_top_x();
        double left_top_y = virtualPalletPart.getLeft_top_y();
        String sql2 = "SELECT " +
                " s.grab_x,s.grab_y  " +
                "FROM " +
                " standard_part_sucker s " +
                " LEFT JOIN standard_parts p ON s.standard_part_id = p.id " +
                " LEFT JOIN part_size_sucker ps ON s.sub_sucker_id = ps.sucker_id  " +
                " AND p.size_type_no = ps.size_type_no  " +
                "WHERE " +
                " s.station_no = '"+station2.getStationNoL1()+"'  " +
                " AND s.standard_part_id = '"+virtualPalletPart.getPart_model()+"'";
        List<Map<String, Object>> mapList0 =   standardPartsService.findListBySql(sql2, null);
        if(mapList0.size()>0){
            Map<String, Object> map = mapList0.get(0);
            left_top_x +=  map.get("grab_x").toString().equals("")?0:Double.parseDouble( map.get("grab_x").toString());
            left_top_y +=  map.get("grab_y").toString().equals("")?0:Double.parseDouble( map.get("grab_y").toString());
        }
        //②　获取“工位坐标原点位置”。从第（2）步中取用“工位坐标原点位置”。
        int originPosition = station3s.get(0).getOriginPosition(); // 0左上角 1左下角 2右上角 3右下角 4中心点 5左中 6右中
        // //虚拟钢板停靠方式
        // int virtualPalletStopMode = station3s.get(0).getVirtualPalletStopMode();
        //③　获取钢板长宽。根据入参虚拟托盘工件实体中的虚拟托盘位置编号从“托盘位置配置表”、“托盘类型配置表”中获取当前虚拟托盘长宽。
        String sql = "select pt.length,pt.width from pallet_positions p LEFT JOIN pallet_types pt on p.pallet_type_id = pt.id where p.pallet_position_no = '"+virtualPalletPart.getPallet_position_no()+"'";
        List<Map<String, Object>> mapList =  standardPartsService.findListBySql(sql, null);
        if(mapList.isEmpty()){
            log.warn(logService.formatDetail("获取抓取虚拟钢板工件的三级工位", logStationNo, "公共方法",
                    "没有符合条件的三级工位 根据托盘位置编号【"+virtualPalletPart.getPallet_position_no()+"】未获取到获取钢板长宽"));
            return null;
        }
        double steelLength = StringUtils.getDoubleValue(mapList.get(0).get("length"));
        double steelWidth = StringUtils.getDoubleValue(mapList.get(0).get("width"));
        double x_offset = returnPartService.getXOffest(virtual_pallet_id,station2,steelLength);
        // 如果虚拟钢板停靠方式为2（撞线停），
        // 如果工位原点坐标在左侧，X偏移量为工件左上角最左侧的X坐标。如果工位原点坐标在右侧，X偏移量为虚拟钢板长-工件右上角最右侧的X坐标（工件左上角+工件长度）。否则X偏移量为0。
        // if(virtualPalletStopMode == 2){
        //     String sql2 = "select min(vpp.left_top_x) lx,max(vpp.left_top_x+sp.part_length) rx from VIRTUAL_PALLET_PARTS vpp LEFT JOIN STANDARD_PARTS sp on vpp.part_model = sp.part_model " +
        //             " where vpp.virtual_pallet_id = '"+virtualPalletPart.getVirtual_pallet_id()+"' ";
        //     List<Map<String, Object>> mapList2 =  standardPartsService.findListBySql(sql2, null);
        //     if(!mapList2.isEmpty()){
        //         if(originPosition == 0 || originPosition == 1 || originPosition == 5){
        //             x_offset = leftXCoord;
        //         }else if(originPosition == 1 || originPosition == 2 || originPosition == 6){
        //             x_offset = steelLength - rightXCoord;
        //         }
        //     }
        // }
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        StringBuilder station3_status = new StringBuilder();
        double[] coordConvert = returnPartService.coordConvert(left_top_x, left_top_y, steelLength,steelWidth, originPosition, x_offset,virtualPalletStopMode);
        for (Station s : station3s){
            station3_status.append(s.getStationNo() + (s.getStatus() == -1 ? "已删除" : (s.getStatus() == 0 ? "已禁用" : "已启用"))+"  ");
        }
        for (Station s : station3s){
            boolean isDoubleTruss = s.getIsDoubleTruss(); // 是否双桁架
            int status = s.getStatus();
            if(isDoubleTruss || s.getStatus() == 0){
                continue;
            }
            log.debug(logService.formatDetail("["+s.getStationName()+"]开始获取", logStationNo, "公共方法",
                    "开始验证工件【"+virtualPalletPart.getNew_sort_number()+"】("+coordConvert[0]+","+coordConvert[1]+")是否在三级工位"+s.getStationName()+"范围坐标范围内。"));
            double minX = Math.min(s.getCenterReachLeft(),s.getCenterReachRight());
            double maxX = Math.max(s.getCenterReachLeft(),s.getCenterReachRight());
            double minY = Math.min(s.getCenterReachBottom(),s.getCenterReachTop());
            double maxY = Math.max(s.getCenterReachBottom(),s.getCenterReachTop());
            if(coordConvert[0]>=minX && coordConvert[0]<maxX && coordConvert[1]>=minY && coordConvert[1]<maxY){
                log.debug(logService.formatDetail("["+s.getStationName()+"]获取成功", logStationNo, "公共方法",
                        "在三级工位"+s.getStationName()+"的范围坐标范围内："+coordConvert[0]+"在"+minX+"~"+maxX+"横向范围内,并且 "+coordConvert[1]+"也在"+minY+"~"+maxY+"纵向范围内。"));
                return s;
            }
            log.debug(logService.formatDetail("["+s.getStationName()+"]获取失败", logStationNo, "公共方法",
                    "不在三级工位"+s.getStationName()+"的坐标范围内："+coordConvert[0]+"不在"+minX+"~"+maxX+"横向范围内,或者 "+coordConvert[1]+"不在"+minY+"~"+maxY+"纵向范围内。"));

        }
        keyFieldsMap.put("station3_status",station3_status);
        keyFieldsMap.put("MODULE","公共方法");
        keyFieldsMap.put("DETAIL","没有符合条件（所有三级工位范围都不包含当前工件基于工位原点的X、Y坐标或可用三级工位全部禁用）的三级工位");
        log.warn(logService.formatMap("获取抓取虚拟钢板工件的三级工位", logStationNo,keyFieldsMap));
        /*log.warn(logService.formatDetail("获取抓取虚拟钢板工件的三级工位", logStationNo, "公共方法",
                "没有符合条件（所有三级工位范围都不包含当前工件基于工位原点的X、Y坐标或可用三级工位全部禁用）的三级工位"));*/
        return null;
    }
}
