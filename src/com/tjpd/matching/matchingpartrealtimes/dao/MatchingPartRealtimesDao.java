package com.tjpd.matching.matchingpartrealtimes.dao;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.matching.matchingpartrealtimes.domain.MatchingPartRealtimes;
import com.tjpd.matching.sourcepalletpreplan.domain.SourcePalletPreplan;
import com.tjpd.matching.tasktargetpallets.domain.TaskTargetPallets;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.page.Filter;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.util.StringUtils;
import org.apache.commons.lang3.ArrayUtils;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.stream.Collectors;

/**
 * @author hanyubao
 */
@Repository
public class MatchingPartRealtimesDao extends BaseDao<MatchingPartRealtimes> {
    public List<MatchingPartRealtimes> findPartRemalatimes(String pallet_no,int palletUsage) {
        String jpql = "";
        HashMap<String, Object> map = new HashMap<>();
        if (palletUsage == 1){
            jpql = "from MatchingPartRealtimes  where source_pallet_no=:source_pallet_no and status=:status";
            map.put("source_pallet_no",pallet_no);
        }else {
            jpql = "from MatchingPartRealtimes  where target_pallet_no=:source_pallet_no and status=:status";
            map.put("target_pallet_no",pallet_no);
        }
        map.put("status",5);
        return super.findAll(jpql,map);
    }

    public List<MatchingPartRealtimes> getMatchingPartRealtimes(String partModel,Integer sortNo,String taskNo,String stationNo3,
                                                                String sourcePalletNo,String targetPalletNo,
                                                                Integer status,boolean isEqualsStatus){
        String hql = "from MatchingPartRealtimes where 1=1 ";
        Map<String, Object> param = new HashMap<String, Object>();
        if(StringUtils.isNotEmpty(partModel)){
            param.put("partModel", partModel);
            hql += " and part_model =:partModel";
        }
        if(sortNo != null){
            param.put("sortNo", sortNo);
            hql += " and sort_number =:sortNo";
        }
        if(StringUtils.isNotEmpty(taskNo)){
            param.put("task_no", taskNo);
            hql += " and task_no =:task_no";
        }
        if(StringUtils.isNotEmpty(stationNo3)){
            param.put("stationNo3", stationNo3);
            hql += " and station_no3 =:stationNo3";
        }
        if(StringUtils.isNotEmpty(sourcePalletNo)){
            param.put("sourcePalletNo", sourcePalletNo);
            hql += " and source_pallet_no =:sourcePalletNo";
        }
        if(StringUtils.isNotEmpty(targetPalletNo)){
            param.put("targetPalletNo", targetPalletNo);
            hql += " and target_pallet_no =:targetPalletNo";
        }
        if(status != null){
            param.put("status", status);
            if(isEqualsStatus){
                hql += " and status =:status";
            }else{
                hql += " and status !=:status";
            }
        }
        hql += " ORDER BY layer_number, sort_number";
        return findAll(hql,param);
    }

    /**
     *  根据层数和任务编号查询配盘合盘工件实时表 查询当前层任务所需的工件数量  配盘任务按照0层处理
     * @param layer_number 层数
     * @param task_no  任务编号
     * @return
     */
    public List<Map<String, Object>> findUpFollowPartModel(int layer_number,String task_no){
        HashMap<String, Object> map = new HashMap<>();
        String hql = "select part_model,count( id ) as number from matching_part_realtimes where layer_number =:layer_number and task_no =:task_no and status =:status group by part_model ";
        map.put("task_no",task_no);
        map.put("layer_number",layer_number);
        map.put("status",-1);
        return  findBySql(hql, map);
    }

    public Object queryInfo(String task_no, String target_pallet_no) {
        String sql = "select count(*) from matching_part_realtimes where task_no = " + "'" + task_no + "'" + " and target_pallet_no = " + "'" + target_pallet_no + "' and status =5";
        Object result = super.findSingleResultBySql(sql);
        return result;
    }

