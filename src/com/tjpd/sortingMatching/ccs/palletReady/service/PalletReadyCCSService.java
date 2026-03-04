package com.tjpd.sortingMatching.ccs.palletReady.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.system.service.DictionaryCacheService;
import com.tjpd.platform.util.DateUtils;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.ccs.palletStackTransfer.service.PalletStackTransferService;
import com.tjpd.sortingMatching.ccs.plc.dbBlocks.PalletReady;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class PalletReadyCCSService {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(PalletReadyService.class);
    private final LogService logService = new LogService();
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private PalletStackTransferService palletStackTransferService;
    @Autowired
    private PalletReadyService palletReadyService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private StationService stationService;

    //从PLC接收托盘就绪信号
    //方法名称：palletReady(String pallet_palletPositionNo,String ccsPalletNo,int palletStatus,int isStacking)
    //入参：palletPositionNo 托盘位置编号,ccsPalletNo 中控托盘编号,palletStatus 料框标识(0：空托盘，1：半托，2：满托) ，isStacking 是否倒垛（0：未倒垛，1存在倒垛）
    //返回值：无
    public void palletReady(String pallet_palletPositionNo, String ccsPalletNo, int palletStatus, int isStacking) {
        //验证入参是否准确
        boolean isAccuracy = validate(pallet_palletPositionNo, ccsPalletNo, palletStatus, isStacking);
        //如果数据不准确直接结束逻辑
        if (!isAccuracy) {
            return;
        }

        //（1）声明“是否调用分拣核心托盘就绪信号”变量。Boolean flag = false（默认为不调用）。
        Boolean flag = false;
        //（2）如果入参的“料框标识”为“0（空托）”，则根据入参的托盘位置编号，
        // 从“托盘基础信息表”获取“（就绪）状态”，
        // 如果“（就绪）状态”为“1（已就绪）”，记录日志，结束处理。
        // 如果“（就绪）状态”为“0（未就绪）”，则给变量“是否调用分拣核心托盘就绪信号”赋值为“true”。
        Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
        keyFieldsMap.put("MODULE", "托盘记录");
        keyFieldsMap.put("PALLET_POSITION_NO", pallet_palletPositionNo);
        keyFieldsMap.put("CCS_PALLET_NO", ccsPalletNo);
//        keyFieldsMap.put("pallet_status",isStacking);
        PalletBasic palletBasic = palletBasicService.findByID(pallet_palletPositionNo);
        StationPalletRelation palletRelation = stationPalletRelationService.findByField("palletPositionId", pallet_palletPositionNo);
        String stationId = palletRelation.getStationId();
        Station stationByNo = palletBasicService.getStationByNo(stationId);
        keyFieldsMap.put("STATION_NO3", stationId);
        if (palletStatus == 0) {
            if (palletBasic != null) {
                Integer status = palletBasic.getStatus();

                if (status == 1) {
                    log.warn(logService.formatMap("从PLC接收【托盘就绪信号】当前托盘已经就绪不可再次就绪", stationByNo.getStationNoL1(), null, keyFieldsMap));
                }
                if (status == 0) {
                    flag = true;
                }
            } else {
                flag = true;
            }

        }
        //（3）如果入参的“料框标识”为“1（半托）”并且“是否倒垛”为“1（存在倒垛）”，则按以下逻辑处理：
        //      ②　知中控倒垛。调用“PalletStackTransferService”类中的“palletStackTransfer”方法，入参：入参托盘位置编号和中控托盘编号。结束处理。
        if (palletStatus == 1 && isStacking == 1) {
            palletStackTransferService.palletStackTransfer(pallet_palletPositionNo, ccsPalletNo);
//            palletStackTransferService.palletStackTransfer(pallet_palletPositionNo);

        }
        if (palletStatus == 1 && isStacking == 0) {
            flag = true;
        }
        //（4）如果变量“是否调用分拣核心托盘就绪信号”为“true”，则组织数据，调用核心的托盘就绪相关逻辑。
        if (flag) {
            //      ①　声明“就绪托盘列表”变量。JSONArray pallets = new JSONArray()。
            JSONArray pallets = new JSONArray();
            //      ②　声明“托盘信息”变量并赋值。JSONObject pallet = new JSONObject()。
            JSONObject pallet = new JSONObject();
            //          为pallet 对象添加key为“pallet_position_no”，值为入参托盘位置编号。
            pallet.put("pallet_position_no", pallet_palletPositionNo);
            //          为pallet 对象添加key为“pallet_no”，值为入参中控托盘编号。
            pallet.put("pallet_no", ccsPalletNo);
            //          为pallet 对象添加key为“pallet_status”，值为入参托盘标识。
            pallet.put("pallet_status", palletStatus);
            //          为pallet 对象添加key为“partlist”为空数组
            pallet.put("partlist", new JSONArray());
            //      ③　为“就绪托盘列表”添加托盘“托盘信息”。
            //      ④　申明“请求对象”变量并赋值。JSONObject request = new JSONObject()。
            pallets.add(pallet);
            JSONObject request = new JSONObject();
            //          为“请求对象”添加key为“request_code”，值为uuid。
            request.put("request_code", UUIDGenerator.getUUID());
            //          为“请求对象”添加key为“request_name”，值为“接收托盘就绪”。
            request.put("request_name", "接收托盘就绪");
            //          为“请求对象”添加key为“request_time”，值为当前系统时间。
            request.put("request_time", DateUtils.getDate2());
            //          为“请求对象”添加key为“request_data”，值为“就绪托盘列表”。
            JSONObject requestJSONObject = new JSONObject();
            requestJSONObject.put("pallets", pallets);
            request.put("request_data", requestJSONObject);
            //      ⑤　调用“PalletReadyService”类的“process”方法。
            Map<String, LinkedHashMap<String, Object>> logMap = new LinkedHashMap<>();
            IicpRequestBody iicpRequestBody = new IicpRequestBody();
            iicpRequestBody.setRequest_code(UUIDGenerator.getUUID());
            iicpRequestBody.setRequest_name("接收托盘就绪");
            iicpRequestBody.setRequest_time(DateUtils.getDate2());
            iicpRequestBody.setRequest_data(requestJSONObject);
            // IicpResponseBody process = palletReadyService.process(request, logMap, stationByNo.getStationNoL1(),"3");
            String interfaceUrl = "http://127.0.0.1/sortingMatching/ccs/palletReady/service.do";
            IicpResponseBody process = stationService.sendMESReportPost(interfaceUrl, iicpRequestBody, "");
            PalletReady palletReady = new PalletReady();
            palletReady.palletPositionNo = pallet_palletPositionNo;
            palletReady.ccsPalletNo = ccsPalletNo;
            palletReady.status = 1;
            palletReady.palletStatus = palletStatus;
            palletReady.isStacking = isStacking;

            if ("0".equals(process.getResponse_result())) {
                log.info(logService.formatMap("从PLC接收【托盘就绪信号】成功", stationByNo.getStationNoL1(), JSON.toJSONString(palletReady), keyFieldsMap));
            } else {
                log.error(logService.formatMap("从PLC接收【托盘就绪信号】失败", stationByNo.getStationNoL1(), JSON.toJSONString(palletReady), keyFieldsMap));
            }
        }


    }

    /**
     * 数据验证
     *
     * @param pallet_palletPositionNo 托盘位置编号
     * @param ccsPalletNo             中控托盘编号
     * @param palletStatus            料框标识(0：空托盘，1：半托，2：满托)
     * @param isStacking              是否倒垛（0：未倒垛，1存在倒垛）
     * @return
     */
    private boolean validate(String pallet_palletPositionNo, String ccsPalletNo, int palletStatus, int isStacking) {
        String logStationNo = "XTJK";
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        keyFieldsMap.put("PALLET_POSITION_NO", pallet_palletPositionNo);
        keyFieldsMap.put("CCS_PALLET_NO", ccsPalletNo);


        JSONObject pallet = new JSONObject();
        JSONObject data = new JSONObject();
        data.put("status", 1);
        data.put("palletPositionNo", pallet_palletPositionNo);
        data.put("ccsPalletNo", ccsPalletNo);
        data.put("palletStatus", palletStatus);
        data.put("isStacking", isStacking);

        pallet.put("interfaceName", "palletReady");
        pallet.put("data", data);

        String msg = "";
        //（1）验证“托盘位置编号”是否为空。如果入参“托盘位置编号”为空，报错“从PLC接收【接收托盘就绪信号】托盘位置编号（palletPositionNo）不能为空”。
        if (StringUtils.isEmpty(pallet_palletPositionNo)) {
            msg = "从PLC接收【接收托盘就绪信号】托盘位置编号（palletPositionNo）不能为空";
            log.error(logService.formatMap(msg, logStationNo, JSON.toJSONString(pallet), keyFieldsMap));
            return false;
        }
        // （4）验证“托盘位置编号”是否存在。根据入参“托盘位置编号”从“托盘位置配置表”中获取数据，如果数据为空，报错“从PLC接收【接收托盘就绪信号】托盘位置编号（palletPositionNo）不存在”。
        PalletPosition palletPosition = palletPositionService.findByID(pallet_palletPositionNo);
        if (palletPosition == null) {
            msg = "从PLC接收【接收托盘就绪信号】托盘位置编号（palletPositionNo）不存在";
            log.error(logService.formatMap(msg, logStationNo, JSON.toJSONString(pallet), keyFieldsMap));
            return false;
        }
        String pallet_state = palletPosition.getPallet_state() == 0 ? "已禁用" : "已启用";

        //获取托盘对应的三级工位，根据托盘位置编号从“托盘工位关系表”中获取三级工位编号。
        List<StationPalletRelation> list = stationPalletRelationService.findListByField("palletPositionId", pallet_palletPositionNo);
        StationPalletRelation stationPalletRelation = list.get(0);
        String stationId = stationPalletRelation.getStationId();

        Station station = stationPalletRelationService.getStationByNo(stationId);
        logStationNo = station.getStationNoL1();

        // （3）验证托盘位置是否已就绪。根据入参托盘位置编号从“托盘基础信息表”获取数据。如果存在数据，则报错“从PLC接收【接收托盘就绪信号】托盘位置编号（palletPositionNo）已存在托盘”。
        PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", pallet_palletPositionNo);
        if (palletBasic != null) {
            String status = palletBasic.getStatus().toString();
            String statusMsg = DictionaryCacheService.getDicName("pallet_state", status);
            keyFieldsMap.put("DETAIL", "托盘就绪前的状态【" + pallet_state + "】，托盘就绪前的就绪状态【" + statusMsg + "】");
            msg = "从PLC接收【接收托盘就绪信号】托盘位置编号（palletPositionNo）已存在托盘";
            log.error(logService.formatMap(msg, logStationNo, JSON.toJSONString(pallet), keyFieldsMap));
            return false;
        }
        keyFieldsMap.put("DETAIL", "托盘就绪前的状态【" + pallet_state + "】，托盘就绪前的就绪状态【未就绪】");


        // （2）验证“中控托盘编号”是否为空。如果入参的“料框标识”为“1（半托）”，并且“中控托盘编号”为空，报错“从PLC接收【接收托盘就绪信号】半托标识为1（半托），则中控托盘编号不能为空”。
        if (palletStatus == 1 && StringUtils.isEmpty(ccsPalletNo)) {
            msg = "从PLC接收【接收托盘就绪信号】半托标识为1（半托），则中控托盘编号不能为空";
            log.error(logService.formatMap(msg, logStationNo, JSON.toJSONString(pallet), keyFieldsMap));
            return false;
        }

        // （5）验证“料框标识”是否正确。如果入参“料框标识”不是0,1,2，报错“从PLC接收【接收托盘就绪信号】料框标识（palletStatus）错误，必须是0（空托）或1（半托）”。
        if (palletStatus != 0 && palletStatus != 1 && palletStatus != 2) {
            msg = "从PLC接收【接收托盘就绪信号】料框标识（palletStatus）错误，必须是0（空托）或1（半托）";
            log.error(logService.formatMap(msg, logStationNo, JSON.toJSONString(pallet), keyFieldsMap));
            return false;
        }

        // （6）验证“中控托盘编号”是否就绪。根据入参“中控托盘编号”从“托盘基础信息表”中获取数据，如果数据不是空，报错“从PLC接收【接收托盘就绪信号】中控托盘编号（ccsPalletNo）已就绪”。
        if (StringUtils.isNotEmpty(ccsPalletNo)) {
            PalletBasic palletBasicCCS = palletBasicService.findByField("ccs_pallet_no", ccsPalletNo);
            if (palletBasicCCS != null) {
                msg = "从PLC接收【接收托盘就绪信号】中控托盘编号（ccsPalletNo）已就绪";
                log.error(logService.formatMap(msg, logStationNo, JSON.toJSONString(pallet), keyFieldsMap));
                return false;
            }
        }
        // （7）验证“是否倒跺”是否正确。如果入参“是否倒跺”不是0,1，报错“从PLC接收【接收托盘就绪信号】是否倒垛（isStacking）只能为0（未倒垛）或1（存在倒垛）”。
        if (isStacking != 0 && isStacking != 1) {
            msg = "从PLC接收【接收托盘就绪信号】是否倒垛（isStacking）只能为0（未倒垛）或1（存在倒垛）";
            log.error(logService.formatMap(msg, logStationNo, JSON.toJSONString(pallet), keyFieldsMap));
            return false;
        }
        return true;
    }
}
