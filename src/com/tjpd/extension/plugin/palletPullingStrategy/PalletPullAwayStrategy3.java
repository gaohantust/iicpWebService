package com.tjpd.extension.plugin.palletPullingStrategy;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.extension.plugin.sortingStrategy.bean.Part;
import com.tjpd.iicp.log.LogService;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.ccs.changePallet.ChangePalletService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 拉走运动码盘工位托盘
 */
@Service
public class PalletPullAwayStrategy3 {
    private final static Logger log = LoggerFactory.getLogger(PalletPullAwayStrategy1.class);
    private LogService logService = new LogService();
    @Autowired
    private CasingService casingService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private ChangePalletService changePalletService;
    @Autowired
    private PalletPositionService palletPositionService;


    /**
     * 适用于机器人运动传送带码盘和桁架运动链板线码盘工位
     * @param listPart 工件列表
     */
    public boolean getPallets(List<Part> listPart,Map<String,Object> keyFieldsMap){
        boolean mark = false;
        //(1) 获取三级工位实体。根据工件列表中索引为0的三级工位编号，调用“BaseService”类中的“getStationByNo”方法，获取三级工位实体。
        Station stationByNoL3 = casingService.getStationByNo(listPart.get(0).getSortStationNo3());
        //(2) 获取“所有托盘位置实体列表”。
        // 调用“返回工位下的托盘位置信息”接口方法。入参：工位编号为三级工位实体的“一级工位编号”，是否返回托盘基础信息为“true”。
        JSONArray palletPositionNoList = casingService.getPalletPositionNos(stationByNoL3.getStationNoL1(),null,-2,null,null,null,true);
        //(3) 声明“实际空托盘数量”变量。
        int actualEmptyPalletNum = 0;
        int isMixedCount = 0;
        //(4) 声明“已就绪托盘列表”变量。
        List<JSONObject> readyPalletList = new ArrayList<>();
        //(5) 遍历“所有托盘位置实体列表”：
        for (int i = 0; i < palletPositionNoList.size(); i++) {
            JSONObject palletPositionNo = palletPositionNoList.getJSONObject(i);
            int readyStatus = palletPositionNo.getInteger("status");//就绪状态 -3可申请，-2申请中（已呼叫），0未就绪，1已就绪，2待更换（插入待更换表中），3更换中（发送成功），4发送更换报文失败，5需更换（父托盘有多个子托盘时，某一子托盘需要更换但是其它子托盘还未达到更换条件时，设置该子托盘状态为“5需更换”；如果其它子托盘状态已经为“5需更换”则立即更换，设置父托盘状态为“2待更换”），6需初始化，7需拉走，8待拉走（配盘合盘使用，可能由于托盘出现异常），9步进中（带工件虚拟托盘未移动到分拣工位）
            int preQty = palletPositionNo.getInteger("preQty");//预码放数量
            int palletizedQty = palletPositionNo.getInteger("palletizedQty");//已码放数量
            int palletPositionStatus = palletPositionNo.getInteger("palletPositionStatus");//托盘位置状态 0：已禁用，1：已启用
            boolean isMixed = palletPositionNo.getBoolean("isMixed");
            //如果当前托盘的
            // “(就绪)状态”为“未就绪”，
            // 或者
            // “（就绪）状态”为“已就绪”
            // 并且
            // “预码放数量”为0，
            // 或者
            // “就绪（状态）”为“待更换”，
            // 则“实际空托盘数量”变量的值加1。
            if (readyStatus == 0 || (readyStatus == 1 && preQty == 0) || readyStatus == 2 ) {
                if (!isMixed){
                    actualEmptyPalletNum++;
                }

            }
            if (isMixed){
                isMixedCount++;
            }
            //如果当前托盘的
            // “（就绪）状态”为1已就绪、
            // “托盘位置状态”为“1（已启用）”，
            // 预码放数量等于已码放数量，已码放数量大于0，
            //并且不是混码盘
            // 则将该托盘实体添加到“已就绪托盘列表”变量。
            if (readyStatus == 1 && palletPositionStatus == 1  && palletizedQty == preQty && palletizedQty > 0 && !isMixed) {
                readyPalletList.add(palletPositionNo);
            }
        }
        //(6) 对“已就绪托盘列表”采用排序函数进行排序。
        readyPalletList.sort((o1, o2) -> {
            double palletizedWeight1 = o1.getDouble("palletizedWeight");//已码放重量
            double palletizedWeight2 = o2.getDouble("palletizedWeight");//已码放重量
            double palletizedQty1 = o1.getDouble("palletizedQty");//已码放数量
            double palletizedQty2 = o2.getDouble("palletizedQty");//已码放数量
            double emptyGridRate1 = o1.getDouble("emptyGridRate");//未占用网格占比
            double emptyGridRate2 = o2.getDouble("emptyGridRate");//未占用网格占比
            // 排序规则：先按已码放重量倒序，如果已码放重量相同再按已码放数量倒序，如果已码放数量相同，最后按未占用网格占比正序排序。
            if (palletizedWeight1 != palletizedWeight2) {
                double v = palletizedWeight2 - palletizedWeight1;
                return v>0 ? 1 : -1;
            }
            if (palletizedWeight1 == palletizedWeight2 && palletizedQty1 != palletizedQty2) {
                double v = palletizedQty2 - palletizedQty1;
                return v>0 ? 1 : -1;
            }
            if (palletizedWeight1 == palletizedWeight2 && palletizedQty1 == palletizedQty2 && emptyGridRate1 != emptyGridRate2) {
                double v = emptyGridRate2 - emptyGridRate1;
                return v>0 ?  -1: 1;
            }
            return 0;
        });
        //(7)如果三级级工位实体中的“最小空闲托盘位置数量”大于等于（“实际空托盘数量”+“已就绪托盘列表”）的三分之二，
        // 提示“最小空闲托盘位置数量设置错误，最小空闲托盘位置数量必须小于等于所有托盘的三分之二”，返回“false”并结束处理。
        int count1 = (palletPositionNoList.size()-isMixedCount)*2/3;
        Integer minIdlePalletQty = stationByNoL3.getMinIdlePalletQty();
        if (minIdlePalletQty >=count1) {
            String msg = "最小空闲托盘位置数量设置错误(不考虑混码盘)，最小空闲托盘位置数量必须小于所有托盘(不考虑混码盘)的三分之二";
            log.warn(logService.formatMap(msg, stationByNoL3.getStationNoL1(), null,null));
            return mark;
        }
        //(7) 如果“实际空托盘数量”小于三级级工位实体中的“最小空闲托盘位置数量”，则执行以下逻辑：min_idle_pallet_qty
        if (actualEmptyPalletNum < minIdlePalletQty) {
            //1　 ①　获取“需要更换X个托盘数量”。三级工位实体中的“最小空闲托盘位置数量” 减去 “实际空托盘数量”。
            int needChangePalletQty = minIdlePalletQty -actualEmptyPalletNum;
            //2　 根据“需要更换X个托盘数量”的值，
            // 从“已就绪托盘列表”取出相应数量的托盘。对于取出的每个托盘，
            // 如果预码放数量大于已码放数量则将该托盘的“就绪状态”修改为“5（需更换）”，
            // 结束处理。否则调用“ChangePalletService”的“changePallet”方法。
            for (int i = 0; i < needChangePalletQty; i++) {
                if (i >= readyPalletList.size()) {
                    break;
                }
                JSONObject palletPositionNo = readyPalletList.get(i);
                int preQty = palletPositionNo.getInteger("preQty");//预码放数量
                int palletizedQty = palletPositionNo.getInteger("palletizedQty");//已码放数量
                String palletPositionNoStr = palletPositionNo.getString("palletPositionNo");;
                String palletNo = palletPositionNo.getString("palletNo");;
                PalletBasic palletBasic = palletBasicService.findByID(palletNo);
                if (preQty > palletizedQty) {
                    palletBasic.setStatus(5);
                    palletBasicService.save(palletBasic);
                    Map<String, Object> keyMap = new LinkedHashMap<>();
                    String palletPositionId = palletBasic.getPallet_position_id();
                    String msg = "当前托盘"+ palletPositionId +"预码放数量不等于已码放数量，将托盘状态修改为“5（需更换）”";
                    keyMap.put("PALLET_POSITION_NO", palletPositionId);
                    keyMap.put("PALLET_NO", "");
                    PalletPosition palletPosition = palletPositionService.findByField("pallet_position_no", palletPositionId);
                    if (palletPosition != null) {
                        String palletPositionNoForKeyMap = palletPosition.getPallet_position_no() + ", " + palletPosition.getPallet_short_name();
                        keyMap.put("PALLET_POSITION_NO", palletPositionNoForKeyMap);
                    }
                    keyMap.put("PALLET_NO", palletBasic.getPallet_no());
                    keyMap.put("DETAIL", "请耐心等待，工件码放完成后，自动启动更换托盘。若长时间未更换托盘，请进入“托盘状态预览”页面中人工确认工件码盘结果，以排除问题。");
                    log.info(logService.formatMap(msg, stationByNoL3.getStationNoL1(), null,keyMap));
                }else {
                    changePalletService.changePallet(palletPositionNoStr,3,null,keyFieldsMap);
                    mark = true;
                }
            }
            return mark;
        }
        return mark;
    }

}