    public List<Map<String, Object>> queryFormData(String task_no,String target_pallet_no) {
        String sql = "SELECT SUBSTRING_INDEX(part_model, '$$', 1) AS trimmed_part_model, COUNT(*) AS total_count, COUNT(CASE WHEN status = 5 THEN 1 END) AS status_5_count " +
                "FROM matching_part_realtimes " +
                "WHERE task_no = "+"'"+task_no+"' and target_pallet_no = '" + target_pallet_no +
                "' GROUP BY trimmed_part_model";
        List<Map<String, Object>> mapList = super.findBySql(sql);
        return mapList;
    }
    /**
     * @author maohaiyang
     * @des: 根据任务编号删除配盘合盘工件实时表
     * @date 2023/10/24
     */
    public void deleteByTaskNo(String taskNo) {
        /**
         * 多方调用，别乱改
         */
        String sql = "DELETE FROM matching_part_realtimes WHERE task_no='" + taskNo + "'";
        execteSql(sql, null);
    }

    public MatchingPartRealtimes queryMatchingPartRealTime(String station_no3, String sort_number) {
        String jpql = "from MatchingPartRealtimes where status=:status and station_no3=:station_no3 and sort_number=:sort_number";
        HashMap<String, Object> map = new HashMap<>();
        map.put("status",0);
        map.put("station_no3",station_no3);
        map.put("sort_number",Integer.parseInt(sort_number));
        MatchingPartRealtimes matchingPartRealtimes = super.find(jpql,map);
        return matchingPartRealtimes;
    }

    public List<Map<String, Object>> queryPartModel(String palletNo, String taskNo) {
        String sql = "select * from matching_part_realtimes  where STATUS in (0,-1) and source_pallet_no = " + "'" + palletNo + "' and task_no = '" + taskNo + "'";
        List<Map<String, Object>> mapList = super.findBySql(sql);
        return mapList;
    }

//    public List<Map<String, Object>> queryListByStatus(String no,String name) {
//        String column;
//        if ("任务编号".equals(name)){
//            column = "task_no";
//        }else {
//            column = "station_no3";
//        }
//        String sql = "select * from matching_part_realtimes where status !=5 and "+column + "="+"'"+no+"'";
//        List<Map<String, Object>> mapList = super.findBySql(sql);
//        return mapList;
//    }

    public List<Map<String, Object>> queryListByStatus(String task_no,String station_no3){
        String sql = "select * from matching_part_realtimes where status !=5 and station_no3 = '"+station_no3+"' and task_no = '"+task_no+"'";
        return super.findBySql(sql);
    }
    public List<Map<String, Object>> queryListByStatus(String task_no){
        String sql = "select * from matching_part_realtimes where status !=5 and task_no = '"+task_no+"'";
        return super.findBySql(sql);
    }

    public List<Map<String, Object>> queryGrabType(String task_no){
        String sql = "select grab_type from matching_part_realtimes where status !=5 and task_no = '"+task_no+"' GROUP BY grab_type ";
        return super.findBySql(sql);
    }

    public void updByPalletNo(String no,String name) {
        String sql;
        if ("来料托盘".equals(name)){
            sql = "update matching_part_realtimes set source_pallet_position_no = '',source_pallet_no = '',status = -1" +
                    " where source_pallet_no = "+"'"+no+"'"+" and status != 5";
        }else {
            sql = "update matching_part_realtimes set target_pallet_position_no = '',target_pallet_no = '',target_ccs_pallet_no = '',status = -1" +
                    " where target_pallet_no = "+"'"+no+"'"+" and status != 5";
        }

        execteSql(sql,null);
    }

    /**
     *
     * @param task_no 任务号
     * @param status 状态  如：0为status = 0;5为status = 5;-5为status != 5。
     * @return
     */
    public List<Map<String, Object>> querySortingData(String task_no,Integer status) {
        String sql;
        if (status == 0){
            sql = "select * from matching_part_realtimes where status = 0 and task_no = "+"'"+task_no+"'";
        }else if (status == -5){
            sql = "select * from matching_part_realtimes where status != 5 and task_no = "+"'"+task_no+"'";
        }else {
            sql = "select * from matching_part_realtimes where task_no = "+"'"+task_no+"'";
        }
        List<Map<String, Object>> mapList = super.findBySql(sql);
        return mapList;
    }

