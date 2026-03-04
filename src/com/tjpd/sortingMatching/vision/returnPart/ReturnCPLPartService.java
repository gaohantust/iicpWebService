package com.tjpd.sortingMatching.vision.returnPart;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.extension.plugin.sortingStrategy.sortingStrategy8.CPLPrePalletizeData;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.ccs.pallet.PalletCommonService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletPostStackPart.domain.PalletPostStackPart;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.domain.PalletPreAllocatePartRealtimes;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.palletPreStackPart.domain.PalletPreStackPart;
import com.tjpd.sortingMatching.vision.returnPart.ogmp.VirtualPart;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.transaction.Transactional;
import java.util.LinkedHashMap;
import java.util.Map;


@Service
@Transactional
public class ReturnCPLPartService {
    private final static Logger log = LoggerFactory.getLogger(ReturnOGMPPartService.class);

    private LogService logService = new LogService();

    @Autowired
    private RedisService redisService;
    @Autowired
    private PalletCommonService palletCommonService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;


    /**
     * 获取考虑偏载的工件码放托盘信息
     * @param station3           三级工位实体
     * @param taskNo             生产任务编号
     * @param partSortNumber     工件序号
     * @return                   JsonObject palletInfo 托盘信息
     */
    public LinkedHashMap<String,Object> getConsiderPartialLoadPalletInfo(Station station3, String taskNo, int partSortNumber, String requestDataStr, Map<String, Object> keyFieldsMap){
        String logStationNo = station3.getStationNoL1();

        //(1)从redis中获取“预码放工件到托盘相关数据”变量（工件预码放数据Bean）。
        // key为“iicpWeb:{入参“三级工位实体”的“上级工位编号”}:partialLoad:{入参“生产任务编号”}:{入参“工件序号”}:prePalletizeData”
        CPLPrePalletizeData cplPrePalletizeData = null;
        Object object = redisService.get("iicpWeb:" + station3.getParentId() + ":partialLoad:"+taskNo+":"+partSortNumber+":prePalletizeData");
        if (null != object){
            cplPrePalletizeData = JSON.parseObject(JSON.toJSONString(object), CPLPrePalletizeData.class);
        }

        String palletNo = cplPrePalletizeData.getPalletNo();//托盘编号
        Integer partPositionNo = cplPrePalletizeData.getPartPositionNo();//工件位置号
        Integer partQty = cplPrePalletizeData.getPartQty();//工件数量
        double partHeight = cplPrePalletizeData.getPartThickness();//工件高度
        double partWeight = cplPrePalletizeData.getPartWeight();//工件重量
        int isPreFull = cplPrePalletizeData.getIsPreFull();//是否预码满
        String partFlow = cplPrePalletizeData.getPalletFlow();//工件流向
        double minPalletizedHeight = cplPrePalletizeData.getMinPreHeight();//最小码放高度
        int isChangePallet = cplPrePalletizeData.getIsChangePallet();//是否更换托盘
        String palletPositionNo = cplPrePalletizeData.getPalletPositionNo();


        //(2)从redis中获取“returnPart托盘信息”变量（JsonObject）。
        // key为“iicpWeb:{入参“三级工位实体”的“上级工位编号”}:partialLoad:{入参“生产任务编号”}:{入参“工件序号”}:returnPartPalletData”。
        Object object1 = redisService.get("iicpWeb:" + station3.getParentId() + ":partialLoad:"+taskNo+":"+partSortNumber+":returnPartPalletData");
        LinkedHashMap<String,Object> returnPartPalletData = JSON.parseObject(JSON.toJSONString(object1),LinkedHashMap.class);

        //(3)如果“预码放工件到托盘相关数据”或“returnPart托盘信息”变量为空，记录错误日志“向视觉子系统发送【工件信息】未从缓存中获取到已规划的托盘信息”，返回null，结束处理。
        if (null == cplPrePalletizeData || null == returnPartPalletData){
            String msg = "向视觉子系统发送【工件信息】未从缓存中获取到已规划的托盘信息";
            log.error(logService.formatMap(msg, logStationNo, requestDataStr, keyFieldsMap));
            return null;
        }


        Double partTopLeftX = StringUtils.getDoubleValue(returnPartPalletData.get("partTopLeftX"));//工件左上角X坐标
        Double partTopLeftY = StringUtils.getDoubleValue(returnPartPalletData.get("partTopLeftY"));//工件左上角Y坐标
        Double putXMm = StringUtils.getDoubleValue(returnPartPalletData.get("put_x_mm"));//放置点X坐标
        Double putYMm = StringUtils.getDoubleValue(returnPartPalletData.get("put_y_mm"));//放置点Y坐标

        //(4)更新预码放信息。
        //①　获取“托盘已码放工件信息实体”。调用《项目模块设计说明书(托盘处理)》中“预码放工件到托盘”方法，该方法返回“托盘已码放工件信息实体”。方法入参说明如下：
        //托盘编号：“预码放工件到托盘相关数据”中“托盘编号”属性值
        // 工件位置号：“预码放工件到托盘相关数据”中“工件位置号”属性值
        // 工件数量：1
        // 工件厚度：“预码放工件到托盘相关数据”中“工件厚度”属性值
        // 工件重量：“预码放工件到托盘相关数据”中“工件重量”属性值
        // 是否预码满：“预码放工件到托盘相关数据”中“是否预码满”属性值
        PalletPostStackPart palletPostStackPart = palletCommonService.prePalletizePart(palletNo, partPositionNo, partQty, partHeight, partWeight, isPreFull, partFlow,
                partTopLeftX,partTopLeftY,putXMm,putYMm);
        Double prePalletizedHeight = palletPostStackPart.getPre_palletized_height();//预码放工件高度
        String palletPostStackPartId = palletPostStackPart.getId();

        PalletPreAllocatePartRealtimes partRealtimesServiceByParams = palletPreAllocatePartRealtimesService.findByParams(taskNo, StringUtils.getStringValue(partSortNumber), "");
        if (partRealtimesServiceByParams != null){
            partRealtimesServiceByParams.setStatus(2);
            palletPreAllocatePartRealtimesService.save(partRealtimesServiceByParams);
        }

        //(5)组织returnPart返回托盘数据。
        //①　更新“returnPart托盘信息”中“托盘是否第一次使用”属性值。
        //从“托盘基础信息表”查询“预码放工件数量”，查询条件：“id”为“预码放工件到托盘相关数据”中“托盘编号”属性值。
        PalletBasic palletBasic = palletBasicService.findByID(palletNo);
        Integer pre_qty = palletBasic.getPre_qty();//预码放工件数量


        int is_first_used = 1;//托盘是否第一次使用
        //如果查询结果中“预码放工件数量”大于1，则设置“returnPart托盘信息”中“托盘是否第一次使用”属性值为“0否”，否则设置为“1是”。
        if (pre_qty>1){
            is_first_used = 0;
        }
        returnPartPalletData.put("is_first_used",is_first_used);

        double put_height_mm = 0.0;//端拾器放置高度mm值
        //②　更新“returnPart托盘信息”中“端拾器放置高度mm值”属性值。
        //如果“托盘已码放工件信息实体”中“预码放工件高度” 大于“预码放工件到托盘相关数据”中“最小码放高度”，
        // 则设置“returnPart托盘信息”中“端拾器放置高度mm值”属性值为“托盘已码放工件信息实体”的“预码放工件高度” ，否则设置为“预码放工件到托盘相关数据”中“最小码放高度”。
        if (prePalletizedHeight>minPalletizedHeight){
            put_height_mm = prePalletizedHeight;
        }else {
            put_height_mm = minPalletizedHeight;
        }
        returnPartPalletData.put("put_height_mm",put_height_mm);

        //(6)更换托盘。如果“预码放工件到托盘相关数据”中“是否更换托盘”属性值为“1是”，则调用“启动更换托盘（简化参数）”方法，方法（见设计文档《项目模块设计说明书（托盘处理）》），方法入参说明如下：
        //拉走托盘位置编号：“预码放工件到托盘相关数据”中“托盘位置编号”属性值
        // 需拉回托盘的工件型号：空字符串
        // 三级工位实体：入参“三级工位实体”
        if (isChangePallet == 1){
            palletCommonService.startToChangePallet(palletPositionNo,"",station3);
        }

        //(7)清理redis缓存。
        //从redis中删除key为“iicpWeb:{入参“三级工位实体”的“上级工位编号”}:partialLoad:{入参“生产任务编号”}:{入参“工件序号”}:prePalletizeData”的数据。
        redisService.del("iicpWeb:" + station3.getParentId() + ":partialLoad:"+taskNo+":"+partSortNumber+":prePalletizeData");

        //从redis中删除key为“iicpWeb:{入参“三级工位实体”的“上级工位编号”}:partialLoad:{入参“生产任务编号”}:{入参“工件序号”}:returnPartPalletData”的数据。
        redisService.del("iicpWeb:" + station3.getParentId() + ":partialLoad:"+taskNo+":"+partSortNumber+":returnPartPalletData");

        return returnPartPalletData;
    }
}
