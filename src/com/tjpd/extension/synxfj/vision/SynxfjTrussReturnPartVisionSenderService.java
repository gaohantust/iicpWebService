package com.tjpd.extension.synxfj.vision;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.platform.util.SysConfig;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.domain.PalletPreAllocatePartRealtimes;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.vision.ReturnPartVisionSenderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;

@Service("SynxfjTrussReturnPartVisionSenderService")
public class SynxfjTrussReturnPartVisionSenderService extends ReturnPartVisionSenderService {
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    @Autowired
    private StandardPartsService standardPartsService;

    @Override
    protected JSONObject convertJsonContent(JSONObject content) {
        JSONObject data = content.getJSONObject("data");
        JSONObject partinfo = data.getJSONObject("part_info");

        if (partinfo != null){
            String robotStation = partinfo.getString("robot_station");
            if (robotStation.contains("_")){
                int index = robotStation.lastIndexOf("_");
                robotStation = robotStation.substring(0,index);
            }
            partinfo.put("robot_station",robotStation);
        }
        Station station3 = standardPartsService.getStationByNo(partinfo.getString("robot_station"));
        JSONArray suckers = data.getJSONArray("suckers");
        String productionLine = SysConfig.getString("production_line");
        double put_angle = 0;
        double put_x_mm = 0;
        double put_y_mm = 0;
        if(suckers != null ){
            for (int i = 0; i < suckers.size(); i++) {
                JSONObject jsonObject = suckers.getJSONObject(i);
                Integer screw_config = jsonObject.getInteger("screw_config");
                put_angle = jsonObject.getDouble("put_rotation_angle");
                put_x_mm = jsonObject.getDouble("put_x_mm");
                put_y_mm = jsonObject.getDouble("put_y_mm");
                //A线的大件分拣要减去 125 * 10，B线的大件分拣要减去 267.5 * 10//这是内边距
                if ("A".equals(productionLine)){
                    jsonObject.put("screw_config", screw_config - (125 * 10)+190*10);
                }else {
                    jsonObject.put("screw_config", screw_config - (267.5 * 10)+190*10);
                }
            }
        }
        int stationTypeL1 = station3.getStationTypeL1();
        if (stationTypeL1 == 1202){
            //②　如果“工位信息”中的工位类型为“1202（桁架分拣到运动链板线）”，则执行以下逻辑：
            //获取工件信息。根据任务编号和工件序号从“托盘预分配工件实时表”。
            JSONObject steel = data.getJSONObject("steel");
            String steelNo = steel.getString("steel_no");
//            String casingModel = steel.getString("model");
            double pallet_width = 0.0;
            double pallet_length = 0.0;
            double pallet_right_offset = 0.0;
//            double grabX = 0.0;
//            double grabY = 0.0;
            double part_width = 0.0;
            double part_length = 0.0;
            if (partinfo!=null){
                Integer sortNo = partinfo.getInteger("sort_no");
                PalletPreAllocatePartRealtimes realtimesServiceByParams = palletPreAllocatePartRealtimesService.findByParams(steelNo, String.valueOf(sortNo), partinfo.getString("part_model"));
                int grabType = realtimesServiceByParams.getGrab_type();
                //a.声明并计算“放置点X坐标”和“放置点Y坐标”。
                //声明“托盘长度”。如果工件信息中的“抓取工件类型”为“1（单抓）”，设置“托盘长度”为5250，否则设置为10500。
                //声明“托盘宽度”，设置为2050。
                if (grabType == 1){
                    pallet_length = 5250;
                    pallet_width = 2050;
                }else {
                    pallet_length = 10500;
                    pallet_width = 2050;
                }
                StandardParts standardParts = standardPartsService.findByField("part_model", partinfo.getString("part_model"));

                part_width = standardParts.getPart_width();
                part_length = standardParts.getPart_length();

                if (station3.getIsRightTruss()&&grabType==1){
                    pallet_right_offset = 5250;
                }
            }
            double left_offset_length = 0;
            //“放置点X坐标” = 基于标准工件放置点X坐标 -“工件信息”中的工件长度 / 2 +“托盘长度”/ 2  +“托盘左侧偏移长度”。
//            put_x_mm = (grabX - pallet_length / 2 + pallet_right_offset);
//            //“放置点Y坐标” = 基于标准工件放置点Y坐标 -“工件信息”中的工件长度 / 2+ “托盘宽度”/ 2
//            put_ymm = (grabY - pallet_width / 2);
            put_x_mm = (put_x_mm + pallet_length / 2- part_length / 2  + pallet_right_offset);
            put_y_mm = (put_y_mm + pallet_width / 2- part_width / 2);
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("pallet", "");
            jsonObject.put("pallet_sn", 1);
            jsonObject.put("pallet_area_no", "");
            jsonObject.put("is_first_used", 0);
            jsonObject.put("pallet_id", "");
            jsonObject.put("put_rotation_angle", put_angle);
            jsonObject.put("put_x_mm_old", 0);
            jsonObject.put("put_y_mm_old", 0);
            jsonObject.put("put_x_mm", put_x_mm);
            jsonObject.put("put_y_mm", put_y_mm);
            jsonObject.put("put_height_mm", 10);
            data.put("pallet", jsonObject);
        }
        return content;
    }
}