    public void updByTaskNoAndStatus(String task_no,Integer task_status) {
        String sql = "update matching_part_realtimes set source_pallet_no = '',source_pallet_position_no='',source_ccs_pallet_no = ''," +
                "target_pallet_no = '',target_pallet_position_no = '',target_ccs_pallet_no = '',status = -1"+
                " where task_no = "+"'"+task_no+"'"+" and status != 5";
        execteSql(sql,null);
    }

    public void updateIsUsedByTaskNoAndSourcePalletNo(String task_no, String sourcePalletNo, String oldUsedStatus, String newUsedStatus) {
        String sql = "update matching_part_realtimes set is_used = '" + newUsedStatus + "' "+
                " where status = 5 and task_no = "+"'"+task_no+"'"+" and source_pallet_no = '" +sourcePalletNo+ "' ";
        if(StringUtils.isNotEmpty(oldUsedStatus)){
            sql += " and is_used = '"+oldUsedStatus+"'";
        }
        execteSql(sql,null);
    }

    public List<Map<String, Object>> findByTPNAndMatchStatus(String pallet_no, int status) {
        String sql = "select part_model,graph_code_content,plain_code_content,source_ccs_pallet_no" +
                " from matching_part_realtimes where target_pallet_no =" + "'" + pallet_no + "'" + " and status =" + "'" + status + "'";
        return super.findBySql(sql);
    }

    public List<Map<String,Object>> queryPartList(String task_no,String station_no3,Integer status) {
        ArrayList<Map<String,Object>> result = new ArrayList<>();
        String sql1 =
                "select min(layer_number) as minLayerNumber,part_model,count(part_model) as part_model_count from matching_part_realtimes " +
                "where task_no="+"'"+task_no+"'"+" and station_no3="+"'"+station_no3+"'"+" and status!="+status+" group by part_model,layer_number";
        return super.findBySql(sql1);
    }

    public List<Map<String, Object>> getPartsList(String basicPalletNo, String targetPalletNo, String task_no) {
        String sql = "select * from matching_part_realtimes " +
                " where  task_no='" + task_no + "'" +
                " and source_pallet_no= '" + basicPalletNo + "'" +
                " and target_pallet_no='" + targetPalletNo + "' " +
//                " AND layer_number = ( SELECT min( layer_number ) " +
//                " FROM matching_part_realtimes WHERE task_no = '"+task_no+"' " +
//                " AND source_pallet_no = '"+basicPalletNo+"' " +
//                " AND target_pallet_no = '"+targetPalletNo+"' )  " +
                " group by id order by layer_number,sort_number ";
        return super.findBySql(sql);
    }

    public List<Map<String, Object>> queryByCondition(String task_no, String partType, int status) {
        String sql = "select layer_number,grab_type from matching_part_realtimes where " +
                "task_no = '"+task_no+"' and size_type_no in ("+partType+") and status != "+status+
                " and layer_number= (select min( layer_number ) FROM matching_part_realtimes WHERE task_no = '"+task_no+"' and size_type_no in ("+partType+") and status != "+status+") " +
                "group by layer_number,size_type_no order by grab_type desc";
        return super.findBySql(sql);
    }

