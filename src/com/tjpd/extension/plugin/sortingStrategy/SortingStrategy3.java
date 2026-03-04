package com.tjpd.extension.plugin.sortingStrategy;

import com.tjpd.extension.plugin.sortingStrategy.bean.PartsOfStation3;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sorting.task.FlowwareAsNeededJob;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 双桁架均衡分拣（钢板/虚拟钢板就位）实现类
 */
@Service
public class SortingStrategy3 extends AbstractSortingStrategy {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(FlowwareAsNeededJob.class);//新增
    private final LogService logService = new LogService();

    @Autowired
    private StationService stationService;
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;


    @Override
    public List<PartsOfStation3> execute(String requestId, Station station2, String casingModel, String taskNo,String request_log_id) throws Exception {
        return super.execute(requestId, station2, casingModel, taskNo,request_log_id);
    }


    /**
     * 均衡分配双桁架单抓工件数量
     * @param station2 分拣停靠位工位实体
     * @param taskNo   任务编号
     */
    public void balancePartQuantity(Station station2, String taskNo) {
        String stationNoL1 = station2.getStationNoL1();//一级工位
        String stationNo2 = station2.getStationNo();
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        keyFieldsMap.put("STATION_NO2", stationNo2);
        keyFieldsMap.put("TASK_NO", taskNo);
        // (1)取得“分拣停靠位下三级工位实体列表”。根据入参“分拣停靠位工位实体”中“工位编号”属性值、“工位状态
        // -3：仅已启用和已禁用，”调用云缓存数据接口“返回所有工位配置参数”，取得该“分拣停靠位下三级工位实体列表”。
        List<Station> stations = stationService.cloudStations(-3, stationNo2,null, null);

        //(2)取得“左单桁架工位编号”、“右单桁架工位编号”。遍历“分拣停靠位下三级工位实体列表”，
        // 对于每一个三级工位实体：如果“是否左单桁架”属性值为“是”，将该三级工位的工位编号赋值给“左单桁架工位编号”；
        // 如果“是否右单桁架”属性值为“是”，将该三级工位的工位编号赋值给“右单桁架工位编号”。

        String leftTrussStationNo = "";//左单桁架工位编号
        String rightTrussStationNo = "";//右单桁架工位编号

        boolean leftTrussIsProhibited = false;//左单桁架是否禁用
        boolean rightTrussIsProhibited = false;//右单桁架是否禁用
        for (Station station : stations) {
            int status = station.getStatus();//状态
            if (station.getIsLeftTruss()) {
                leftTrussStationNo = station.getStationNo();
                if (status == 0) {
                    leftTrussIsProhibited = true;
                }
            }
            if (station.getIsRightTruss()) {
                rightTrussStationNo = station.getStationNo();
                if (status == 0) {
                    rightTrussIsProhibited = true;
                }
            }
        }

        //(3)取得“左单桁架单抓需分拣工件数量”、“右单桁架单抓需分拣工件数量”、“左、右单桁架单抓都可分拣工件数量”。
        //从“托盘预分配工件实时表”中查询“机器人/桁架分拣工位编号”、“数量”[count(sort_station)]，按“机器人/桁架分拣工位编号”分组。
        // 查询条件：“任务编号”为入参“任务编号”，“工位编号”为“分拣停靠位工位实体”的工位编号属性值、“抓取工件类型”为“1单抓”、“分拣状态”为“0未分拣”。
        // 排序规则：按“机器人/桁架分拣工位编号”正序排序。
        List<Map<String, Object>> stationlist = palletPreAllocatePartRealtimesService.findByTaskNoAndStationNo2(taskNo, stationNo2, 1, 0);
        if (stationlist.isEmpty()) {
            log.debug(logService.formatMap("【均衡分配双桁架单抓工件数量】如果查询结果数据为空，结束处理。", stationNoL1, keyFieldsMap));
            return;
        }

        int leftTrussAloneSortPartsNum = 0;//左单桁架单抓需分拣工件数量
        int rightTrussAloneSortPartsNum = 0;//右单桁架单抓需分拣工件数量
        int leftAndRightTrussAloneSortPartsNum = 0;//左、右单桁架单抓都可分拣工件数量

        //遍历查询结果数据，对于每一条数据：如果数据中“机器人/桁架分拣工位编号”等于“左单桁架工位编号”，将数据中“数量”值赋给“左单桁架单抓需分拣工件数量”；
        // 如果数据中“机器人/桁架分拣工位编号”等于“右单桁架工位编号”，将数据中“数量”值赋给“右单桁架单抓需分拣工件数量”；
        // 否则将数据中“数量”值赋给“左、右单桁架单抓都可分拣工件数量”。
        for (Map<String, Object> stationMap : stationlist) {
            String sort_station = StringUtils.getStringValue(stationMap.get("sort_station"));//机器人/桁架分拣工位编号
            Integer sortNum = StringUtils.getIntegerValue(stationMap.get("sortnum"));//数量

            if (sort_station.equals(leftTrussStationNo)) {
                leftTrussAloneSortPartsNum = sortNum;
            } else if (sort_station.equals(rightTrussStationNo)) {
                rightTrussAloneSortPartsNum = sortNum;
            } else {
                leftAndRightTrussAloneSortPartsNum = sortNum;
            }
        }

        //(4)如果“左、右单桁架单抓都可分拣工件数量”为0，结束处理。
        if (leftAndRightTrussAloneSortPartsNum == 0) {
            log.debug(logService.formatMap("【均衡分配双桁架单抓工件数量】左、右单桁架单抓都可分拣工件数量为0，结束处理", stationNoL1, keyFieldsMap));
            return;
        }

        //(5)如果左单桁架和右单桁架都是禁用状态，结束处理。
        if (leftTrussIsProhibited && rightTrussIsProhibited) {
            log.debug(logService.formatMap("【均衡分配双桁架单抓工件数量】如果左单桁架和右单桁架都是禁用状态，结束处理", stationNoL1, keyFieldsMap));
            return;
        }

        //(6)如果左单桁架是禁用状态，将“左、右单桁架单抓都可分拣工件”都分配给右单桁架分拣：
        if (leftTrussIsProhibited) {
            //更新“托盘预分配工件实时表”中“机器人/桁架分拣工位编号”为“右单桁架工位编号”。
            // 更新条件：“任务编号”为入参“任务编号”，“工位编号”为入参“分拣停靠位工位实体”的工位编号属性值，
            // “机器人/桁架分拣工位编号”为“左单桁架工位编号+‘,’+右单桁架工位编号”、“分拣状态”为“0未分拣”。结束处理。
            palletPreAllocatePartRealtimesService.updateSortStation(taskNo, stationNo2, leftTrussStationNo + "," + rightTrussStationNo, 0, rightTrussStationNo);
            return;
        }
        //(7)如果右单桁架是禁用状态，将“左、右单桁架单抓都可分拣工件”都分配给左单桁架分拣：
        if (rightTrussIsProhibited) {
            //更新“托盘预分配工件实时表”中“机器人/桁架分拣工位编号”为“左单桁架工位编号”。
            // 更新条件：“任务编号”为入参“任务编号”，“工位编号”为入参“分拣停靠位工位实体”的工位编号属性值，
            // “机器人/桁架分拣工位编号”为“左单桁架工位编号+‘,’+右单桁架工位编号”、“分拣状态”为“0未分拣”。结束处理。
            palletPreAllocatePartRealtimesService.updateSortStation(taskNo, stationNo2, leftTrussStationNo + "," + rightTrussStationNo, 0, leftTrussStationNo);
            return;
        }

        //(8)取得该分拣停靠位“单抓需分拣工件总数量”。
        // “单抓需分拣工件总数量” = “左单桁架单抓需分拣工件数量”+“右单桁架单抓需分拣工件数量”+“左、右单桁架单抓都可分拣工件数量”。
        int allNum = leftTrussAloneSortPartsNum + rightTrussAloneSortPartsNum + leftAndRightTrussAloneSortPartsNum;//单抓需分拣工件总数量

        //(9)取得该分拣停靠位“单抓需分拣工件总数量的一半”（向下取整）。
        int halfNum = (int)Math.floor(allNum / 2);//单抓需分拣工件总数量的一半

        //(10)如果“左单桁架单抓需分拣工件数量≥单抓需分拣工件总数量的一半”，将“左、右单桁架单抓都可分拣工件”都分配给右单桁架分拣：
        if (leftTrussAloneSortPartsNum >= halfNum) {
            //更新“托盘预分配工件实时表”中“机器人/桁架分拣工位编号”为“右单桁架工位编号”。
            // 更新条件：“任务编号”为入参“任务编号”，“工位编号”为入参“分拣停靠位工位实体”的工位编号属性值，
            // “机器人/桁架分拣工位编号”为“左单桁架工位编号+‘,’+右单桁架工位编号”、“分拣状态”为“0未分拣”。结束处理。
            palletPreAllocatePartRealtimesService.updateSortStation(taskNo, stationNo2, leftTrussStationNo + "," + rightTrussStationNo, 0, rightTrussStationNo);
            return;
        }

        //(11)如果“右单桁架单抓需分拣工件数量≥单抓需分拣工件总数量的一半”，将“左、右单桁架单抓都可分拣工件”都分配给左单桁架分拣：
        if (rightTrussAloneSortPartsNum >= halfNum){
            //更新“托盘预分配工件实时表”中“机器人/桁架分拣工位编号”为“左单桁架工位编号”。
            // 更新条件：“任务编号”为入参“任务编号”，“工位编号”为入参“分拣停靠位工位实体”的工位编号属性值，
            // “机器人/桁架分拣工位编号”为“左单桁架工位编号+‘,’+右单桁架工位编号”、“分拣状态”为“0未分拣”。结束处理。
            palletPreAllocatePartRealtimesService.updateSortStation(taskNo, stationNo2, leftTrussStationNo + "," + rightTrussStationNo, 0, leftTrussStationNo);
            return;
        }

        //(12)均衡分配双桁架单抓工件数量。
        //计算“左单桁架需补充分配的单抓工件数量”。
        // “左单桁架需补充分配的单抓工件数量 = 单抓需分拣工件总数量的一半 - 左单桁架单抓需分拣工件数量”。
        int leftTrussNeedReplenishPartNum = halfNum - leftTrussAloneSortPartsNum;//左单桁架需补充分配的单抓工件数量

        //为左单桁架补充分配单抓需分拣工件。
        // 根据“左单桁架需补充分配的单抓工件数量”，更新“托盘预分配工件实时表”中“机器人/桁架分拣工位编号”为“左单桁架工位编号”。
        // 更新条件：“任务编号”为入参“任务编号”，“工位编号”为入参“分拣停靠位工位实体”的工位编号属性值，“机器人/桁架分拣工位编号”为“左单桁架工位编号+‘,’+右单桁架工位编号”、
        // “分拣状态”为“0未分拣”。排序规则：按“抓取点x坐标”正序排序。更新记录数量（limit）：“左单桁架需补充分配的单抓工件数量”。
        palletPreAllocatePartRealtimesService.updateSortStation(taskNo, stationNo2, leftTrussStationNo + "," + rightTrussStationNo, 0, leftTrussStationNo,leftTrussNeedReplenishPartNum);

        //为右单桁架补充分配单抓需分拣工件。
        // 更新“托盘预分配工件实时表”中“机器人/桁架分拣工位编号”为“右单桁架工位编号”。
        // 更新条件为：“任务编号”为入参“任务编号”，“工位编号”为“分拣停靠位工位实体”的工位编号属性值，
        // “机器人/桁架分拣工位编号”为“左单桁架工位编号+‘,’+右单桁架工位编号”、“分拣状态”为“0未分拣”。结束处理。
        palletPreAllocatePartRealtimesService.updateSortStation(taskNo, stationNo2, leftTrussStationNo + "," + rightTrussStationNo, 0, rightTrussStationNo);

    }

}
