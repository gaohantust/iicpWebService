package com.tjpd.sortingMatching.sortingResults.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.system.service.DictionaryCacheService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.excel.Column;
import com.tjpd.platform.util.excel.ExportExcel;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.PalletPreAllocatePartHistories.domain.PalletPreAllocatePartHistories;
import com.tjpd.sortingMatching.PalletPreAllocatePartHistories.service.PalletPreAllocatePartHistoriesService;
import com.tjpd.sortingMatching.ccs.receiveTask.dao.ReceiveTaskDao;
import com.tjpd.sortingMatching.gotPositionNotReturnResult.domain.GotPositionNotReturnResult;
import com.tjpd.sortingMatching.gotPositionNotReturnResult.service.GotPositionNotReturnResultService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.domain.PalletPreAllocatePartRealtimes;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.sortingResults.dao.SortingResultPartsDao;
import com.tjpd.sortingMatching.sortingResults.domain.SortingResultParts;
import com.tjpd.sortingMatching.sortingResults.domain.SortingResultStations;
import com.tjpd.sortingMatching.sortingResults.domain.SortingResults;
import com.tjpd.sortingMatching.virtualPallets.domain.VirtualPallets;
import com.tjpd.sortingMatching.virtualPallets.service.VirtualPalletsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpServletResponse;
import java.text.SimpleDateFormat;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class SortingResultPartsService extends BaseService<SortingResultParts> {

    @Autowired
    private SortingResultPartsDao sortingResultPartsDao;
    @Autowired
    private SortingResultsService sortingResultsService;
    @Autowired
    private SortingResultStationsService sortingResultStationsService;
    @Autowired
    private GotPositionNotReturnResultService gotPositionNotReturnResultService;
    @Autowired
    private VirtualPalletsService virtualPalletsService;
    @Autowired
    private ReceiveTaskDao receiveTaskDao;
    @Autowired
    private PalletPreAllocatePartHistoriesService palletPreAllocatePartHistoriesService;
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;

    @Override
    public BaseDao<SortingResultParts> getDao() {
        return sortingResultPartsDao;
    }

    /**
     * 根据分拣结果工位记录表id删除 工件记录表
     *
     * @param sorting_result_station_id
     */
    public void deleteSortingResultStationId(String sorting_result_station_id) {
        sortingResultPartsDao.deleteSortingResultStationId(sorting_result_station_id);
    }

    /**
     * 根据分拣结果工位表id 查询工件记录表
     *
     * @param sorting_result_station_id
     * @return
     */
    public List<Map<String, Object>> findSortingResultStationIdState(String sorting_result_station_id) {
        return sortingResultPartsDao.findSortingResultStationIdState(sorting_result_station_id);
    }

    /**
     * 根据分拣结果工位表id 修改工件记录表状态为-1
     *
     * @param sorting_result_station_id
     */
    public void updateSortingResultStationIdState(String sorting_result_station_id) {
        sortingResultPartsDao.updateSortingResultStationIdState(sorting_result_station_id);
    }

    public List<SortingResultParts> findByPartSizeTypeId(String partSizeTypeId) {
        return sortingResultPartsDao.findByPartSizeTypeId(partSizeTypeId);
    }

    public Map<String, Object> findSortingResultData( String station_no) {
        Map<String, Object> jsonObject = new HashMap<>();
        Map<String, Object> paramMap = new HashMap<String, Object>();
        paramMap.put("station_no", station_no);
        // String sql = "select c.qty,c.need_grab_qty,t.task_status," +
        //         " (select count(1) from sorting_result_parts d where d.sorting_result_station_id = c.id and sorted_state = -1) num_1," +
        //         " (select count(1) from sorting_result_parts d where d.sorting_result_station_id = c.id and sorted_state = 1) num1," +
        //         " (select count(1) from sorting_result_parts d where d.sorting_result_station_id = c.id and sorted_state = 2) num2," +
        //         " (select count(1) from sorting_result_parts d where d.sorting_result_station_id = c.id and sorted_state = 3) num3," +
        //         " (select count(1) from sorting_result_parts d where d.sorting_result_station_id = c.id and sorted_state = 4) num4," +
        //         " (select count(1) from sorting_result_parts d where d.sorting_result_station_id = c.id and sorted_state = 5) num5," +
        //         " (select count(1) from sorting_result_parts d where d.sorting_result_station_id = c.id and sorted_state = 7) num7," +
        //         " (select count(1) from sorting_result_parts d where d.sorting_result_station_id = c.id and sorted_state in (98,99)) num98_99" +
        //         " from  steel_realtimes a " +
        //         " left join sorting_results b on a.task_no = b.task_no" +
        //         " left join sorting_result_stations c on b.id = c.sorting_results_id" +
        //         " left join tasks t on t.task_no = a.task_no " +
        //         " where c.station_no2 =:station_no and t.task_status = 1";
        /**
         * 2026年2月2日11:17:57
         * 子一个子查询count( 1 )修改为count(DISTINCT d.sort_number)
         * 修复问题，希腊项目出现主页工件总数量出现错误，出现原因sorting_result_parts表出现工位不同，工件序号相同的重复数据
         */
        String sql = "SELECT  " +
                " sum(( SELECT count(DISTINCT d.sort_number) FROM sorting_result_parts d WHERE d.task_no = b.task_no and sorting_result_station_id != 'STOCK' )) qty," +
                " sum(( SELECT count( 1 ) FROM sorting_result_parts d WHERE d.task_no = b.task_no and sorting_result_station_id != 'STOCK' and d.station_no2 = '"+station_no+"' AND sorted_state not in (8,9,10,11,30) )) need_grab_qty,  " +
                " t.task_status,  " +
                " t.pause_status,  " +
                " t.force_finish_status,  " +
                " sum(( SELECT count( 1 ) FROM sorting_result_parts d WHERE d.task_no = b.task_no and sorting_result_station_id != 'STOCK'  and d.station_no2 = '"+station_no+"' AND sorted_state = - 1 )) num_1,  " +
                " sum(( SELECT count( 1 ) FROM sorting_result_parts d WHERE d.task_no = b.task_no and sorting_result_station_id != 'STOCK'  and d.station_no2 = '"+station_no+"' AND sorted_state = 1 )) num1,  " +
                " sum(( SELECT count( 1 ) FROM sorting_result_parts d WHERE d.task_no = b.task_no and sorting_result_station_id != 'STOCK'  and d.station_no2 = '"+station_no+"' AND sorted_state = 2 )) num2,  " +
                " sum(( SELECT count( 1 ) FROM sorting_result_parts d WHERE d.task_no = b.task_no and sorting_result_station_id != 'STOCK'  and d.station_no2 = '"+station_no+"' AND sorted_state in (3,12) )) num3,  " +
                " sum(( SELECT count( 1 ) FROM sorting_result_parts d WHERE d.task_no = b.task_no and sorting_result_station_id != 'STOCK'  and d.station_no2 = '"+station_no+"' AND sorted_state = 4 )) num4,  " +
                " sum(( SELECT count( 1 ) FROM sorting_result_parts d WHERE d.task_no = b.task_no and sorting_result_station_id != 'STOCK'  and d.station_no2 = '"+station_no+"' AND sorted_state = 5 )) num5,  " +
                " sum(( SELECT count( 1 ) FROM sorting_result_parts d WHERE d.task_no = b.task_no and sorting_result_station_id != 'STOCK'  and d.station_no2 = '"+station_no+"' AND sorted_state = 7 )) num7,  " +
                " sum((  " +
                " SELECT  " +
                "  count( 1 )   " +
                " FROM  " +
                "  sorting_result_parts d   " +
                " WHERE  " +
                "  d.task_no = b.task_no and d.station_no2 = '"+station_no+"'  " +
                " AND sorted_state IN ( 98, 99 ))) num98_99   " +
                "FROM  " +
                " sorting_results b  " +
                " LEFT JOIN sorting_result_stations c ON b.id = c.sorting_results_id  " +
                " LEFT JOIN tasks t ON t.task_no = b.task_no and t.station_no = c.station_no2   " +
                "WHERE  " +
                " c.station_no2 =:station_no   " +
                " AND t.task_status = 1";
        List<Map<String, Object>> mapList = sortingResultPartsDao.findBySql(sql, paramMap);

        if (mapList.size() > 0) {
            jsonObject = mapList.get(0);
            List<GotPositionNotReturnResult> gotPositionNotReturnResultList = gotPositionNotReturnResultService.findListByField("station_no2",station_no);
            jsonObject.put("gotPositionNotReturnResultSize", gotPositionNotReturnResultList.size());
        }
        List<Station> stations = cloudStations(0, station_no, null, 3);
        Map<String, String> stationType = DictionaryCacheService.getMapByGroup("station_type");
        if(!stations.isEmpty()){
            StringBuilder disabled_stations = new StringBuilder();
            for(int i=0;i<stations.size();i++){
                Station stationL3 = stations.get(i);
                disabled_stations.append(stationL3.getIsRobotLineType()?stationL3.getStationShortName():stationType.get(stationL3.getStationType()+""));
                if(i != stations.size()-1){
                    disabled_stations.append("，");
                }
            }
            jsonObject.put("disabled_stations",disabled_stations.toString());
        }
        return jsonObject;
    }

    public List<Map<String, Object>> findPalletInfors(String current_batch, String station_no, String status) {
        Map<String, Object> paramMap = new HashMap<String, Object>();
        String sql = "select a.id parent_id,b.id,a.sort_station_no,b.start_time,b.end_time,a.task_no,a.pallet_position_no,b.part_model," +
                "(select d.name from pl_dictionary d where d.parent = '542db0d8b9be43e0becdb07452126f52' and d.code = a.status ) status_str,(  " +
                " SELECT  " +
                "  d.NAME   " +
                " FROM  " +
                "  pl_dictionary d   " +
                " WHERE  " +
                "  d.parent = 'a16b45ad68b44a0785aeea8e1b325cc7'   " +
                "  AND d.CODE = b.coding_status   " +
                " ) coding_status_str,  " +
                " a.STATUS,a.status,b.sub_pallet_no,a.casing_model,  " +
                " b.new_sort_number,  " +
                " b.coding_status,  " +
                " a.sort_number  as a_number ,  " +
                " a.start_time as a_time" +
                " from virtual_pallets a left join virtual_pallet_parts b on a.id = b.virtual_pallet_id " +
                " where  b.id is not null  ";
        if (StringUtils.isNotEmpty(current_batch)) {
            VirtualPallets virtualPallets = virtualPalletsService.findByID(current_batch);
            int status1 = virtualPallets.getStatus();
            if(StringUtils.isEmpty(station_no)){
                if(status1 == 5 )
                    station_no = virtualPallets.getStack_station_no();
                else
                    station_no = virtualPallets.getSort_station_no();
            }
            paramMap.put("status", virtualPallets.getStatus()); // //1分拣进行中，2分拣已完成，3打码进行中，4打码已完成，5码盘进行中
            sql += " and a.status =:status ";
            paramMap.put("current_batch", current_batch);
            sql += " and a.id =:current_batch ";
        }
        if (StringUtils.isNotEmpty(station_no)) {
            Station stationByNo = getStationByNo(station_no);
            if(stationByNo.getIsStackType()){
                sql += " and a.stack_station_no =:station_no  ";
            }else{
                sql += " and a.sort_station_no =:station_no "; //and b.coding_status = -1  //-1未打码，0打码失败，1打码成功，2异常报警，99跳过
            }
            paramMap.put("station_no", station_no);
        }
        if (StringUtils.isNotEmpty(status)) {
            paramMap.put("status", status);
            sql += " and a.status =:status ";
        }
        sql += "  order by b.entity_createdate ";

        List<Map<String, Object>> resultList = sortingResultPartsDao.findBySql(sql, paramMap);
        if(resultList != null && resultList.size() > 0){
            List<GotPositionNotReturnResult> gotPositionNotReturnResultList = gotPositionNotReturnResultService.findListByField("station_no2",station_no);
            resultList.get(0).put("gotPositionNotReturnResultSize", gotPositionNotReturnResultList.size());
        }
        return resultList;
    }
    //1分拣进行中，2分拣已完成，3打码进行中，4打码已完成，5码盘进行中
    public List<Map<String, Object>> findSelectBatchs(int type) {
        Map<String, Object> paramMap = new HashMap<String, Object>();
        String sql = "select a.id,a.sort_station_no,a.start_time,a.end_time,a.task_no,a.pallet_position_no,a.status," +
                "(select d.name from pl_dictionary d where d.parent = '542db0d8b9be43e0becdb07452126f52' and d.code = a.status ) status_str" +
                " from virtual_pallets a  where  a.status in ("+(type==3?"2,3,4":"2,4,5")+") order by a.entity_createdate "; //where  a.status != 5
        return sortingResultPartsDao.findBySql(sql, paramMap);
    }

    public List<Map<String, Object>> findSortingSuccessNum(String taskNo, String station_no, String thirdStationStationNo, Integer sorted_state) {
        return sortingResultPartsDao.findSortingSuccessNum(taskNo, station_no, thirdStationStationNo, sorted_state);
    }

    public void updateSortedState(String stationNo2, String partModel, int sortNumber, int sortedState) {
        sortingResultPartsDao.updateSortedState(stationNo2, partModel, sortNumber, sortedState);
    }

    public List<Map<String, Object>> getSortingResultParts(String taskNo, String virtualPalletPositionNo, String stationNo2, int sortedState) {
        return sortingResultPartsDao.getSortingResultParts(taskNo, virtualPalletPositionNo, stationNo2, sortedState);
    }


    /**
     * 根据“分拣结果工位记录ID”从“分拣/码盘结果工件记录表”查询状态不为“分拣（码盘）成功（5）”的工件数量。
     *
     * @param resultId
     * @return
     */
    public List<Map<String, Object>> findByResultId(String resultId) {
        return sortingResultPartsDao.findByResultId(resultId);
    }

    /**
     * 根据“分拣结果工位记录ID”从“分拣/码盘结果工件记录表”删除“分拣状态”不为5的工件。
     *
     * @param resultId
     */
    public void deleteByResultId(String resultId,String status) {
        sortingResultPartsDao.deleteByResultId(resultId,status);
    }

    /**
     * 根据分拣结果工位记录ID和工件序号修改“分拣/码盘结果工件记录表”的开始时间为当前时间
     *
     * @param sorting_result_station_id
     * @param sort_number
     */
    public void updateByResultStationIdAndSortNumber(String sorting_result_station_id, int sort_number) {
        sortingResultPartsDao.updateByResultStationIdAndSortNumber(sorting_result_station_id, sort_number);
    }


    public List<Map<String, Object>> findByTaskAndStation(String task_no, String station2) {
        return sortingResultPartsDao.findByTaskAndStation(task_no, station2);
    }

    public void updateStatusByTaskNoAndSortNo(String task_no, Integer sort_number, Integer sortStatus,String station_no) {
        sortingResultPartsDao.updateStatusByTaskNoAndSortNo(task_no, sort_number, sortStatus,station_no);
    }


    public List<Map<String, Object>> findDataByTaskAndStation(String task_no, String station_no) {
        return sortingResultPartsDao.findDataByTaskAndStation(task_no,station_no);
    }

    /**
     *
     * @param task_no 任务号
     * @param station_no2 二级工位
     * @param sort_status 可以为null 空的时候查询结果表的所有状态工件
     * @return
     */
    public List<SortingResultParts> findDataByTaskAndStation2(String task_no, String station_no2,Integer sort_status) {
        SortingResults sortingResults = sortingResultsService.findByField("task_no", task_no);
        if (sortingResults==null){
            return new ArrayList<>();
        }
        SortingResultStations sortingResultStations = sortingResultStationsService.findByStationAndSortingId(station_no2,sortingResults.getId());
        if (sortingResultStations==null){
            return new ArrayList<>();
        }
        return sortingResultPartsDao.findDataByTaskAndStation2(sortingResultStations.getId(),sort_status);

    }

    public List<SortingResultParts> findDataByTask(String task_no,Integer sort_status) {
        ArrayList<SortingResultParts> sortingResultParts = new ArrayList<>();
        SortingResults sortingResults = sortingResultsService.findByField("task_no", task_no);
        if (sortingResults==null){
            return new ArrayList<>();
        }
        List<SortingResultStations> sortingResultStations = sortingResultStationsService.findListByField("sorting_results_id", sortingResults.getId());
        for (int i = 0; i < sortingResultStations.size(); i++) {
            SortingResultStations resultStations = sortingResultStations.get(i);
            List<SortingResultParts> dataByTaskAndStation2 = sortingResultPartsDao.findDataByTaskAndStation2(resultStations.getId(), sort_status);
            sortingResultParts.addAll(dataByTaskAndStation2);
        }
        return sortingResultParts;

    }

    public List<Map<String, Object>> findStatusByTaskAndStation(String task_no, String station_no) {
        return sortingResultPartsDao.findStatusByTaskAndStation(task_no,station_no);
    }

    public void updateStatus(String task_no, String stationNo2, int status,int newStatus) {
        sortingResultPartsDao.updateStatus(task_no,stationNo2,status,newStatus);
    }

    public void updateSortedStatus(String task_no, String stationNo2, int status,int newStatus) {
        sortingResultPartsDao.updateSortedStatus(task_no,stationNo2,status,newStatus);
    }

    public String getPartMatchList(QueryCondition condition,boolean needPage) {
        return sortingResultPartsDao.getPartMatchList(condition, needPage);
    }

    public void exportCode(JSONObject jsonObject, HttpServletResponse response) {
        JSONArray data = jsonObject.getJSONArray("data");
        List<Map<String, Object>> datas = new ArrayList<>();
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        if (null != data && data.size() > 0) {
            for (int i = 0; i < data.size(); i++) {
                JSONObject jsonObj = data.getJSONObject(i);
                String start_timeStr = jsonObj.getString("start_time");
                String end_timeStr = jsonObj.getString("end_time");
                if (StringUtils.isNotEmpty(start_timeStr)) {
                    OffsetDateTime offsetDateTime = OffsetDateTime.parse(start_timeStr, DateTimeFormatter.ISO_OFFSET_DATE_TIME);
                    // 将 OffsetDateTime 转换为 Date 对象
                    Date date = Date.from(offsetDateTime.toInstant());
                    // 使用 SimpleDateFormat 格式化 Date 对象
                    String formattedStartTime = simpleDateFormat.format(date);
                    jsonObj.put("start_time", formattedStartTime);
                }
                if (StringUtils.isNotEmpty(end_timeStr)) {
                    OffsetDateTime offsetDateTime = OffsetDateTime.parse(end_timeStr, DateTimeFormatter.ISO_OFFSET_DATE_TIME);
                    // 将 OffsetDateTime 转换为 Date 对象
                    Date date = Date.from(offsetDateTime.toInstant());
                    // 使用 SimpleDateFormat 格式化 Date 对象
                    String formattedStartTime = simpleDateFormat.format(date);
                    jsonObj.put("end_time", formattedStartTime);
                }
                // 将JSONObject转换为Map
                Map<String, Object> map = JSON.parseObject(jsonObj.toJSONString(), Map.class);
                datas.add(map);
            }
        }
        String title = "工件码盘结果查询统计表";
        List<Column> cs = new ArrayList<>();
        cs.add(new Column("no","序号"));
        cs.add(new Column("station_name","工位名称"));
        cs.add(new Column("station_no","一级工位"));
        cs.add(new Column("station_no2","二级工位"));
        cs.add(new Column("station_no3","三级工位"));
        cs.add(new Column("part_model","工件型号"));
        cs.add(new Column("part_no","工件SN"));
        cs.add(new Column("size_type_name","尺寸类型"));
        cs.add(new Column("sortedStr","码盘状态"));
        cs.add(new Column("start_time","开始时间"));
        cs.add(new Column("end_time","结束时间"));
        ExportExcel excel = new ExportExcel(title, cs, datas);
        try {
            excel.export(response);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void updateSortedStatus(String ids, Integer sorted_state) {
        sortingResultPartsDao.updateSortedStatus(ids,sorted_state);
    }

    public void updateSortedStatus(String ids, Integer sorted_state,String[] splitId){
       //未码盘0： -1未分拣、5分拣（码盘）成功、9人工分拣失败、10配置端拾器失败、11无需分拣、20叠件无法抓取、98自动强制结束、99手动强制结束
        Integer stack_status = 0;
        //码盘失败2： 1无工件、2未识别、3抓取失败分拣（码盘）失败、4无法分拣（超出托盘）、6托盘无法放置该工件（虚拟托盘剩余空间不足）、7行程受限无法抓取、8人工分拣（码盘）成功、12码盘失败、30流件、40无打磨轨迹、81（非分拣码盘）成功、82（非分拣码盘）失败
        Integer[] palletFailed = new Integer[]{1, 2, 3, 4, 6, 7, 8, 12, 30, 40, 81, 82};
        if(Arrays.asList(palletFailed).contains(sorted_state)){
            stack_status = 2;
        }
        /**
         * 如果选中的工件对应的“任务编号”和“工件序号”不为空，则，
         * 根据“任务编号”和“工件序号”，通过通过“生产任务表”和“生产任务子表”联表查询，获取“任务工件数据”。
         */
        /**
         * 否则通过“生产任务表”和“生产任务子表”联表查询，查询条件：S任务状态为“1（执行中）或3（已完成任务）”，
         * 工件型号为选择的工件型号，工件SN为选择数据的工件SN，按照任务状态正序排序。取第一个
         */
        for (int i = 0; i < splitId.length; i++) {
            SortingResultParts sortingResultParts = findByID(splitId[i]);
            String task_no = sortingResultParts.getTask_no();
            Integer sort_number = sortingResultParts.getSort_number();

            String part_model = sortingResultParts.getPart_model();
            String part_no = sortingResultParts.getPart_no();
            List<Map<String, Object>> taskNoAndSortNumber = null;
            if (task_no!=null&&!"".equals(task_no) && sort_number!=null){
                taskNoAndSortNumber = receiveTaskDao.findTaskNoAndSortNumber(task_no, sort_number);
            }else{
                taskNoAndSortNumber = receiveTaskDao.findTaskNoAndSortNumber(part_model, part_no);
            }
            if (taskNoAndSortNumber!=null&&taskNoAndSortNumber.size()>0){
                //判断历史表中有没有数据
                PalletPreAllocatePartHistories partHistories = palletPreAllocatePartHistoriesService.findByTaskNoAndSortNumber(task_no, sort_number);
                if (partHistories!=null){
                    partHistories.setStatus(1);
                    partHistories.setStack_status(2);
                    partHistories.setAllocated(0);
                    palletPreAllocatePartHistoriesService.save(partHistories);
                }else {
                    //获取预分配实时表数据并删除该数据
                    PalletPreAllocatePartRealtimes partRealtime = palletPreAllocatePartRealtimesService.findByTaskNoAndSortNumber(task_no, sort_number);
                    if (partRealtime!=null){
                        palletPreAllocatePartRealtimesService.delete(partRealtime.getId());
                    }
                    String stationNo2 = sortingResultParts.getStation_no2();
                    /**
                     * 给“托盘预分配工件历史表”添加工件数据，插入数据字段描述如下：
                     * Id：“stock_”+uuid。
                     * 任务编号：“任务工件数据”中的任务编号。
                     * 套料图型号：“任务工件数据”中的套料图型号。
                     * 工件型号：选择的工件型号。
                     * 工件序号：“任务工件数据”中的工件序号。
                     * 工件尺寸类型编号：选择的尺寸类型。
                     * 工件SN：选择的工件SN。
                     * 同工件形状组名：“任务工件数据”中的同工件形状组名。
                     * 工件流向：“任务工件数据”中的工件流向。
                     * 图形码内容：“任务工件数据”中的图形码内容。
                     * 明码内容：“任务工件数据”中的同明码内容。
                     * 分拣状态：1（分拣成功）。
                     * 是否曾经分拣：0（否）。
                     */
                    Map<String, Object> map = taskNoAndSortNumber.get(0);
                    PalletPreAllocatePartHistories palletPreAllocatePartHistories = new PalletPreAllocatePartHistories();
                    String uuid = UUID.randomUUID().toString().replace("-", "");
                    palletPreAllocatePartHistories.setId("stock_"+uuid);
                    palletPreAllocatePartHistories.setTask_no(StringUtils.getStringValue(map.get("task_no")));
                    palletPreAllocatePartHistories.setPart_model(part_model);
                    palletPreAllocatePartHistories.setSort_number(StringUtils.getIntegerValue(map.get("sort_number")));
                    palletPreAllocatePartHistories.setSize_type_no(sortingResultParts.getSize_type_no());
                    palletPreAllocatePartHistories.setPallet_no(part_no);
                    palletPreAllocatePartHistories.setPart_group_name(StringUtils.getStringValue(map.get("part_group_name")));
                    palletPreAllocatePartHistories.setPart_flow(StringUtils.getStringValue(map.get("part_flow")));
                    palletPreAllocatePartHistories.setGraph_code_content(StringUtils.getStringValue(map.get("graph_code_content")));
                    palletPreAllocatePartHistories.setPlain_code_content(StringUtils.getStringValue(map.get("plain_code_content")));
                    palletPreAllocatePartHistories.setStatus(1);
                    palletPreAllocatePartHistories.setSorted_ever(0);
                    palletPreAllocatePartHistories.setCasing_model(StringUtils.getStringValue(map.get("casing_model")));
                    palletPreAllocatePartHistories.setCasing_part_id(part_model+"="+sort_number);
                    palletPreAllocatePartHistories.setCode_status(StringUtils.getIntegerValue(map.get("coding_result")));
                    palletPreAllocatePartHistories.setStack_status(stack_status);
                    palletPreAllocatePartHistories.setStation_no(sortingResultParts.getStation_no());
                    palletPreAllocatePartHistories.setSort_station(stationNo2);
                    palletPreAllocatePartHistoriesService.save(palletPreAllocatePartHistories);
                }

            }
        }
        sortingResultPartsDao.updateSortedStatus(ids,sorted_state);
    }

    public List<SortingResultParts> findAllByStation() {
        return sortingResultPartsDao.findAllByStation();
    }
/*
    public void updateByResultStationIdAndSortedState(String sortingResultStationsId,String station ,int sorted_state, int new_sorted_state) {
        sortingResultPartsDao.updateByResultStationIdAndSortedState(sortingResultStationsId,station,sorted_state,new_sorted_state);
    }*/

    /**
     * @param dataType 数据类型
     * @param startTime 开始时间
     * @param isProcessed 是否已处理
     * @param sortingStationNo 分拣工位
     * @param stationNo 停靠位
     * */
    public List<SortingResultParts> getByParams(Integer dataType,Date startTime,Integer isProcessed,
                                                String sortingStationNo, String stationNo ,String sortedStatus){
        return sortingResultPartsDao.getByParams(dataType,startTime,isProcessed,sortingStationNo,stationNo,sortedStatus);
    }

    public void updateIsProcessedByID(String id,Integer isProcessed){
        sortingResultPartsDao.updateIsProcessedByID(id,isProcessed);
    }

    public SortingResultParts findByResultStationIdAndSortNumber(String sortResultId, int palletPre_sort_number1) {
        return sortingResultPartsDao.findByResultStationIdAndSortNumber(sortResultId,palletPre_sort_number1);

    }

    public List<Map<String, Object>> queryByTaskNoAndSortNumber(String taskNo, int palletPreSortNumber1) {
        return sortingResultPartsDao.queryByTaskNoAndSortNumber(taskNo,palletPreSortNumber1);
    }

    public void deleteByTaskNoAndSortNumber(String taskNo, Integer sortNumber) {
        sortingResultPartsDao.deleteByTaskNoAndSortNumber(taskNo,sortNumber);
    }

    public void updateStatusById(String sortPartId, int status) {
        sortingResultPartsDao.updateStatusById(sortPartId,status);
    }

    public void delByTaskNoAndSortNo(String taskNo, Integer sortNumber,String sorting_result_station_id){
        sortingResultPartsDao.delByTaskNoAndSortNo(taskNo,sortNumber,sorting_result_station_id);
    }

    public void exportManufactureResult(QueryCondition queryCondition, HttpServletResponse response) {
        queryCondition.setPageSize(-1);
        Page<Map<String, Object>> manufactureResultList = sortingResultPartsDao.findPage(queryCondition);
        List<Map<String, Object>> data = manufactureResultList.getData();
        List<Map<String, Object>> datas = new ArrayList<>();
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        if (null != data && data.size() > 0) {
            for (int i = 0; i < data.size(); i++) {
                Map<String, Object> objectMap = data.get(i);
//                Date start_timeStr = (Date) objectMap.get("start_time");
//                Date end_timeStr = (Date) objectMap.get("end_time");
//                if (start_timeStr != null) {
//                    String formattedStartTime = simpleDateFormat.format(start_timeStr);
//                    objectMap.put("start_time", formattedStartTime);
//                }
//                if (end_timeStr != null) {
//                    String formattedStartTime = simpleDateFormat.format(end_timeStr);
//                    objectMap.put("end_time", formattedStartTime);
//                }
                datas.add(objectMap);
            }
        }
        String title = "工件生产数量统计详情";
        List<Column> cs = new ArrayList<>();
        cs.add(new Column("no", "序号"));
        cs.add(new Column("start_time", "生产日期"));
        cs.add(new Column("station_name", "工位名称"));
        cs.add(new Column("part_model", "工件型号"));
        cs.add(new Column("process_name", "工序名称"));
        cs.add(new Column("qty", "总数量"));
        cs.add(new Column("successful", "成功数量"));
        cs.add(new Column("lose", "失败数量"));
        ExportExcel excel = new ExportExcel(title, cs, datas);
        try {
            excel.export(response);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public SortingResultParts findByTaskAndSortNo(String taskNo, Integer resultSortNo,Station stationByNoL3) {
        return sortingResultPartsDao.findByTaskAndSortNo(taskNo,resultSortNo,stationByNoL3);
    }

    public SortingResultParts findByResultStationIdAndTaskNoAndSortNumber(String sortResultId, int sort_number, String task_no) {
        return sortingResultPartsDao.findByResultStationIdAndTaskNoAndSortNumber(sortResultId,sort_number,task_no);
    }

    /**
     * 删除同一个工位多次停靠当前工件数据
     * @param taskNo
     * @param sattionNo2
     */
    public void deleteSameStationMultipleStopResultData(String taskNo,String sattionNo2,String sorting_result_station_id){
        List<Map<String, Object>> dataList = findListBySql("select casing_model,sort_number from PALLET_PRE_ALLOCATE_PART_REALTIMES where task_no='"+taskNo+"' and station_no!=''",null);
        for(Map<String, Object> map : dataList){
            int sort_number = StringUtils.getIntegerValue(map.get("sort_number"));
            String sql = "delete from SORTING_RESULT_PARTS where sorting_result_station_id = '" + sorting_result_station_id + "' and station_no2='"+sattionNo2+"' and sort_number="+sort_number;
            execteSql(sql,null);
        }
    }

    public void updateData(String stationNo, String taskNo, String sortNo) {
        sortingResultPartsDao.updateData(stationNo,taskNo,sortNo);
    }
}