    public void updateByCondition(String parentId, String id, int status1,String task_no,int grabType,String partSizeTypes,int status2) {
        String sizeType = "('";
        String[] split = partSizeTypes.split(",");
        for (int i = 0; i < split.length; i++) {
            String type = split[i];
            if (type.equals("")){
                continue;
            }
            if (i!=split.length-1){
                sizeType += split[i]+"','";
            }else{
                sizeType += split[i]+"')";
            }
        }
        String sql =
                "UPDATE matching_part_realtimes AS mpr_to_update" +
                        " JOIN (" +
                        "    SELECT MIN(layer_number) AS min_layer_number" +
                        "    FROM matching_part_realtimes " +
                        "    WHERE task_no = '"+task_no+"' AND grab_type = "+grabType+" AND STATUS != " +status2 +
                        " AND size_type_no IN "+sizeType+" ) AS min_layer_table" +
                        " ON mpr_to_update.layer_number = min_layer_table.min_layer_number" +
                        " SET " +
                        "    mpr_to_update.station_no2 = '"+parentId+"'," +
                        "    mpr_to_update.station_no3 = '"+id+"'," +
                        "    mpr_to_update.STATUS = " + status1 +
                        " WHERE " +
                        "    mpr_to_update.task_no = '"+task_no+"' " +
                        "    AND mpr_to_update.grab_type =  " + grabType +
                        "    AND mpr_to_update.STATUS != " + status2 +
                        "    AND mpr_to_update.size_type_no in " + sizeType;
        execteSql(sql,null);
    }

    public List<Map<String, Object>> findByCondition(String task_no, String source_pallet_no) {
        String sql =
                "select is_used,part_model,status,count(1) as count from matching_part_realtimes where task_no = '"+task_no+"' and source_pallet_no = '"+source_pallet_no+"' group by part_model,status,is_used";
        List<Map<String, Object>> matchingPartRealTimeList = super.findBySql(sql);
        return matchingPartRealTimeList;
    }

    public List<Map<String, Object>> queryByLayerNumberAndPartType(String task_no, String partSizeTypeNos) {
        String sql =
                "select layer_number,size_type_no from matching_part_realtimes " +
                "where status !=5 and task_no = '"+task_no+"' and size_type_no in ("+partSizeTypeNos+")" +
                " and  layer_number= (select min( layer_number ) FROM matching_part_realtimes WHERE status !=5 and task_no = '"+task_no+"' and size_type_no in ("+partSizeTypeNos+") )" +
                " group by layer_number,size_type_no  order by size_type_no desc";
        return super.findBySql(sql);
    }

    public List<Map<String, Object>> getMarchSuccCount(String task_no,String stationNo, String source_pallet_no, int i,String isUsed) {
        String sql = "select part_model,count(1) as successQty " +
                "from matching_part_realtimes where station_no3 = '"+stationNo+"' " +
                "and task_no = '"+task_no+"' and source_pallet_no = '"+source_pallet_no+"' and status = "+i;
        if(StringUtils.isNotEmpty(isUsed)){
            sql += " and is_used = '" + isUsed + "'";
        }
        sql += " group by part_model";
        List<Map<String, Object>> matchingPartRealTimeList = super.findBySql(sql);
        return matchingPartRealTimeList;
    }

    public List<Map<String, Object>> getPartsSizeListMap(String task_no, String partSizeTypeNos, int matchingStatus) {
        String partSizeTypeNos2 = Arrays.stream(partSizeTypeNos.split(","))
                .map(item -> "'" + item + "'")
                .collect(Collectors.joining(","));
        String sql = "SELECT MIN(layer_number) AS layer_number,grab_type  " +
                " FROM MATCHING_PART_REALTIMES" +
                " WHERE task_no = '" +task_no+"'"+
                " AND size_type_no IN ("+partSizeTypeNos2+")" +
                " AND status != "+matchingStatus+
                " and  layer_number= (select min( layer_number ) FROM matching_part_realtimes WHERE status != "+matchingStatus+" and task_no = '"+task_no+"' and size_type_no in ("+partSizeTypeNos2+") )" +
                " GROUP BY " +
                "    grab_type" +
                " ORDER BY " +
                "  grab_type DESC;";
        return super.findBySql(sql);
    }

    public void updateMatchingPartRealtime(ArrayList<String> updateMatchingPartRealtimeIDList) {
        if(updateMatchingPartRealtimeIDList != null && updateMatchingPartRealtimeIDList.size() > 0){
            String sql = "update matching_part_realtimes set preplan_sortable = 0 where 1=1 ";
            if(updateMatchingPartRealtimeIDList.size() == 1){
                sql += " and id = "+"'"+updateMatchingPartRealtimeIDList.get(0)+"'";
            }else{
                String param = "";
                for(String s : updateMatchingPartRealtimeIDList){
                    param +="'" + s +"',";
                }
                if(param.endsWith(",")){
                    param = param.substring(0,param.length()-1);

                }
                sql += " and id in ("+param+")";
            }
            execteSql(sql,null);
        }
    }

