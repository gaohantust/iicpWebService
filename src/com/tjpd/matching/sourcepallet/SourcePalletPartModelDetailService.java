package com.tjpd.matching.sourcepallet;

import com.tjpd.iicp.log.LogService;
import com.tjpd.matching.matchingpartrealtimes.service.MatchingPartRealtimesService;
import com.tjpd.matching.sourcepalletpartmodeldetail.dao.SourcePalletPartModelDetailDao;
import com.tjpd.matching.sourcepalletpartmodeldetail.domain.SourcePalletPartModelDetail;
import com.tjpd.matching.tasksourcepallets.domain.TaskSourcePallets;
import com.tjpd.matching.tasksourcepallets.service.TaskSourcePalletsService;
import com.tjpd.matching.vision.abnormal.ReceiveAbnormalService;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class SourcePalletPartModelDetailService extends BaseService<SourcePalletPartModelDetail> {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(ReceiveAbnormalService.class);//新增

    private final LogService logService = new LogService();

    @Autowired
    private SourcePalletPartModelDetailDao sourcePalletPartModelDetailDao;
    @Autowired
    private TaskSourcePalletsService taskSourcePalletsService;
    @Autowired
    private SourcePalletPartModelDetailService sourcePalletPartModelDetailService;
    @Autowired
    private MatchingPartRealtimesService matchingPartRealtimesService;

    @Override
    public BaseDao<SourcePalletPartModelDetail> getDao() {
        return sourcePalletPartModelDetailDao;
    }

    public List<SourcePalletPartModelDetail> findSourcePalletAccordingToPalletNo(String pallet_no) {
        return sourcePalletPartModelDetailDao.findSourcePalletAccordingToPalletNo(pallet_no);
    }

    /**
     * 7.1 获取来料托盘剩余工件信息
     *
     * @param sourcePalletNo 来料托盘编号
     * @return Map<String, Integer [ ]> key:工件型号，value：0上次任务结束后来料托盘剩余数量,1待分拣数量,2已分拣数量,3托盘中剩余工件数量,4成功分拣数量,5失败分拣数量
     */

    public Map<String, Integer[]> getSourcePalletRemainingPartQty(String sourcePalletNo) {
        //(1)	定义返回值变量Map<String,Integer[]> sourcePalletRemainingPartQtyMap。
        Map<String, Integer[]> sourcePalletRemainingPartQtyMap = new HashMap<>();
        //(2)	获取生产任务来料托盘实体taskSourcePallet。根据入参“来料托盘编号”从“生产任务来料托盘表”获取。
        TaskSourcePallets taskSourcePallet = taskSourcePalletsService.findByField("source_pallet_no", sourcePalletNo);
        if (taskSourcePallet == null){
            return sourcePalletRemainingPartQtyMap;
        }
        //(3)	获取来料托盘工件型号详情列表sourcePalletPartModelDetailList。根据入参“来料托盘编号”从“来料托盘工件型号详情表”获取。
        List<SourcePalletPartModelDetail> sourcePalletPartModelDetailList = sourcePalletPartModelDetailService.findListByField("pallet_no", sourcePalletNo);
        //(4)	获取托盘工件待分拣和已分拣数量集合Map<String, Integer[]> key:工件型号，value：0待分拣数量，1已分拣数量。
        //①　获取配盘合盘工件实时表列表matchingPartRealTimeList。
        Integer source_pallet_status = taskSourcePallet.getSource_pallet_status();
        String task_no = taskSourcePallet.getTask_no();
        List<Map<String, Object>> matchingPartRealTimeList = new ArrayList<>();
        if (source_pallet_status == 1 && task_no != null && !("".equals(task_no))) {
            matchingPartRealTimeList = matchingPartRealtimesService.findByCondition(task_no, sourcePalletNo);
        }
        //②　根据“配盘合盘工件实时表列表”向“托盘工件待分拣和已分拣数量集合”中添加数据，
        // 其中状态为“-1未分拣”的“工件型号对应码盘状态的数量”为待分拣数量，状态不为“-1未分拣”的“工件型号对应码盘状态的数量和”为已分拣数量。
        Map<String, Integer[]> stringHashMap = new HashMap<>();//托盘工件待分拣和已分拣数量集合 value中[0]待分拣（状态为-1和0）   [1]已分拣（状态为非-1和0）[2]分拣成功（状态为5）[3]分拣失败（状态不为5，不为-1和0）
        for (Map<String, Object> map : matchingPartRealTimeList) {
            String part_model = StringUtils.getStringValue(map.get("part_model"));
            //如果part_model 包含 $$ 截取 $$ 之前的作为 part_model
            if (part_model.contains("$$")){
                part_model = part_model.substring(0,part_model.indexOf("$$"));
            }
            String status = StringUtils.getStringValue(map.get("status"));
            Integer count = StringUtils.getIntegerValue(map.get("count"));
            String isUsed = StringUtils.getStringValue(map.get("is_used"));
            Integer[] integers = stringHashMap.get(part_model);
            if (integers == null || integers.length == 0) {
                integers = new Integer[4];
                integers[0] = 0;
                integers[1] = 0;
                integers[2] = 0;
                integers[3] = 0;
            }
            if ("-1".equals(status)||"0".equals(status)) {
                integers[0] = integers[0] + count ;
            }else {
                integers[1] = integers[1] + count;
                if("0".equals(isUsed)){
                    if ("5".equals(status)){
                        integers[2] = integers[2] + count ;
                    }else {
                        integers[3] = integers[3] + count;
                    }
                }
            }
            stringHashMap.put(part_model, integers);
        }
        //(5)	组装返回值（sourcePalletRemainingPartQtyMap）。
        //遍历“来料托盘工件型号详情列表”，每条来料托盘工件型号详情数据添加到返回值中：
        for (SourcePalletPartModelDetail sourcePalletPartModelDetail : sourcePalletPartModelDetailList) {
            Integer[] integers = new Integer[6];
            //①　上次任务结束后来料托盘剩余数量为“来料托盘工件型号详情”的上一次工件总数量。
            String part_model = sourcePalletPartModelDetail.getPart_model();//工件型号
            //如果part_model 包含 $$ 截取 $$ 之前的作为 part_model
            if (part_model.contains("$$")){
                part_model = part_model.substring(0,part_model.indexOf("$$"));
            }
            Integer last_palletized_qty = sourcePalletPartModelDetail.getLast_palletized_qty();//上一次工件总数量
            //②　待分拣数量和已分拣数量为“托盘工件待分拣和已分拣数量集合”对应工件型号的“待分拣数量”和“已分拣数量”。
            // 如果“托盘工件待分拣和已分拣数量集合”中不存在当前“来料托盘工件型号详情”的工件型号，则待分拣数量和已分拣数量为0。
            Integer[] stringHashMapInteger = stringHashMap.get(part_model);
            Integer prepareSorting = 0;
            Integer alreadySorting = 0;
            Integer successSorting = 0;
            Integer failSorting = 0;
            if (stringHashMapInteger!=null) {
                prepareSorting = stringHashMapInteger[0];//待分拣数量
                alreadySorting = stringHashMapInteger[1];//已分拣数量
                successSorting = stringHashMapInteger[2];//成功分拣数量
                failSorting = stringHashMapInteger[3];//失败分拣数量
            }
            //③　托盘中剩余工件数量为上次任务结束后来料托盘剩余数量减去已分拣数量。

            integers[0] = last_palletized_qty;
            integers[1] = prepareSorting;
            integers[2] = alreadySorting;
            integers[3] = last_palletized_qty - successSorting;
            integers[4] = successSorting;
            integers[5] = failSorting;

            sourcePalletRemainingPartQtyMap.put(part_model, integers);
        }
        //(6)	返回返回值（sourcePalletRemainingPartQtyMap）。
        return sourcePalletRemainingPartQtyMap;
    }

    public void updQtyByModel(String part_model, Integer palletized_qty) {
        sourcePalletPartModelDetailDao.updQtyByModel(part_model, palletized_qty);

    }

    public List<Map<String, Object>> findRelativeByPalletNo(String pallet_no) {
        return sourcePalletPartModelDetailDao.findRelativeByPalletNo(pallet_no);
    }

    /**
     * @param palletNo
     * @return
     * @author maohaiyang
     */
    public List<Map<String, Object>> getPalletPartModelList(String palletNo) {
        return sourcePalletPartModelDetailDao.getPalletPartModelList(palletNo);
    }

    /**
     * @param palletNo
     * @return
     * @author maohaiyang
     */
    public List<Map<String, Object>> getPartModelCodingList(String palletNo) {
        return sourcePalletPartModelDetailDao.getPartModelCodingList(palletNo);
    }

    public List<Map<String, Object>> getCodingListByPartModel(String part_model) {
        return sourcePalletPartModelDetailDao.getCodingListByPartModel(part_model);
    }

    public List<Map<String, Object>> getPartModelAndTotal(String source_pallet_no) {
        return sourcePalletPartModelDetailDao.getPartModelAndTotal(source_pallet_no);
    }

    public void updateLastPalletizedQty(String source_pallet_no, String part_model, int newLastCount) {
        sourcePalletPartModelDetailDao.updateLastPalletizedQty(source_pallet_no, part_model, newLastCount);
    }

    public List<Map<String, Object>> queryByPalletNo(List<String> sourcePalletPositionNoList) {
        return sourcePalletPartModelDetailDao.queryByPalletNo(sourcePalletPositionNoList);
    }

    public SourcePalletPartModelDetail getSourcePalletPartModelDetail(String source_pallet_no, String part_model) {
        return sourcePalletPartModelDetailDao.getSourcePalletPartModelDetail(source_pallet_no, part_model);
    }

    public void updateCode(String source_pallet_no, String part_model, String plain_code_content, String graph_code_content) {
        sourcePalletPartModelDetailDao.updateCode(source_pallet_no, part_model, plain_code_content, graph_code_content);
    }
    public void deleteCode(String pallet_no){
        sourcePalletPartModelDetailDao.deleteCode(pallet_no);

    }
    public SourcePalletPartModelDetail queryByPalletNoAndPartModel(String source_pallet_no,String part_model){
        return sourcePalletPartModelDetailDao.queryByPalletNoAndPartModel(source_pallet_no,part_model);
    }
}
