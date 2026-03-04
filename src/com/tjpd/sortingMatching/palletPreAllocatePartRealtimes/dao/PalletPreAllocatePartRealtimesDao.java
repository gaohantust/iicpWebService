package com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.dao;

import com.tjpd.extension.plugin.sortingStrategy.bean.MultiGrabPart;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.domain.PalletPreAllocatePartRealtimes;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class PalletPreAllocatePartRealtimesDao extends BaseDao<PalletPreAllocatePartRealtimes> {

    public List<Map<String, Object>> findNextPartModel(String task_no) {
        String sql = "select * from PALLET_PRE_ALLOCATE_PART_REALTIMES where task_no = '" + task_no + "' and status = 0 order by sort_order_num limit 1";
        return findBySql(sql, null);
    }

    /**
     * 未分配 的 托盘预分配实时表信息
     *
     * @param task_no
     * @return
     */
    public List<Map<String, Object>> unassignedPalletWorkpiece(String task_no) {
        String sql = "SELECT * FROM pallet_pre_allocate_part_realtimes WHERE allocated = 0";

        return findBySql(sql, null);
    }

    public List<Map<String, Object>> getPartPalletizingResult(
            String sort_station, String part_model, String part_no, String pallet_position_no, String pallet_no) {
        String sql = "SELECT " +
                " a.task_no, " +
                " a.casing_model, " +
                " a.plain_code_content,a.graph_code_content, " +
                " tp.process_route  " +
                "FROM " +
                " pallet_pre_allocate_part_realtimes a " +
                " INNER JOIN tasks t ON t.task_no = a.task_no " +
                " INNER JOIN task_parts tp ON t.id = tp.task_id  " +
                " AND a.part_no = tp.part_no  " +
                " AND a.part_model = tp.part_model  " +
                "WHERE " +
//                " sort_station = '" + sort_station + "'  " +
                " a.stack_station = '" + sort_station + "'  " +
                " AND a.part_model = '" + part_model + "'  " +
                " AND a.part_no = '" + part_no + "'  " +
                " AND a.pallet_position_no = '" + pallet_position_no + "'  " +
                " AND a.pallet_no = '" + pallet_no + "'" +
                " AND a.status = 1 GROUP BY t.id";
        return findBySql(sql, null);
    }

    public List<Map<String, Object>> getPartPalletizingResult(
            String stack_station_no, String part_model, String part_no, String pallet_position_no) {
        String sql = "SELECT " +
                " a.task_no, " +
                " a.casing_model, " +
                " tp.process_route,tp.part_no,vpp.station_no3  " +
                "FROM " +
                " virtual_pallets a " +
                " INNER JOIN tasks t ON t.task_no = a.task_no " +
                " INNER JOIN task_parts tp ON t.id = tp.task_id  " +
                " INNER JOIN virtual_pallet_parts vpp ON a.id = vpp.virtual_pallet_id and vpp.sort_number = '" + part_no + "'  " +
                " WHERE " +
                " a.stack_station_no = '" + stack_station_no + "'  " +
                " AND tp.part_model = '" + part_model + "'  " +
                " AND tp.sort_number = '" + part_no + "'  " +
               /* " AND a.pallet_position_no = '" + pallet_position_no + "' " +*/
                " AND a.`status` = 5";
        return findBySql(sql, null);
    }

    public PalletPreAllocatePartRealtimes findByParams(String task_no, String sort_number, String part_model) {
        String jpql = "from PalletPreAllocatePartRealtimes where task_no= :task_no " +
                " and sort_number= :sort_number";
        Map<String, Object> param = new HashMap<String, Object>();
        param.put("task_no", task_no);
        param.put("sort_number", Integer.valueOf(sort_number));
        if (StringUtils.isNotEmpty(part_model)) {
            param.put("part_model", part_model);
            jpql += " and part_model=:part_model";
        }
        return find(jpql, param);
    }

    public PalletPreAllocatePartRealtimes findByParams(String task_no, String sort_number, String part_model, String sort_station) {
        Map<String, Object> param = new HashMap<String, Object>();
        param.put("task_no", task_no);
        param.put("sort_number", Integer.valueOf(sort_number));
        param.put("part_model", part_model);
        param.put("sort_station", sort_station);
        String jpql = "from PalletPreAllocatePartRealtimes where task_no=:task_no " +
                "and sort_number=:sort_number and part_model=:part_model and sort_station=:sort_station";
        return find(jpql, param);
    }

    public PalletPreAllocatePartRealtimes findByParams(String task_no, String sort_number, String part_model, String sort_station, int status) {
        Map<String, Object> param = new HashMap<String, Object>();
        param.put("task_no", task_no);
        param.put("sort_number", Integer.valueOf(sort_number));
        param.put("part_model", part_model);
        param.put("sort_station", sort_station);
        param.put("status", status);
        String jpql = "from PalletPreAllocatePartRealtimes where task_no=:task_no " +
                "and sort_number=:sort_number and part_model=:part_model and sort_station=:sort_station and status=:status";
        return find(jpql, param);
    }

    public List<PalletPreAllocatePartRealtimes> findByTaskNo(String task_no) {
        Map<String, Object> param = new HashMap<String, Object>();
        param.put("task_no", task_no);
        String jpql = "from PalletPreAllocatePartRealtimes where task_no=:task_no order by entity_createdate desc";
        return findAll(jpql, param);
    }

    public List<Map<String, Object>> getUnsortedPartList(String task_no, String station_no) {
        String sql = "select * from PALLET_PRE_ALLOCATE_PART_REALTIMES where task_no='" + task_no + "' and station_no='" + station_no + "' and status = 0";
        return findBySql(sql, null);
    }

    public List<Map<String, Object>> getBytaskNoAndStationNo(String taskGroupNo, String sortStation, String robotStation, Integer allocated, Integer status) {
        String sql = "SELECT * FROM  pallet_pre_allocate_part_realtimes WHERE 1=1 ";
        if (StringUtils.isNotEmpty(taskGroupNo)) {
            sql += " AND task_group_no = '" + taskGroupNo + "'";
        }
        if (StringUtils.isNotEmpty(sortStation)) {
            sql += " AND station_no = '" + sortStation + "'";
        }
        if (StringUtils.isNotEmpty(robotStation)) {
            sql += " AND sort_station = '" + robotStation + "'";
        }
        if (allocated != null) {
            sql += " AND allocated = " + allocated;
        }
        if (status != null) {
            sql += " AND status = " + status;
        }
        sql += " order by sort_order_num";
        return findBySql(sql, null);
    }

    public List<Map<String, Object>> getBytaskNoAndStationNo2(String taskGroupNo, String sortStation, String robotStation, Integer allocated, String status,int sortingStrategy) {
        String sql = "SELECT * FROM  pallet_pre_allocate_part_realtimes WHERE 1=1 ";
        if (StringUtils.isNotEmpty(taskGroupNo)) {
            sql += " AND task_group_no = '" + taskGroupNo + "'";
        }
        if (StringUtils.isNotEmpty(sortStation)) {
            sql += " AND station_no = '" + sortStation + "'";
        }
        if (StringUtils.isNotEmpty(robotStation)) {
            sql += " AND sort_station = '" + robotStation + "'";
        }
        if (allocated != null && sortingStrategy != 13) {
            sql += " AND allocated = " + allocated;
        }
        if (status != null && !status.equals("")) {
            sql += " AND status in (" + status + ")";
        }
        sql += " order by sort_order_num";
        return findBySql(sql, null);
    }

    public List<Map<String, Object>> getBytaskNoAndStationNo(String taskNo, String sortStation) {
        String sql = "select * from  pallet_pre_allocate_part_realtimes where 1=1 and status = 0 and allocated in (0,1) ";
        if (StringUtils.isNotEmpty(taskNo)) {
            sql += " and task_no = '" + taskNo + "'";
        }
        if (StringUtils.isNotEmpty(sortStation)) {
            sql += " and station_no = '" + sortStation + "'";
        }
        sql += " order by sort_order_num";
        return findBySql(sql, null);
    }

    public List<Map<String, Object>> getBytaskNoAndStationNo(String taskNo, String station2No, Integer status) {
        String sql = "SELECT * FROM  pallet_pre_allocate_part_realtimes WHERE 1=1 ";
        if (StringUtils.isNotEmpty(taskNo)) {
            sql += " AND task_no = '" + taskNo + "'";
        }
        if (StringUtils.isNotEmpty(station2No)) {
            sql += " AND station_no = '" + station2No + "'";
        }
        if (status != null) {
            sql += " AND status = " + status;
        }
        sql += " order by grab_type DESC, sort_station ASC, sort_order_num ASC";
        return findBySql(sql, null);
    }

    public void updateAllocated(String taskNo, String sortStation, String robotStation, Integer sort_number,
                                Integer allocated) {
        String sql = "update pallet_pre_allocate_part_realtimes set allocated = " + allocated +
                " where task_no = '" + taskNo + "'" +
                " and station_no = '" + sortStation + "'" +
                " and sort_station = '" + robotStation + "'" +
                " and sort_number = " + sort_number;
        execteSql(sql, null);
    }


    public void updateJointGrabNo(String jointGrabNo, Integer sortOrderNum, String taskNo, MultiGrabPart multiGrabPart ) {
        //更新“托盘预分配工件实时表”的“分配状态”为“1已分配”、“联抓编号”为“联抓编号”变量、“分拣顺序号”为当前可抓取码放工件的“分拣顺序号”，更新条件：“任务编号”为入参“生产任务编号”，“工件序号”为当前可抓取码放工件的“工件序号”。
        String sql = "update pallet_pre_allocate_part_realtimes set allocated = 1,pallet_pre_stack_part_id='" + multiGrabPart.getPalletPostStackPartId() +
                "',pallet_position_no='" + multiGrabPart.getPalletPositionNo() + "',request_id='"+jointGrabNo + "_"+sortOrderNum+"', joint_grab_no = '" +
                jointGrabNo + "', sort_order_num = " + sortOrderNum + " where task_no = '" + taskNo + "' and sort_number = " + multiGrabPart.getSortNumber();
        execteSql(sql, null);
    }

    public void updateSortOrderNum(String palletPreAllocatePartRealtimesId, Integer sort_order_num) {
        String sql = "update pallet_pre_allocate_part_realtimes set sort_order_num = " + sort_order_num +
                " where id = '" + palletPreAllocatePartRealtimesId + "'";
        execteSql(sql, null);
    }

    public PalletPreAllocatePartRealtimes findByCodeContentAndStatus(String qr_code,String plain_code_content, Integer status, String part_model) {
        // StationService stationService = BeanUtil.getBean(StationService.class);

        Map<String, Object> param = new HashMap<String, Object>();
        String jpql = "from PalletPreAllocatePartRealtimes where graph_code_content=:graph_code_content and status=:status order by sort_number limit 1 ";
        param.put("status", status);
        param.put("part_model", part_model);
        if (StringUtils.isNotEmpty(qr_code)) { //qr码
            param.put("graph_code_content", qr_code);
            jpql = " from PalletPreAllocatePartRealtimes where graph_code_content=:graph_code_content and part_model=:part_model and status=:status and code_status = 0  " +
                    " order by sort_number ";
        }else {
            if (StringUtils.isNotEmpty(plain_code_content)) {
                param.put("plain_code_content", plain_code_content);
                jpql = " from PalletPreAllocatePartRealtimes where plain_code_content=:plain_code_content and part_model=:part_model and status=:status and code_status = 0 " +
                        " order by sort_number ";
            }
        }
        // else {
        //     param.put("graph_code_content", qr_code);
        //     jpql = " from PalletPreAllocatePartRealtimes where graph_code_content=:graph_code_content and status=:status and code_status = 0  " +
        //             " order by sort_number ";
        // }

        return find(jpql, param);
    }

    public PalletPreAllocatePartRealtimes findByPartModel(String part_model, Integer status) {

        Map<String, Object> param = new HashMap<String, Object>();
        String jpql = "from PalletPreAllocatePartRealtimes where part_model=:part_model and status=:status and code_status = 0 order by sort_number  ";
        param.put("part_model", part_model);
        param.put("status", status);

        return find(jpql, param);
    }



    //获取预分配表中某种任务、某种打码状态的数据
    public List<PalletPreAllocatePartRealtimes> findPalletPreAllocatePartRealtimesByTaskNo(String task_no, Integer code_status) {
        Map<String, Object> param = new HashMap<String, Object>();
        String jpql = "from PalletPreAllocatePartRealtimes where task_no=:task_no and code_status =:status order by sort_number  ";
        param.put("task_no", task_no);
        param.put("status", code_status);
        return findAll(jpql, param);
    }


    public List<PalletPreAllocatePartRealtimes> getpalletPreAllocatePartInfo(String pallet_position_no, String pallet_no) {
        Map<String, Object> param = new HashMap<String, Object>();
        String jpql = "from PalletPreAllocatePartRealtimes where pallet_position_no=:pallet_position_no " +
                "and pallet_no=:pallet_no  order by insert_time ASC  ";
        param.put("pallet_position_no", pallet_position_no);
        param.put("pallet_no", pallet_no);

        return findAll(jpql, param);
    }

    public List<PalletPreAllocatePartRealtimes> getpalletPreAllocatePartInfo(String pallet_position_no, String pallet_no, int stack_status) {
        Map<String, Object> param = new HashMap<String, Object>();
        String jpql = "from PalletPreAllocatePartRealtimes where pallet_position_no=:pallet_position_no " +
                "and pallet_no=:pallet_no and stack_status=:stack_status order by insert_time ASC  ";
        param.put("pallet_position_no", pallet_position_no);
        param.put("pallet_no", pallet_no);
        param.put("stack_status", stack_status);

        return findAll(jpql, param);
    }

    public List<PalletPreAllocatePartRealtimes> findByStatus(Integer status) {
        Map<String, Object> param = new HashMap<String, Object>();
        String jpql = "from PalletPreAllocatePartRealtimes where status=:status ";
        param.put("status", status);
        return findAll(jpql, param);
    }

    public void deleteByTaskNoAndAllocated(String taskNo, Integer allocated) {
        String sql = "DELETE FROM pallet_pre_allocate_part_realtimes WHERE task_no = '" + taskNo + "'";
        if (allocated != null) {
            sql += "AND allocated = " + allocated;
        }
        execteSql(sql, null);
    }

    public List<Map<String, Object>> findListByParams(String task_no, String stationNo, Integer status, Integer allocated) {
        String sql = "select count(1) as num ,pallet_pre_stack_part_id,pallet_no from pallet_pre_allocate_part_realtimes  " +
                " where task_no='" + task_no + "' and station_no ='" + stationNo +
                "' and status=" + status + " " +
                "and allocated =" + allocated +
                " group by pallet_pre_stack_part_id";
        return findBySql(sql, null);
    }

    public void deleteByParams(String task_no, String stationNo, Integer status, Integer allocated) {
        String sql = "delete from pallet_pre_allocate_part_realtimes where task_no = '" + task_no + "' " +
                " and station_no = '" + stationNo + "' and `status` = " + status + " and allocated = " + allocated;
        execteSql(sql, null);
    }

    public List<Map<String, Object>> findByStationL2AndStatus(List<String> stationL2, Integer status) {
        StringBuilder sql = new StringBuilder();
        sql.append(" select * from pallet_pre_allocate_part_realtimes where `status` = ").append(status);
        sql.append(" and station_no in (");
        for (String stationNo : stationL2) {
            sql.append("'").append(stationNo).append("',");
        }
        sql.deleteCharAt(sql.length() - 1).append(")");
        sql.append(" and stack_status = 0");
        return findBySql(new String(sql), null);
    }

    public void deleteByPartModel(String part_model, Integer sort_no, String steel_no) {
        String sql = "delete from pallet_pre_allocate_part_realtimes where task_no = '" + steel_no + "' " +
                " and part_model = '" + part_model + "' and `sort_number` = " + sort_no;
        execteSql(sql, null);
    }


    public void updateStatus(String steel_no, String part_model, Integer sort_no, Integer status) {
        String sql = "update  pallet_pre_allocate_part_realtimes set `status` = " + status +
                "  where task_no = '" + steel_no + "' " +
                " and part_model = '" + part_model + "' and `sort_number` = " + sort_no;
        execteSql(sql, null);
    }

    public void updateStatusTo4(String station_no2, String taskNo, Integer status) {
        String sql = "update  pallet_pre_allocate_part_realtimes set `status` = 4" +
                "  where allocated = 0 and task_no = '" + taskNo + "' " +
                " and station_no = '" + station_no2 + "' and `status` = " + status;
        execteSql(sql, null);
    }

    /**
     * 查询托盘预分配工件实时表
     *
     * @param task_no
     * @param station_no
     * @return
     */
    public List<PalletPreAllocatePartRealtimes> findAllocatePart(String task_no, String station_no) {
        Map<String, Object> param = new HashMap<String, Object>();
        String sql = "from PalletPreAllocatePartRealtimes where " +
                "task_no=:task_no and station_no=:station_no and allocated = 0 and status = 0";
        param.put("task_no", task_no);
        param.put("station_no", station_no);
        return findAll(sql, param);
    }

    public List<Map<String, Object>> getNoReturnSavePart(String task_no, String station_no) {
        String sql = "SELECT" +
                " ppapr.id" +
                " FROM" +
                " got_position_not_return_result gpnrr " +
                " LEFT JOIN pallet_pre_allocate_part_realtimes ppapr ON ppapr.request_id = gpnrr.id " +
                " WHERE" +
                " ppapr.task_no = '" + task_no + "' " +
                " AND station_no = '" + station_no + "'";
        return findBySql(sql, null);
    }

    /**
     * 根据任务号与停靠位,删除托盘预分配工件实时表中未分配的数据
     *
     * @param task_no
     * @param station_no
     */
    public void deleteAllocatePart(String task_no, String station_no) {
        Map<String, Object> param = new HashMap<String, Object>();
        String sql = "delete from pallet_pre_allocate_part_realtimes where " +
                "task_no=:task_no and station_no=:station_no and allocated = 0";
        param.put("task_no", task_no);
        param.put("station_no", station_no);
        execteSql(sql, param);
    }

    /**
     * 删除任务工件
     *
     * @param task_no
     * @param station_no
     */
    public void deleteAllPart(String task_no, String station_no) {
        Map<String, Object> param = new HashMap<String, Object>();
        String sql = "delete from pallet_pre_allocate_part_realtimes where " +
                "task_no='" + task_no + "' and station_no='" + station_no + "'";
//        param.put("task_no", task_no);
//        param.put("station_no", station_no);
//        execteSql(sql, param);
        execteSql(sql, null);
    }

    public List<Map<String, Object>> findMaxSortNo(String task_no) {
        String sql = "select id,max(sort_order_num) as max_sort_number from pallet_pre_allocate_part_realtimes " +
                " where task_no = '" + task_no + "'";
        return findBySql(sql, null);
    }

    public void deleteByTaskNo(String taskNo) {
        String sql = "delete from pallet_pre_allocate_part_realtimes where task_no = '" + taskNo + "'";
        execteSql(sql, null);
    }

    public List<Map<String, Object>> findArriveStationParts(String sortingStationNo, String task_no, Integer allocated, String part_types) {
        String sql = "select *, count(part_model) part_num from pallet_pre_allocate_part_realtimes where " +
                " task_no ='" + task_no + "' and station_no='" + sortingStationNo + "' and allocated =" + allocated +
                " and size_type_no in(" + part_types + ") group by part_model,part_flow order by part_num desc";
        return findBySql(sql, null);
    }

    public List<Map<String, Object>> findNotArriveStationParts(String part_types) {
        String sql = "select *, count(part_model) part_num from pallet_pre_allocate_part_realtimes where " +
                " size_type_no in(" + part_types + ") group by part_model order by part_num desc";
        return findBySql(sql, null);
    }

    public List<PalletPreAllocatePartRealtimes> getAllocatedPartList(String task_no, String casing_model, String station_no, Integer allocated, Integer status) {

        Map<String, Object> param = new HashMap<String, Object>();
        param.put("task_no", task_no);
        param.put("casing_model", casing_model);
        param.put("station_no", station_no);
        param.put("status", status);
        param.put("allocated", allocated);
        String jpql = "from PalletPreAllocatePartRealtimes where task_no=:task_no " +
                "and casing_model=:casing_model and station_no=:station_no and status=:status and allocated=:allocated order by sort_station,sort_order_num";
        return findAll(jpql, param);
    }

    public void updateStackStation(String task_no, Integer sort_number, String stack_station) {
        String sql = "update  pallet_pre_allocate_part_realtimes set stack_station = '" + stack_station + "' where task_no = '" + task_no + "' and sort_number = " + sort_number;
        execteSql(sql, null);
    }

    /**
     * 获取已分配未分拣工件列表
     *
     * @param sortingType
     * @param stationNo
     * @return
     */
    public List<Map<String, Object>> selectPreAllocatePart(boolean sortingType, boolean stackType, String stationNo) {
        String sql = "select pallet_pre_stack_part_id,count(*) as cou,casing_model,task_no from pallet_pre_allocate_part_realtimes where status in (0,1) and allocated = 1 and stack_status = 0 ";
        // 如果入参三级工位实体中“是否（自动）分拣工位”为是，根据入参三级工位实体的工位编号搜索“托盘预分配工件实时表”中“机器人/桁架分拣工位号”
        if (sortingType) {
            sql += " and sort_station = '" + stationNo + "'  ";
        }
        //如果入参三级工位实体中“是否（自动）码盘工位”为是，根据入参三级工位实体的工位编号搜索“托盘预分配工件实时表”中“分配码盘机器人”；
        if (stackType) {
            sql += " and stack_station = '" + stationNo + "'  ";
        }
        sql += "  GROUP BY pallet_pre_stack_part_id";
        return findBySql(sql);
    }

    /**
     * 更新“托盘预分配工件实时表”。
     *
     * @param task_no
     * @param sortingType
     * @param stackType
     * @param stationNo
     */
    public void updatePreAllocate(String task_no, boolean sortingType, boolean stackType, String stationNo) {
        String sql = "update pallet_pre_allocate_part_realtimes set ";
        if (sortingType) {
            sql += " status = 3,stack_station = '',pallet_position_no = '' ,pallet_no = '' ,pallet_pre_stack_part_id = '' where sort_station = '" + stationNo + "' ";
        }
        if (stackType) {
            sql += " allocated = 0,stack_station = '',pallet_position_no = '' ,pallet_no = '' ,pallet_pre_stack_part_id = '' where stack_station = '" + stationNo + "' ";
        }
        sql += " and task_no = '" + task_no + "' and status = 0 ";
        execteSql(sql, null);
    }

    public void updatePreAllocate(String taskNo, String stationNo, int status1, int status2) {
        String sql = "UPDATE pallet_pre_allocate_part_realtimes " +
                " SET sort_order_num = NULL," +
                " station_no = NULL," +
                " sort_station = NULL," +
                " `status` = 0 " +
                " ,sorted_ever = 1 " +
                " WHERE" +
                " station_no = '" + stationNo + "' " +
                " AND task_no = '" + taskNo + "' " +
                " AND ( status ='" + status1 + "' or status ='" + status2 + "' )";
        execteSql(sql, null);
    }

    public List<Map<String, Object>> findByTaskNoAndStationLevel2(String task_no, String station_no) {

        String jpql = "select * from pallet_pre_allocate_part_realtimes where task_no= '" + task_no +
                "' and station_no = '" + station_no + " ' and status = 1 ORDER BY stack_order_num ";
        return findBySql(jpql, null);
    }

    /**
     * 根据任务编号，当前停靠位从“托盘预分配工件实时表”查询“分拣状态”为“未分拣（0）”数据列表。
     *
     * @param task_no
     * @param station_no
     * @return
     */
    public List<Map<String, Object>> findByTaskNoAndStationNo2(String task_no, String station_no) {
        String jpql = "select * from pallet_pre_allocate_part_realtimes where task_no= '" + task_no +
                "' and station_no = '" + station_no + " ' and  status = 0 ";
        return findBySql(jpql, null);
    }

    public void updateStatusByTaskNoAndSortNo(String task_no, int sort_number, int status, Integer allocated) {
        String sql = "update  pallet_pre_allocate_part_realtimes set `status` = " + status;
        if (allocated != null) {
            sql += " ,allocated = '" + allocated + "' ";
        }

        sql += "  where task_no = '" + task_no + "' " +
                " and `sort_number` = " + sort_number;
        execteSql(sql, null);
    }

    public List<PalletPreAllocatePartRealtimes> findNoSortingPart(String task_no, String parentId, int status) {
        Map<String, Object> param = new HashMap<String, Object>();
        param.put("task_no", task_no);
        param.put("station_no", parentId);
        param.put("status", status);
        String jpql = "from PalletPreAllocatePartRealtimes where task_no=:task_no " +
                " and station_no=:station_no and status=:status";
        return findAll(jpql, param);
    }

    /**
     * 根据任务编号，套料图型号和工件序号从“托盘预分配工件实时表”查询该工件信息
     *
     * @param task_no
     * @param casing_model
     * @param sort_number
     * @return
     */
    public PalletPreAllocatePartRealtimes findByTaskNoAndCasingModelAndSortNo(String task_no, String casing_model, int sort_number, int status) {
        String sql = "from PalletPreAllocatePartRealtimes where task_no = '" + task_no + "' and casing_model = '" + casing_model + "' and sort_number = '" + sort_number + "' and status = " + status + "";
        return find(sql);
    }

    /**
     * 搜索“托盘预分配工件实时表”中“分配托盘位置编号”，状态为未分拣，是否已分配为1已分配数据
     *
     * @param pallet_position_no
     * @return
     */
    public List<Map<String, Object>> findByPallet(String pallet_position_no) {
        String sql = "select *,count(*) as cou from pallet_pre_allocate_part_realtimes where pallet_position_no = '" + pallet_position_no + "' and status = 0 and allocated = 1 GROUP BY pallet_pre_stack_part_id";
        return findBySql(sql, null);
    }

    /**
     * 根据任务编号和分配托盘位置编号更新“托盘预分配工件实时表”
     *
     * @param task_no
     * @param pallet_position_no
     */
    public void updatePreAllocate(String task_no, String pallet_position_no) {
        String sql = "update pallet_pre_allocate_part_realtimes set stack_station = '' ,pallet_position_no = '' ,pallet_no = '' ,pallet_pre_stack_part_id = '',allocated = 0\n" +
                "where task_no = '" + task_no + "' and pallet_position_no = '" + pallet_position_no + "' ";
        execteSql(sql, null);
    }

    public void deleteByTaskNoAndStationAndAllocated(String taskNo, String station_no, String status) {
        String sql = "delete from pallet_pre_allocate_part_realtimes where task_no = '" + taskNo +
                "' and station_no = '" + station_no + "' and status not in " + status;
        execteSql(sql, null);
    }

    public List<Map<String, Object>> findByTaskNoAndStationNo2(String task_no, String station_no, Integer status) {

        String jpql = "select * from pallet_pre_allocate_part_realtimes where task_no= '" + task_no +
                "' and station_no = '" + station_no + " ' ";
        if (status != null) {
            jpql = jpql + "  and  status = " + status + "";
        }
        return findBySql(jpql, null);

    }

    /**
     * 更新“托盘预分配工件实时表”中当前任务编号，停靠位为空，分拣状态为4（分拣失败）的数据分拣状态改为0（未分拣）。
     *
     * @param task_no
     * @param status
     */
    public void updateStatusByTaskNoAndStatus(String task_no, String station_no, int status, String sortNos) {
        String sql = "update pallet_pre_allocate_part_realtimes set status = " + status + " , station_no = '" + station_no + "' where task_no = '" + task_no + "' ";
        if (StringUtils.isNotEmpty(sortNos)) {
            sql += " and sort_number in " + sortNos;
        }
        // "and ISNULL(station_no)" +
        sql += " and status = 4";
        execteSql(sql, null);
    }

    /**
     * 根据任务号和停靠位查询托盘预分配工件实时表数据
     *
     * @param task_no
     * @param station_no
     * @return
     */
    public List<PalletPreAllocatePartRealtimes> findByTaskNoAndStationL2(String task_no, String station_no) {
        Map<String, Object> map = new HashMap<>();
        map.put("taskNo", task_no);
        map.put("stationNo", station_no);
        String sql = "from PalletPreAllocatePartRealtimes where task_no=:taskNo and station_no=:stationNo";
        return findAll(sql, map);
    }

    public List<Map<String, Object>> findByTaskNoAndStation2(String task_no, String station_no) {

        String sql = "select * from pallet_pre_allocate_part_realtimes where task_no='" + task_no + "' and station_no='" + station_no + "'";
        return findBySql(sql, null);
    }

    public List<PalletPreAllocatePartRealtimes> findByTaskNoAndStationL2(String task_no, String station_no, int status) {
        Map<String, Object> map = new HashMap<>();
        map.put("taskNo", task_no);
        map.put("stationNo", station_no);
        map.put("status", status);
        String sql = "from PalletPreAllocatePartRealtimes where task_no=:taskNo and station_no=:stationNo and status=:status";
        return findAll(sql, map);
    }

    public List<PalletPreAllocatePartRealtimes> findByTaskNoAndStationL3(String task_no, String sort_station, int status) {
        Map<String, Object> map = new HashMap<>();
        map.put("taskNo", task_no);
        map.put("sort_station", sort_station);
        map.put("status", status);
        String sql = "from PalletPreAllocatePartRealtimes where task_no=:taskNo and sort_station=:sort_station and status=:status";
        return findAll(sql, map);
    }

    public List<PalletPreAllocatePartRealtimes> findByTaskNoAndStationL3(String task_no, String sort_station, int status, int allocated) {
        Map<String, Object> map = new HashMap<>();
        map.put("taskNo", task_no);
        map.put("sort_station", sort_station);
        map.put("status", status);
        map.put("allocated", allocated);
        String sql = "from PalletPreAllocatePartRealtimes where task_no=:taskNo and sort_station=:sort_station and status=:status and allocated=:allocated";
        return findAll(sql, map);
    }

    public void deleteByPalletNoAndStackStatus(String palletNo, Integer stackStatus) {
        if (StringUtils.isEmpty(palletNo) && stackStatus == null) {
            return;
        }
        String sql = "delete from pallet_pre_allocate_part_realtimes where 1=1 ";
        if (!StringUtils.isEmpty(palletNo)) {
            sql += " and pallet_no = '" + palletNo + "' ";
        }
        if (stackStatus != null) {
            sql += " and stack_status = " + stackStatus;
        }
        execteSql(sql, null);
    }

    public List<PalletPreAllocatePartRealtimes> getByPalletNoAndStackStatus(String palletNo, Integer stackStatus){
        Map<String, Object> map = new HashMap<>();
        map.put("pallet_no", palletNo);
        map.put("stack_status", stackStatus);
        String sql = "from PalletPreAllocatePartRealtimes where pallet_no=:pallet_no and stack_status=:stack_status ";
        return findAll(sql, map);
    }

    public void updateStatusByTaskNoAndStationNo(String taskNoOrVirtualPalletId, String stationNo, int status) {
        String sql = "update pallet_pre_allocate_part_realtimes set status = '" + status + "' where task_no = '" + taskNoOrVirtualPalletId + "' and sort_station = '" + stationNo + "' and status = 0";
        execteSql(sql, null);
    }

    public void updateStatusByStationL2AndTask(String task_no, String stationNo, int updateStatus, int selectStatus) {
        String sql = "update pallet_pre_allocate_part_realtimes set status = '" + updateStatus + "' where task_no = '" + task_no + "' and station_no = '" + stationNo + "' and status = " + selectStatus + "";
        execteSql(sql, null);
    }

    public void deleteAllocateParts(String task_no, String stationNo) {
        String sql = "delete from pallet_pre_allocate_part_realtimes where task_no = '" + task_no + "' and station_no = '" + stationNo + "' ";
        execteSql(sql, null);
    }

    public List<Map<String, Object>> findByTaskNoAndStationNo2(String taskNo, String stationNo2, int grab_type, int status) {
        String sql = "SELECT\n" +
                "\tsort_station,\n" +
                "\tcount( sort_station ) as sortNum \n" +
                "FROM\n" +
                "\tpallet_pre_allocate_part_realtimes \n" +
                "WHERE\n" +
                "\ttask_no = '" + taskNo + "' \n" +
                "\tAND station_no = '" + stationNo2 + "' \n" +
                "\tAND grab_type = '" + grab_type + "' \n" +
                "\tAND `status` = '" + status + "' \n" +
                "GROUP BY\n" +
                "\tsort_station \n" +
                "ORDER BY\n" +
                "\tsort_station";
        return findBySql(sql, null);
    }


    public void updateSortStation(String taskNo, String stationNo2, String sortStation, int status, String sort_station) {
        String sql = "update pallet_pre_allocate_part_realtimes set sort_station = '" + sort_station + "' where task_no = '" + taskNo + "' and station_no = '" + stationNo2 + "' and sort_station = '" + sortStation + "' and `status` = '" + status + "'";
        execteSql(sql, null);
    }

    public void updateSortStation(String taskNo, String stationNo2, String sortStation, int status, String sort_station, int leftTrussNeedReplenishPartNum) {
        String sql = "update pallet_pre_allocate_part_realtimes set sort_station = '" + sort_station + "' where task_no = '" + taskNo + "' " +
                "and station_no = '" + stationNo2 + "' and sort_station = '" + sortStation + "' and `status` = '" + status + "' ORDER BY grab_x_steel LIMIT " + leftTrussNeedReplenishPartNum + " ";
        execteSql(sql, null);
    }

    public PalletPreAllocatePartRealtimes getByTaskNoAndSortNo(String taskNo, int sortNo) {
        Map<String, Object> map = new HashMap<>();
        map.put("taskNo", taskNo);
        map.put("sort_number", sortNo);
        String sql = "from PalletPreAllocatePartRealtimes where task_no=:taskNo and sort_number=:sort_number";
        return find(sql, map);
    }

    public void deleteByTaskNoAndStationNo2(String taskNoOrVirtualPalletId, String parentId) {
        String sql = "delete from pallet_pre_allocate_part_realtimes where task_no = '" + taskNoOrVirtualPalletId + "' and station_no = '" + parentId + "' and status = 3";
        execteSql(sql, null);
    }

    public List<Map<String, Object>> findByTaskNoAndStationNo3(String taskNo, String stationNoL3) {
        String sql = "select * from pallet_pre_allocate_part_realtimes where task_no = '" + taskNo + "' and sort_station = '" + stationNoL3 + "' and status in (0,2)";
        return findBySql(sql, null);
    }

    public List<PalletPreAllocatePartRealtimes>  findByTaskNoAndPartModel(String part_model, String task_no) {
        Map<String, Object> map = new HashMap<>();
        map.put("taskNo", task_no);
        // map.put("part_model", part_model);
        String sql = "from PalletPreAllocatePartRealtimes where task_no=:taskNo  ORDER BY sort_number";
        return findAll(sql, map);
    }

    public void updateByTaskNoAndStationNo(String task_no, String station2) {
        String sql = "UPDATE pallet_pre_allocate_part_realtimes \n" +
                "SET station_no = NULL,\n" +
                "sort_station = NULL \n" +
                "WHERE\n" +
                "\ttask_no = '" + task_no + "' \n" +
                "\tAND station_no = '" + station2 + "' \n" +
                "\tAND STATUS = 0";
        execteSql(sql, null);
    }

    public void updateStatusAndRequestIdByTaskNoAndSortNo(String task_no, Integer sort_number, int status, String requestId) {
        String sql = "update pallet_pre_allocate_part_realtimes set status = '" + status + "' ,request_id = '" + requestId + "' where task_no = '" + task_no + "' and sort_number = '" + sort_number + "'";
        execteSql(sql, null);
    }

    public void updateByRequestId(String requestId, int status) {
        String sql = "update pallet_pre_allocate_part_realtimes set stack_status = '" + status + "' where request_id = '" + requestId + "' ";
        execteSql(sql, null);
    }

    public List<PalletPreAllocatePartRealtimes> findByTaskNoAndStatus(String task_no, int status) {
        Map<String, Object> map = new HashMap<>();
        map.put("taskNo", task_no);
        map.put("status", status);
        String sql = "from PalletPreAllocatePartRealtimes where task_no=:taskNo and status=:status";
        return findAll(sql, map);
    }


    public void updateStatus(String sub_task_no, String stationNo, int status) {
        String sql = "update pallet_pre_allocate_part_realtimes set status = '" + status + "' where task_no = '" + sub_task_no + "' and station_no = '" + stationNo + "' and status = 0";
        execteSql(sql, null);
    }


    public void updateStackstatusByTaskNoAndSortNo(String task_no, int sort_number, int stack_status, Integer allocated) {
        String sql = "update  pallet_pre_allocate_part_realtimes set `stack_status` = " + stack_status;
        if (allocated != null) {
            sql += " ,allocated = '" + allocated + "' ";
        }

        sql += "  where task_no = '" + task_no + "' " +
                " and `sort_number` = " + sort_number;
        execteSql(sql, null);
    }

    public List<Map<String, Object>> findPalletPreAllocatePartRealtimes(String task_no, String station_no, String sort_station) {
        String sql = "select * from pallet_pre_allocate_part_realtimes where task_no = '" + task_no + "' and station_no = '" + station_no + "' and sort_station = '" + sort_station + "'";
        return findBySql(sql, null);
    }

    public List<PalletPreAllocatePartRealtimes> queryByCondition(String sort_station, String station_no, String task_no) {
        HashMap<String, Object> map = new HashMap<>();
        map.put("sort_station", sort_station);
        map.put("station_no", station_no);
        map.put("task_no", task_no);
        String sql = "from PalletPreAllocatePartRealtimes where sort_station=:sort_station and station_no=:station_no and  task_no=:task_no and status in (0,2)";
        return findAll(sql, map);
    }

    public PalletPreAllocatePartRealtimes findByModelSortnoSta2(String sort_number, String casing_model, String station_no, String task_no) {
        String jpql = "from PalletPreAllocatePartRealtimes where sort_number=:sort_number and casing_model=:casing_model and task_no=:task_no and station_no=:station_no";
        HashMap<String, Object> map = new HashMap<>();
        map.put("sort_number", Integer.valueOf(sort_number));
        map.put("casing_model", casing_model);
        map.put("task_no", task_no);
        map.put("station_no", station_no);
        PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = find(jpql, map);
        return palletPreAllocatePartRealtimes;
    }

    /**
     * @author maohaiyang
     */
    public PalletPreAllocatePartRealtimes findPartBySortNo(String sort_no, String model, String station_no2, String taskNo) {
        String jpql = "from PalletPreAllocatePartRealtimes where sort_number=:sort_number and casing_model=:model and task_no=:taskNo and station_no=:station_no2";
        HashMap<String, Object> map = new HashMap<>();
        map.put("sort_number", Integer.valueOf(sort_no));
        map.put("model", model);
        map.put("station_no2", station_no2);
        map.put("taskNo", taskNo);
        return super.find(jpql, map);
    }

    public List<Map<String, Object>> findNeedSortParts(String taskNo, String casingModel, String stationNo, int sortingStrategy,boolean isMixedPart) {
        //取得“分拣停靠位需分拣工件列表”List<Part>
        String sql = "SELECT" +
                " casing_part_id AS id," +
                " id AS pallet_pre_allocate_part_realtimes_id," +
                " casing_model AS casing_id," +
                " part_model," +
                " sort_number," +
                " size_type_no," +
                " part_no," +
                " part_flow," +
                " graph_code_content," +
                " plain_code_content," +
                " sort_station, " +
                " grab_x_steel, " +
                " grab_y_steel, " +
                " part_length, " +
                " part_width, " +
                " grab_type " +
                " FROM" +
                " pallet_pre_allocate_part_realtimes " +
                " WHERE" +
                " task_no = '" + taskNo + "' " +
                " AND casing_model = '" + casingModel + "' " +
                " AND station_no = '" + stationNo + "' " +
                " AND allocated = 0 " +
                " AND `status` = 0 " +
                " ORDER BY grab_type DESC,sort_station ASC";
        if (sortingStrategy == 5) {
            sql += " ,sort_number DESC";
        } else if (sortingStrategy == 6) {
            sql += " ,grab_x_steel ASC,grab_y_steel ASC ";
        }else if(sortingStrategy == 3 && isMixedPart){
            sql += " ,part_length DESC,part_width DESC";
        } else {
            sql += " ,sort_number ASC";
        }

        return findBySql(sql, null);
    }

    public void updateById(String preAllocatePartRealtimesId, int status) {
        String sql = "update pallet_pre_allocate_part_realtimes set `status` = '" + status + "' where id = '" + preAllocatePartRealtimesId + "'";
        execteSql(sql, null);
    }

    public List<PalletPreAllocatePartRealtimes> findDataByTime(String task_no) {
        String sql = "from PalletPreAllocatePartRealtimes where task_no!=:task_no order by entity_createdate desc";
        HashMap<String, Object> map = new HashMap<>();
        map.put("task_no", task_no);
        return super.findAll(sql, map);
    }

    public List<String> findTaskNoByTime(Integer count) {
        String sql = "select task_no from pallet_pre_allocate_part_realtimes group by task_no order by entity_createdate desc limit " + (count - 1);
        List<Map<String, Object>> bySql = super.findBySql(sql);
        List<String> taskNoList = new ArrayList<>();
        for (Map<String, Object> map : bySql) {
            String task_no = StringUtils.getStringValue(map.get("task_no"));
            taskNoList.add(task_no);
        }
        return taskNoList;
    }


    public List<PalletPreAllocatePartRealtimes> findListByPartModelAndStatus(String part_model, String status, String allocated) {
        String sql = "from PalletPreAllocatePartRealtimes where part_model=:part_model and status=:status and allocated=:allocated order by entity_createdate desc";
        HashMap<String, Object> map = new HashMap<>();
        map.put("part_model", part_model);
        map.put("status", Integer.parseInt(status));
        map.put("allocated", Integer.parseInt(allocated));
        return super.findAll(sql, map);
    }

    public PalletPreAllocatePartRealtimes findByTaskNoAndSortNumber(String task_no, int sort_number) {
        String jpql = "from PalletPreAllocatePartRealtimes where sort_number=:sort_number and task_no=:taskNo";
        HashMap<String, Object> map = new HashMap<>();
        map.put("sort_number", sort_number);
        map.put("taskNo", task_no);
        return super.find(jpql, map);
    }

    public List<PalletPreAllocatePartRealtimes> findManualSortTaskInfo(String taskNo, String partSizeTypeNos) {
        String sql = "from PalletPreAllocatePartRealtimes where  status<>1 and task_no='" + taskNo + "' and size_type_no in (" + partSizeTypeNos + ")";
        HashMap<String, Object> map = new HashMap<>();

        return super.findAll(sql);
    }

    public PalletPreAllocatePartRealtimes findByQRCode(String taskNo, String partModel, String qrCode) {
        String jpql = "from PalletPreAllocatePartRealtimes where   status = 1 and allocated = 1 and stack_status =0 and part_model=:part_model and task_no=:taskNo and (graph_code_content = '"+qrCode+"' or plain_code_content = '"+qrCode+"')";
        HashMap<String, Object> map = new HashMap<>();
        map.put("part_model", partModel);
        map.put("taskNo", taskNo);
        return super.find(jpql, map);
    }

    public void deleteByTaskNoAndSortNumber(String taskNo, Integer sortNumber) {
        String sql = "delete from pallet_pre_allocate_part_realtimes where task_no = '" + taskNo + "' and sort_number =" + sortNumber;
        execteSql(sql, null);
    }

    public PalletPreAllocatePartRealtimes queryByCasingAndSortNumber(String casing_model, Integer sort_number) {
        String jpql = "from PalletPreAllocatePartRealtimes where casing_model=:casing_model and sort_number=:sort_number";
        HashMap<String, Object> map = new HashMap<>();
        map.put("casing_model", casing_model);
        map.put("sort_number", sort_number);
        PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = super.find(jpql, map);
        return palletPreAllocatePartRealtimes;
    }

    public PalletPreAllocatePartRealtimes queryByTaskNoAndSortNumber(String task_no, Integer sort_number) {
        String jpql = "from PalletPreAllocatePartRealtimes where task_no=:task_no and sort_number=:sort_number";
        HashMap<String, Object> hashMap = new HashMap<>();
        hashMap.put("task_no",task_no);
        hashMap.put("sort_number",sort_number);
        PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = super.find(jpql, hashMap);
        return palletPreAllocatePartRealtimes;
    }

    public List<Map<String, Object>> getSizeTypeNo(String taskNo,String stationNo,Integer allocated,List<Integer> statusList,List<String> sizeTypeNoList){
        String sql =  "SELECT" +
                " size_type_no,status " +
                " FROM" +
                " pallet_pre_allocate_part_realtimes " +
                " WHERE 1 = 1";
                if(StringUtils.isNotEmpty(taskNo)){
                    sql += " AND task_no = '"+taskNo+"' ";
                }
                if(StringUtils.isNotEmpty(stationNo)){
                    sql += " AND station_no = '"+stationNo+"' ";
                }
                if(allocated != null){
                    sql += " AND allocated = "+allocated+" ";
                }
                if(statusList != null && statusList.size() > 0){
                    if(statusList.size() == 1){
                        sql += " AND `status` = "+statusList.get(0)+" ";
                    }else{
                        String param = "";
                        for(int i : statusList){
                            param += i + ",";
                        }
                        if(param.endsWith(",")){
                            param = param.substring(0,param.length()-1);
                        }
                        sql += " AND `status` in ("+param+") ";
                    }
                }
                if(sizeTypeNoList != null && sizeTypeNoList.size() > 0){
                    if(sizeTypeNoList.size() == 1){
                        sql += " AND size_type_no = "+sizeTypeNoList.get(0)+" ";
                    }else{
                        String param = "";
                        for(String s : sizeTypeNoList){
                            param += s + ",";
                        }
                        if(param.endsWith(",")){
                            param = param.substring(0,param.length()-1);
                        }
                        sql += " AND size_type_no in ("+param+") ";
                    }
                }
        sql +=" GROUP BY size_type_no ORDER BY `status` DESC , size_type_no DESC";
        return findBySql(sql, null);
    }

    public List<Map<String, Object>> getSizeTypeNoByFirstTask(List<String> sizeTypeNoList){
        String sql = "SELECT" +
                " ppapr.size_type_no" +
                " FROM" +
                " pallet_pre_allocate_part_realtimes  ppapr" +
                " WHERE" +
                " task_no = (SELECT task_no FROM tasks t WHERE t.task_no = ppapr.task_no AND t.task_status = -1 ORDER BY t.entity_createdate LIMIT 1)";
        if(sizeTypeNoList != null && sizeTypeNoList.size() > 0){
            if(sizeTypeNoList.size() == 1){
                sql += " AND ppapr.size_type_no = "+sizeTypeNoList.get(0)+" ";
            }else{
                String param = "";
                for(String s : sizeTypeNoList){
                    param += s + ",";
                }
                if(param.endsWith(",")){
                    param = param.substring(0,param.length()-1);
                }
                sql += " AND ppapr.size_type_no in ("+param+") ";
            }
        }
        sql +=" GROUP BY ppapr.size_type_no ORDER BY ppapr.size_type_no DESC";
        return findBySql(sql, null);
    }

    public List<Map<String, Object>> findByPartModelAndStatus(String part_model, String partSizeTypeNos) {
        String sql = "select part_flow from pallet_pre_allocate_part_realtimes a " +
                "where part_model = '"+part_model+"'  and size_type_no in ("+partSizeTypeNos+") " +
                " and task_no = (SELECT task_no FROM tasks t WHERE t.task_no = a.task_no AND t.task_status = -1 ORDER BY t.entity_createdate LIMIT 1) " +
                "ORDER BY size_type_no desc ,entity_createdate ";
        return findBySql(sql, null);
    }

    public List<Map<String, Object>> findMaxSortNo(String taskNo, String sortStation) {
        String sql = "select id,max(sort_order_num) as max_sort_number from pallet_pre_allocate_part_realtimes " +
                " where task_no = '" + taskNo + "'  and sort_station = '"+sortStation+"' ";
        return findBySql(sql, null);
    }

    public  List<Map<String,Object>> findByTaskNoAndNoStatus(String task_no, int status) {
        String sql = "select * from pallet_pre_allocate_part_realtimes where task_no = '"+task_no+"' and `status` != '"+status+"'";
        return findBySql(sql,null);
    }

    public List<Map<String, Object>> getPart(boolean sortingType, boolean stackType, String stationNo) {
        String sql = "select * from pallet_pre_allocate_part_realtimes where status in (0,1) and allocated = 1 and stack_status = 0";
        // 如果入参三级工位实体中“是否（自动）分拣工位”为是，根据入参三级工位实体的工位编号搜索“托盘预分配工件实时表”中“机器人/桁架分拣工位号”
        if (sortingType) {
            sql += " and sort_station = '" + stationNo + "'  ";
        }
        //如果入参三级工位实体中“是否（自动）码盘工位”为是，根据入参三级工位实体的工位编号搜索“托盘预分配工件实时表”中“分配码盘机器人”；
        if (stackType) {
            sql += " and stack_station = '" + stationNo + "'  ";
        }
        return findBySql(sql);
    }

    public void deleteAlreadySortNeverStack(String pallet_no) {
        String sql = "delete from pallet_pre_allocate_part_realtimes where pallet_no = '"+pallet_no+"' and  status = 1";
        execteSql(sql,null);
    }

    public void updateNeverSortPart(String pallet_no) {
        String sql = "update pallet_pre_allocate_part_realtimes set ccs_pallet_no = '',allocated = 0,pallet_pre_stack_part_id = ''," +
                "pallet_no = '',pallet_position_no = '',stack_station = '' where pallet_no = '"+pallet_no+"' and  status = 0";
        execteSql(sql,null);
    }

    public List<Map<String, Object>> findArriveStationParts(String sortingStationNo, String part_model) {
        String sql = "SELECT\n" +
                "\ta.*,\n" +
                "\tcount( a.part_model ) part_num \n" +
                "FROM\n" +
                "\tpallet_pre_allocate_part_realtimes a \n" +
                "WHERE\n" +
                "\ta.station_no = '"+sortingStationNo+"' \n" +
                "\tAND a.STATUS = 1 \n" +
                "\tAND a.stack_status in (0,2) \n" +
                "\tAND a.part_model = '"+part_model+"' \n" +
                "\tAND a.sort_number NOT IN ( SELECT b.sort_number FROM got_position_not_return_result b WHERE b.task_no = a.task_no ) \n" +
                "GROUP BY\n" +
                "\ta.part_model,\n" +
                "\ta.task_no \n" +
                "ORDER BY\n" +
                "\tpart_num DESC";
        return findBySql(sql, null);
    }

    public List<Map<String, Object>> getTemplatePartList(String taskNo, String stationNo) {
        String sql = "select * from pallet_pre_allocate_part_realtimes where task_no = '"+taskNo+"' and station_no = '"+stationNo+"' group by part_model";
        return findBySql(sql, null);
    }

    public List<Map<String, Object>> findModelPartsAndPalletPreAllocatePart(String task_no,String station2){
        String sql = "select a.part_model from pallet_pre_allocate_part_realtimes a left join standard_parts b on a.part_model = b.part_model where a.task_no = '"+task_no+"' and a.status !=1 " +
                " and (a.station_no != '"+station2+"' or a.station_no is null) " +
                " and b.status = 2 and b.sucker_status = 2 group by a.part_model";
        return findBySql(sql, null);
    }

    public List<Map<String, Object>>  findTaskNoAndPartModel(String task_no,String station_no){
        String sql = "select * from pallet_pre_allocate_part_realtimes where (station_no!='"+station_no+"' or station_no is null) and task_no = '"+task_no+"' and status != 1";
        return findBySql(sql,null);
    }

    public List<Map<String, Object>> findPartFlow(String partModels) {
        String sql = "select DISTINCT part_flow,part_model from pallet_pre_allocate_part_realtimes" ;
        if (StringUtils.isNotEmpty(partModels)) {
            sql +=  " where part_model in " + partModels;
        }
        return findBySql(sql,null);
    }

    public PalletPreAllocatePartRealtimes findTrussGetOnePart(String stationNo,String sortStation){
        String sql = "from PalletPreAllocatePartRealtimes where station_no=:stationNo and sort_station!=:sortStation and status in (0,2) order by sort_order_num";
        HashMap<String, Object> map = new HashMap<>();
        map.put("stationNo",stationNo);
        map.put("sortStation",sortStation);
        return find(sql,map);
    }

    /**
     * 获取可抓工件预分配实时表列表
     * @param stationNo3 三级工位编号
     * @param task 任务编号
     * @return
     */
    public List<Map<String, Object>> getGrabPalletPreAllocatePartRealtimes(String stationNo3, String task) {
        String sql = "select * from pallet_pre_allocate_part_realtimes where 1=1 " ;
        if (StringUtils.isNotEmpty(stationNo3)) {
            sql +=  " and sort_station='" + stationNo3+"' ";
        }
        if (StringUtils.isNotEmpty(task)) {
            sql +=  " and task_no='" + task+"' ";
        }
        sql += " and status = 0 order by allocated desc,joint_grab_no asc,sort_order_num asc LIMIT 2 ";
        return findBySql(sql,null);
    }


    /**
     * 获取未抓工件预分配实时表列表
     * @param stationNo3 三级工位编号
     * @param taskNo  任务编号
     * @param joint_grab_no 联抓编号
     * @param sort_order_num 工件序号
     * @return
     */
    public List<Map<String, Object>> getNotGrabPalletPreAllocatePartRealtimes(String stationNo3, String taskNo,String joint_grab_no,int sort_order_num) {
        String sql = "select * from pallet_pre_allocate_part_realtimes where 1=1 " ;
        if (StringUtils.isNotEmpty(stationNo3)) {
            sql +=  " and sort_station='" + stationNo3+"' ";
        }
        if (StringUtils.isNotEmpty(taskNo)) {
            sql +=  " and task_no='" + taskNo+"' ";
        }
        if (StringUtils.isNotEmpty(joint_grab_no)) {
            sql +=  " and joint_grab_no='" + joint_grab_no+"' ";
        }
        if (sort_order_num>0) {
            sql +=  " and sort_order_num=" + sort_order_num+" ";
        }
        sql += " and joint_grab_no != '' and status = 0 order by joint_grab_no asc,sort_order_num asc ";
        return findBySql(sql,null);
    }

    /**
     * 获取当前任务带工件长宽的预分配实时表数据
     * @param taskNo
     * @return
     */
    public List<Map<String, Object>> getAvailablePartList(String taskNo) {
        String sql = "select a.* from pallet_pre_allocate_part_realtimes a where 1=1 " ;
        if (StringUtils.isNotEmpty(taskNo)) {
            sql +=  " and a.task_no='" + taskNo+"' ";
        }
        sql += "  order by a.sort_order_num asc ";
        return findBySql(sql,null);
    }

    public void updatePalletAndStatus(String palletPositonNo){
        String sql = "UPDATE pallet_pre_allocate_part_realtimes  " +
                " SET pallet_position_no = '', " +
                " pallet_no = '', " +
                " pallet_pre_stack_part_id = '', " +
                " allocated = 0, " +
                " request_id = '', " +
                " ccs_pallet_no = '', " +
                " joint_grab_no = ''," +
                " stack_station =  '' " +
                " WHERE " +
                "pallet_position_no = '"+palletPositonNo+"'  " +
                " AND allocated = 1  " +
                " AND `status` = 0";
        execteSql(sql,null);
    }

    /**
     *根据工件型号，分拣状态喝分配状态获取数据
     * @param part_model
     * @param status
     * @param allocated
     * @return
     */
    public List<Map<String, Object>> getPalletPreAllocatePartRealtimes(String part_model, int status,int allocated) {
        String sql = "select * from pallet_pre_allocate_part_realtimes where 1=1 " ;
        if (StringUtils.isNotEmpty(part_model)) {
            sql +=  " and part_model='" + part_model+"' ";
        }
        sql += " and status = "+status+" and allocated = "+allocated+" order by entity_createdate ";
        return findBySql(sql,null);
    }

    public void updateByTaskNoAndSortNo(String jointGrabNo, String taskNo, Integer sortNo) {
        String sql = "update pallet_pre_allocate_part_realtimes set joint_grab_no = '"+jointGrabNo+"' where task_no = '"+taskNo+"' and sort_number = "+sortNo+" and allocated = 0";
        execteSql(sql,null);
    }

    public List<PalletPreAllocatePartRealtimes> findByTaskGroupNoAndJoinGrabNo(String taskGroupNo, String jointGrabNo) {
        String sql = "from PalletPreAllocatePartRealtimes where task_group_no = '"+taskGroupNo+"' and joint_grab_no like '"+jointGrabNo+"%' ORDER BY joint_grab_no desc";
        return super.findAll(sql);
    }

    public void updateJointGrabNo(String stationNo2,String taskNo){
        String sql = "update pallet_pre_allocate_part_realtimes set joint_grab_no = CASE WHEN joint_grab_no NOT LIKE 'OLD_%' THEN CONCAT( 'OLD_', joint_grab_no ) ELSE joint_grab_no END,STATUS = 0,allocated = 0 WHERE station_no = '"+stationNo2+"' AND task_no = '"+taskNo+"' AND STATUS != 1";
        execteSql(sql, null);
    }

    public List<Map<String, Object>> findJointGrabNo(String stationNo2,String taskNo){
        String sql = "select * from pallet_pre_allocate_part_realtimes where station_no = '"+stationNo2+"' AND task_no = '"+taskNo+"' AND STATUS != 1";
        return findBySql(sql, null);
    }

    public void updateJointGrabNoAndAllocated(String Ccs_pallet_no,String jointGrabNo,String palletPostionId, String palletBasicId, String palletPostStackPartId, String taskNo, Integer sortNo) {
        String sql = "update pallet_pre_allocate_part_realtimes set joint_grab_no = '"+jointGrabNo+"',ccs_pallet_no = '"+Ccs_pallet_no+"' ,allocated = 1,pallet_position_no = '"+palletPostionId+"',pallet_no = '"+palletBasicId+"'," +
                "pallet_pre_stack_part_id = '"+palletPostStackPartId+"',insert_time = now() where task_no = '"+taskNo+"' and sort_number = "+sortNo;
        execteSql(sql,null);
    }

    public void updateAllocatedAndStatus(String taskNo, String sortNo) {
        String sql = "update pallet_pre_allocate_part_realtimes set status = 3 ,allocated = 2 where task_no = '"+taskNo+"' and sort_number = "+sortNo;
        execteSql(sql,null);
    }

    public List<Map<String, Object>> findIdAndJointGrabNo(String taskNo,Integer sortNumber){
        String sql = "select id,joint_grab_no from pallet_pre_allocate_part_realtimes where task_no = '"+taskNo+"' and sort_number = '"+sortNumber+"'";
        return findBySql(sql,null);
    }

    public void updateDataByPalletPositionNo(String palletPositionNo) {
        String sql = "update pallet_pre_allocate_part_realtimes set pallet_position_no = '',pallet_no = '',stack_station = '',ccs_pallet_no = '' ,pallet_pre_stack_part_id = '' ,allocated = 0" +
                ",joint_grab_no = SUBSTRING_INDEX(joint_grab_no, '_', 1) where pallet_position_no = '"+palletPositionNo+"' and stack_status = 0";
        execteSql(sql,null);
    }

    public List<Map<String, Object>> findByPalletAndStatusAndAllocated(String palletPositionNo) {
        String sql = "select * from pallet_pre_allocate_part_realtimes where pallet_position_no = '"+palletPositionNo+"' and status = 0 and allocated = 1";
        return findBySql(sql,null);
    }

    public void updateDataById(String palletPreAllocatePartRealtimesId) {
        String sql = "update pallet_pre_allocate_part_realtimes set stack_station = '',pallet_position_no = '',pallet_no = ''," +
                "pallet_pre_stack_part_id = '',allocated = 0,ccs_pallet_no = '',joint_grab_no = '' where id = '"+palletPreAllocatePartRealtimesId+"'";
        execteSql(sql,null);
    }
    /**
     * “托盘预分配工件实时表”查询出“托盘位置编号”，“三级工位编号”。
     * 查询条件：“生产任务编号”为入参“生产任务实体”的“任务编号”，“工位编号”为入参“二级工位编号”，“分配状态”为“1 已分配”。分组条件：按“托盘位置编号”、“三级工位编号”分组。
     * @return
     */
    public List<PalletPreAllocatePartRealtimes> getByTaskNoAndStationNoAndAllocated(String task_no, String station_no2, int allocated){
        String sql = "from PalletPreAllocatePartRealtimes where task_no = '"+task_no+"' and station_no = '"+station_no2+"' and allocated = "+allocated+" and status = 0 group by pallet_position_no,station_no ";
        return super.findAll(sql);
    }
}