    public List<Map<String, Object>> queryByPartModel(String task_no, String station_no3, int status) {
        String sql = "select part_model,count(1) as partQty from matching_part_realtimes where " +
                " task_no = '"+task_no+"' " +
                " and station_no3 = '"+station_no3+"' " +
                " and status != "+status+" " +
                " and  layer_number= (select min( layer_number ) FROM matching_part_realtimes WHERE status != "+status+" and task_no = '"+task_no+"' and station_no3 = '"+station_no3+"' )" +
                " group by layer_number,part_model ";
        return super.findBySql(sql);
    }

    public void updByCondition(int preplan_sortable, String source_pallet_no, String source_pallet_position_no, String source_ccs_pallet_no, String target_pallet_no, String target_pallet_position_no, String target_ccs_pallet_no, String task_no, String station_no3, String part_model,int qty) {
        String sql =
                "update matching_part_realtimes set " +
                "preplan_sortable = "+preplan_sortable+"," +
                "source_pallet_no = '"+source_pallet_no+"'," +
                "source_pallet_position_no = '"+source_pallet_position_no+"'," +
                "source_ccs_pallet_no = '"+source_ccs_pallet_no+"'," +
                "target_pallet_no = '"+target_pallet_no+"'," +
                "target_pallet_position_no = '"+target_pallet_position_no+"'," +
                "target_ccs_pallet_no = '"+target_ccs_pallet_no+"' " +
                "where task_no = '"+task_no+"'" +
                "and station_no3 = '"+station_no3+"' " +
                "and ( part_model = '"+part_model+"'  or part_model like '"+part_model+"$$%')" +
                " AND layer_number = (SELECT b.min_layer_number FROM ( " +
                        "SELECT min( a.layer_number ) AS min_layer_number FROM matching_part_realtimes a WHERE " +
                        "a.STATUS != 5 AND a.task_no = '"+task_no+"' AND a.station_no3 = '"+station_no3+"' AND (a.part_model = '"+part_model+"' or a.part_model like '"+part_model+"$$%') ) b )"+
                " and status != 5 limit "+qty;
        execteSql(sql,null);


    }

    public void updateDataByextErnalPartModel(Map<String, Object> map) {
        //map.put("palletPostStackPartId","combinetask$$"+casingModel+"$$"+matchingPartRealtimes.getSort_number());
        //                            map.put("request_pallet_position_time",new Date());
        String palletPostStackPartId = StringUtils.getStringValue(map.get("palletPostStackPartId"));
        String sql = "update matching_part_realtimes set status = 0,pallet_post_stack_part_id = '"+palletPostStackPartId+"',request_pallet_position_time = NOW() where id='" + StringUtils.getStringValue(map.get("id")) + "'";
        execteSql(sql, null);
    }

    public  List<Map<String, Object>> queryByTaskNoAndStationNoAndPreplanStatus(String task_no, String station_no3, int preplan_sortable) {
        String sql = "select part_model,size_type_no,count(part_model) as qty from matching_part_realtimes " +
                "where task_no= '"+task_no+"' " +
                "and station_no3= '"+station_no3+"' " +
                "and preplan_sortable="+preplan_sortable+" " +
                "and status != 5 " +
                "and layer_number = ( SELECT MIN( layer_number ) " +
                " FROM matching_part_realtimes WHERE " +
                " task_no = '"+task_no+"' " +
                " AND station_no3 = '"+station_no3+"' " +
                //" AND preplan_sortable = "+preplan_sortable+" " +//合盘  不规划下一层工件
                " AND STATUS != 5 )  " +
                "group by part_model,size_type_no " +
                "order by size_type_no desc ";
        List<Map<String, Object>> mapList = super.findBySql(sql);
        return mapList;
    }

