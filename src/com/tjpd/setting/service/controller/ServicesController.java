package com.tjpd.setting.service.controller;

import com.alibaba.fastjson.JSON;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.*;

@Controller
@RequestMapping(value = { "/api/services", "/services" } )
public class ServicesController {

    private final static Logger logger = LoggerFactory.getLogger(StationService.class);
    private LogService logService = new LogService();

    @Autowired
    private StationService stationService;

    /**
     * 初始化界面数据(宁乡大屏专用)
     * @return
     */
    @RequestMapping(value = "getPageData.do", produces = "application/json;charset=UTF-8",method = RequestMethod.POST)
    @ResponseBody
    public String getPageData(){
        Map<String, Object> result = new HashMap<String,Object>();
        List<Map<String, Object>> robotGroups =  new ArrayList<>();
        Map<String, Object> statistics = new HashMap<String,Object>();
        result.put("title","机器人码盘统计");
        result.put("robotGroups",robotGroups);
        result.put("statistics",statistics);
        result.put("monitor_center_url", "");
        try {
            List<Station> station1Ls = stationService.cloudStations(null, null,null, 1);
            String sql = "select s.id station_no,p.id pallet_position_no,pb.ccs_pallet_no rfid,pb.empty_grid_rate,pb.id pd_id,pb.is_full from pallet_positions p " +
                    " left join station_pallet_relations spr on p.id = spr.pallet_position_id" +
                    " left join stations s on spr.station_id = s.id" +
                    " left join pallet_basic pb on p.pallet_position_no = pb.pallet_position_id" +
                    " where s.station_type = 3101 and spr.is_sub_pallet = 0" +
                    " order by s.id,spr.sort_number";
            List<Map<String, Object>> mapListTemp =  stationService.findListBySql(sql, null);
            Map<String,List<Map>> mapTemp = new HashMap();
            mapListTemp.forEach(temp->{
                String stationNo = (String) temp.get("station_no");
                String [] data = new String[1];
                if(temp.get("pd_id")!=null){
                    double empty_grid_rate = 1-StringUtils.getDoubleValue(temp.get("empty_grid_rate"));
                    int is_full = StringUtils.getIntegerValue(temp.get("is_full"));
                    data[0] =  String.format("%.2f", empty_grid_rate*100);
                    String [] color = new String[2];
                    if(is_full == 1){
                        color[0] = "red";
                        color[1] = "red";
                    }else{
                        color[0] = "#11f52e";
                        color[1] = "#ca6399";
                    }

                    Map<String, Object> waterConfig = new HashMap<String,Object>();
                    waterConfig.put("shape","roundRect");
                    waterConfig.put("waveHeight",2);
                    waterConfig.put("colors",color);
                    waterConfig.put("data",data);
                    waterConfig.put("formatter","{value}");
                    temp.put("water_config",waterConfig);
                    if( temp.get("rfid")==null || "".equals(StringUtils.getStringValue(temp.get("rfid")))){
                        temp.put("rfid","rfid异常");
                    }
                }else{
                    temp.put("rfid","");
                    temp.put("empty_grid_rate",-1);
                    temp.put("water_config","");
                }

                List<Map> infos = new ArrayList<>();
                if(mapTemp.get(stationNo) != null){
                    infos = (List<Map>) mapTemp.get(stationNo);
                }
                infos.add(temp);
                mapTemp.put(stationNo,infos);
            });
            station1Ls.forEach(station1L -> {
                if(station1L.getIsStackType()){
                    Map<String, Object> robotGroup = new HashMap<String,Object>();
                    List<Station> station3Ls = stationService.cloudStations(null, null,null, 3);
                    robotGroup.put("title",station1L.getStationName());
                    List<Map<String, Object>> robots =  new ArrayList<>();
                    station3Ls.forEach(station3L -> {
                        if(station3L.getStationNoL1().equals(station1L.getStationNoL1()) && !station3L.getStationNo().startsWith("A81")){
                            Map<String, Object> result3L = new HashMap<String,Object>();
                            result3L.put("station_no",station3L.getStationNo());
                            result3L.put("station_name",station3L.getStationName());
                            result3L.put("pallet_info",mapTemp.get(station3L.getStationNo()));
                            robots.add(result3L);
                        }
                    });
                    robotGroup.put("robots",robots);
                    robotGroups.add(robotGroup);
                }
            });
            result.put("robotGroups",robotGroups);


            double succeed_nums = 0;
            double failed_nums = 0;
            double succeed_pallet_nums = 0;
            double failed_pallet_nums = 0;
            double lost_nums = 0;
            double stocking_nums = 0;
            int identify_failed_nums = 0;

            //获取分拣成功数量和分拣失败数量
            String sql1 = "SELECT " +
                    " sum(case when c.sorted_state in (5,8) then 1 else 0 end) as succeed_nums, " +
                    " sum(case when c.sorted_state in (1,2,4,6,20,3,7,12,9) then 1 else 0 end) as failed_nums " +
                    " FROM SORTING_RESULT_PARTS c  " +
                    " WHERE  station_no = 'A11000' and DATE_FORMAT(start_time,'%Y-%m-%d') = CURDATE()  ";
            List<Map<String, Object>> mapList1 =  stationService.findListBySql(sql1, null);
            if(!mapList1.isEmpty()){
                Map<String, Object> map = mapList1.get(0);
                succeed_nums = StringUtils.getDoubleValue(map.get("succeed_nums"));
                failed_nums = StringUtils.getDoubleValue(map.get("failed_nums"));
            }

            //获取码放成功数量和码放失败数量
            String sql2 = "SELECT " +
                    " sum(case when c.sorted_state = 5 then 1 else 0 end) as succeed_pallet_nums," +
                    " sum(case when c.sorted_state in (1,2,4,6,7,3,20,12,30,9) then 1 else 0 end) as failed_pallet_nums " +
                    " FROM SORTING_RESULT_PARTS c " +
                    " WHERE  c.sorting_result_station_id = 'STOCK' and data_type= 3 and DATE_FORMAT(start_time,'%Y-%m-%d') = CURDATE()  ";
            List<Map<String, Object>> mapList2 =  stationService.findListBySql(sql2, null);
            if(!mapList2.isEmpty()){
                Map<String, Object> map = mapList2.get(0);
                succeed_pallet_nums = StringUtils.getDoubleValue(map.get("succeed_pallet_nums"));
                failed_pallet_nums = StringUtils.getDoubleValue(map.get("failed_pallet_nums"));
            }

            //获取识别失败数量
            String sql3 = "SELECT " +
                    " sum(case when c.sorted_state = 2 then 1 else 0 end) as identify_failed_nums " +
                    " FROM SORTING_RESULT_PARTS c " +
                    " WHERE  c.sorting_result_station_id = 'A11000' and data_type= 1 and DATE_FORMAT(start_time,'%Y-%m-%d') = CURDATE()  ";
            List<Map<String, Object>> mapList3 =  stationService.findListBySql(sql3, null);
            if(!mapList3.isEmpty()){
                Map<String, Object> map = mapList3.get(0);
                identify_failed_nums = StringUtils.getIntegerValue(map.get("identify_failed_nums"));
            }

            //获取流件数量
            String sql4 = "SELECT " +
                    " sum(case when c.sorted_state in (1,2,4,5,6,7,8,3,20,12,30,9) then 1 else 0 end) as stocking_nums,  " +
                    " sum(case when c.sorted_state =30 then 1 else 0 end) as lost_nums " +
                    " FROM  SORTING_RESULT_PARTS c " +
                    " WHERE c.sorting_result_station_id='STOCK' and c.station_no='A31000' and DATE_FORMAT(start_time,'%Y-%m-%d') = CURDATE()   ";
            List<Map<String, Object>> mapList4 =  stationService.findListBySql(sql4, null);
            if(!mapList4.isEmpty()){
                Map<String, Object> map = mapList4.get(0);
                stocking_nums = StringUtils.getIntegerValue(map.get("stocking_nums"));
                lost_nums = StringUtils.getIntegerValue(map.get("lost_nums"));
            }
            statistics.put("succeed_num",(int)succeed_nums); //分拣零件数量
            statistics.put("succeed_pallet_nums",(int)succeed_pallet_nums); //码放零件数量
            statistics.put("failed_pallet_nums",failed_pallet_nums); //码放失败数量
            statistics.put("identify_failed_nums",identify_failed_nums); //识别失败数量
            statistics.put("succeed_rate",(succeed_nums+failed_nums!=0)?(String.format("%.2f", succeed_nums*100/(succeed_nums+failed_nums))+"%"):""); //分拣成功率
            double totel_pallet_nums = succeed_pallet_nums+failed_pallet_nums;
            statistics.put("succeed_pallet_rate",totel_pallet_nums!=0?(String.format("%.2f", succeed_pallet_nums*100/totel_pallet_nums)+"%"):""); //码放成功率
            statistics.put("lost_nums",lost_nums); //流件数量
            statistics.put("lost_rate",stocking_nums!=0?(String.format("%.2f", lost_nums*100/stocking_nums)+"%"):""); //流件率
            result.put("statistics",statistics);
            result.put("iframe_url", stationService.getParam("monitor_center_url")+"/pallet/palletVisualization?palletPositionNo=");
        }catch (Exception e){
            LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
            keyFieldsMap.put("error", StringUtils.getExceptionInfo(e));
            logger.error(logService.format("初始化界面数据(宁乡大屏专用)","XTJK","",keyFieldsMap));
        }
        return JSON.toJSONString(result);
    }

}