    public List<Map<String, Object>> getTargetPalletRemainPartQty(String pallet_no, int status) {
        String sql = "SELECT part_model,GROUP_CONCAT(graph_code_content) as graph_code_content,count(1) as part_model_qty  FROM matching_part_realtimes WHERE target_pallet_no='" + pallet_no + "' and status=" + status + " GROUP BY part_model";
        return super.findBySql(sql);
    }

    public void updateByTaskNoAndSourcePalletNo(String task_no, String sourcePalletNo) {
        String sql = "update matching_part_realtimes set source_pallet_no = '',source_pallet_position_no='',source_ccs_pallet_no = '',status = -1,preplan_sortable=0"+
                " where task_no = "+"'"+task_no+"'"+" and source_pallet_no = '" + sourcePalletNo + "' and status != 5";
        execteSql(sql,null);
    }
    public void updateTargetInfoBySourcePalletNo(TaskTargetPallets taskTargetPallets, String sourcePalletNo) {
        String sql = "update matching_part_realtimes  set target_pallet_no = '" + taskTargetPallets.getTarget_pallet_no() + "'" +
                ",target_ccs_pallet_no='" + taskTargetPallets.getTarget_ccs_pallet_no() + "'" +
                ",target_pallet_position_no = '" + taskTargetPallets.getTarget_pallet_position_no() + "'" +
                " where source_pallet_no = '" + sourcePalletNo + "'  AND (target_pallet_no IS NULL OR target_pallet_no = '')";
        execteSql(sql,null);
    }

    public MatchingPartRealtimes queryByTaskNoAndStationNo3(String task_no, String station_no3) {
        String jpql = "from MatchingPartRealtimes where station_no3=:station_no3 and status=:status";
        HashMap<String, Object> map = new HashMap<>();
        if(StringUtils.isNotEmpty(task_no)){
            jpql += " and task_no=:task_no";
            map.put("task_no",task_no);
        }
        map.put("station_no3",station_no3);
        map.put("status",0);
        MatchingPartRealtimes matchingPartRealtimes = super.find(jpql, map);
        return matchingPartRealtimes;
    }

    public Page<Map<String, Object>> queryCodingPart(QueryCondition condition) {
        List<Filter> filters = condition.getFilters();
        String task_no = "";
        String station_no3 = "";
        for (int i = 0; i < filters.size(); i++) {
            Filter filter = filters.get(i);
            String property = filter.getProperty();
            Object value = filter.getValue();
            if ("task_no".equals(property)){
                task_no = StringUtils.getStringValue(value);
            }
            if ("station_no3".equals(property)){
                station_no3 = StringUtils.getStringValue(value);
            }
        }
        for (int i = 0; i < filters.size(); i++) {
            filters.remove(i);
        }
        String sql =
                "select spr.id,spr.graph_code_content,spr.plain_code_content,spr.task_no,spr.station_no3,spr.part_model,spr.structure_model,spr.layer_number,spr.sort_number," +
                "(select pst.size_type_name from part_size_types pst where pst.size_type_no = sp.size_type_no) as size_type_name, " +
                "spr.target_pallet_no,spr.target_pallet_position_no,spr.target_ccs_pallet_no, " +
                "spr.source_pallet_no,spr.source_pallet_position_no,spr.source_ccs_pallet_no " +
                "from matching_part_realtimes spr inner join standard_parts sp on spr.part_model = sp.part_model "+
                "where spr.status = 0 and spr.task_no = '"+task_no+"' and spr.station_no3 = '"+station_no3+"' order by spr.sort_number";
        condition.setSQL(sql);
        Page<Map<String, Object>> page = super.findPage(condition);
        return page;
    }

    public List<MatchingPartRealtimes> queryListByTaskNoAndStationNoAndStatus(String task_no, String station_no3, String source_pallet_no,Integer status) {
        String jpql = "select * from matching_part_realtimes where is_used != '2' and task_no='"+task_no+"' and station_no3 ='"+station_no3+"' and source_pallet_no='"+source_pallet_no+"'";
        if(status != null){
            jpql += " and status = " + status;
        }
        List<MatchingPartRealtimes> list = new ArrayList<>();
        List<Map<String, Object>> bySql = findBySql(jpql, null);
        for (Map<String, Object> map : bySql) {
            MatchingPartRealtimes matchingPartRealtimes = JSON.parseObject(JSON.toJSONString(map), MatchingPartRealtimes.class);
            list.add(matchingPartRealtimes);
        }
        return list;
    }

    public Map<String, Object> findByTimeDesc(String task_no) {
        String sql = "select layer_number,request_pallet_position_time from matching_part_realtimes where task_no = '"+task_no+"' order by request_pallet_position_time desc limit 1";
        List<Map<String, Object>> mapList = super.findBySql(sql);
        return mapList.get(0);
    }

    public MatchingPartRealtimes queryStationNo3AndTaskNo(String task_no, String station_no3) {
        String jpql = "from MatchingPartRealtimes where task_no=:task_no and station_no3=:station_no3";
        HashMap<String, Object> map = new HashMap<>();
        map.put("station_no3",station_no3);
        map.put("task_no",task_no);
        List<MatchingPartRealtimes> matchingPartRealtimesList = super.findAll(jpql, map);
        if (matchingPartRealtimesList.size()>0){
            return matchingPartRealtimesList.get(0);
        }else {
            return null;
        }
    }

    public  List<Map<String, Object>> getPartByTargetPalletNo(String targetPalletNo) {
        String sql = "SELECT" +
                " mpr.part_model," +
                " COUNT( mpr.part_model ) AS part_model_total_qty," +
                " GROUP_CONCAT( mpr.graph_code_content ) AS graph_code_content," +
                " GROUP_CONCAT( mpr.plain_code_content ) AS plain_code_content," +
                " sp.part_length," +
                " sp.part_width," +
                " sp.part_weight," +
                " sp.part_thickness," +
                " sp.size_type_no," +
                " sp.core_x_base_part," +
                " sp.core_y_base_part," +
                " sp.image_path " +
                " FROM" +
                " matching_part_realtimes mpr" +
                " LEFT JOIN standard_parts sp ON mpr.part_model = sp.part_model " +
                " WHERE mpr.target_pallet_no = '" + targetPalletNo + "' " +
                " GROUP BY mpr.part_model";
        return findBySql(sql);
    }

    public List<Map<String,Object>> getPartsByPalletNo(String palletNo,String casingModel){
        String sql = "SELECT" +
                " mpr.id AS part_position_mark," +
                " mpr.part_model," +
                " cp.core_x," +
                " cp.core_y " +
                " FROM" +
                " matching_part_realtimes mpr" +
                " LEFT JOIN casing_parts cp ON mpr.part_model = cp.part_model AND mpr.sort_number = cp.sort_number " +
                " WHERE" +
                " mpr.layer_number = 1 " +
                " AND mpr.`status` = 5 " +
                " AND mpr.target_pallet_no = '" + palletNo + "' " +
                " AND cp.casing_id = '" + casingModel + "'";
        return findBySql(sql);
    }

    public List<Map<String,Object>> findTaskNo(String task_no){
        String sql = "select size_type_no from matching_part_realtimes where task_no = '"+task_no+"' and preplan_sortable = 0 and status!=5 order by size_type_no asc";
        return findBySql(sql);
    }
    public List<Map<String,Object>> findGrabType(String task_no){
        String sql = "select grab_type from matching_part_realtimes where task_no = '"+task_no+"' and preplan_sortable = 0 and status!=5 order by size_type_no asc";
        return findBySql(sql);
    }
    public List<Map<String,Object>> findTaskNoAndPalletNo(String task_no,String pallet_no){
        String sql = "select part_model,graph_code_content,plain_code_content from matching_part_realtimes where task_no = '"+task_no+"' and target_pallet_no = '"+pallet_no+"' and status=5 order by part_model ASC,graph_code_content ASC,plain_code_content ASC";
        return findBySql(sql);
    }
}
