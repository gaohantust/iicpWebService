package com.tjpd.sortingMatching.virtualPallets.dao;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.virtualPallets.domain.VirtualPallets;
import org.springframework.stereotype.Repository;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class VirtualPalletsDao extends BaseDao<VirtualPallets> {

    /**
     * 根据任务编号查询虚拟托盘基础信息表
     *
     * @param task_no
     */
    public List<Map<String, Object>> findTaskNo(String task_no, String station_no) {
        String sql = "select * from VIRTUAL_PALLETS where task_no = '" + task_no + "' and sort_station_no = '" + station_no + "'";
        return findBySql(sql, null);
    }

    public VirtualPallets findBySortStationNoAndStatus(String station_no, int status) {
        String jpql = "from VirtualPallets where stack_station_no =:stack_station_no and status=:status";
        Map<String, Object> params = new HashMap<>();
        params.put("stack_station_no", station_no);
        params.put("status", status);
        return find(jpql, params);
    }

    public List<VirtualPallets> findByTaskNoAndStationNo(String taskNo , Station stationNo, String casingModel, String pallet_position_no, Integer status) {
        String jpql = "from VirtualPallets where 1=1 ";
        Map<String, Object> params = new HashMap<>();
        if (StringUtils.isNotEmpty(taskNo)){

            if(stationNo.getIsSortingType()){
                jpql += " and task_no=:task_no";
                params.put("task_no", taskNo);
            }else if(stationNo.getIsStackType()){
                jpql += " and id=:task_no";
                params.put("task_no", taskNo);
            }
        }
        if (stationNo!=null){
            if(stationNo.getIsSortingType()){
                jpql += " and sort_station_no=:sort_station_no";
                params.put("sort_station_no", stationNo.getStationNo());
            }else if(stationNo.getIsStackType()){
                jpql += " and stack_station_no=:stack_station_no";
                params.put("stack_station_no", stationNo.getStationNo());
            }

        }
        if (StringUtils.isNotEmpty(casingModel)){
            jpql += " and casing_model=:casing_model";
            params.put("casing_model", casingModel);
        }
        if (StringUtils.isNotEmpty(pallet_position_no)){
            jpql += " and pallet_position_no=:pallet_position_no";
            params.put("pallet_position_no", pallet_position_no);
        }
        if (status != null){
            jpql += "and status=:status";
            params.put("status", status);
        }
        return findAll(jpql, params);
    }

    /**
     *
     * @param taskNo 任务编号
     * @param stationNo 分拣停靠位
     * @param pallet_position_no 虚拟托盘编号
     * @param status 托盘状态
     * @return
     */
    public List<VirtualPallets> getVirtualPallets(String taskNo ,String stationNo,String pallet_position_no,Integer status) {
        String jpql = "from VirtualPallets where 1=1 ";
        Map<String, Object> params = new HashMap<>();
        if (StringUtils.isNotEmpty(taskNo)){
            jpql += " and task_no=:task_no";
            params.put("task_no", taskNo);
        }
        if (StringUtils.isNotEmpty(stationNo)){
            jpql += " and sort_station_no=:sort_station_no ";
            params.put("sort_station_no", stationNo);
        }
        if (StringUtils.isNotEmpty(pallet_position_no)){
            jpql += " and pallet_position_no=:pallet_position_no";
            params.put("pallet_position_no", pallet_position_no);
        }
        if (status != null){
            jpql += " and status=:status";
            params.put("status", status);
        }
        jpql+=" order by start_time desc";
        return findAll(jpql, params);
    }

    public VirtualPallets getVirtualPalletsStack(String taskNo ,String stationNo,String pallet_position_no,Integer status) {
        String jpql = "from VirtualPallets where 1=1 ";
        Map<String, Object> params = new HashMap<>();
        if (StringUtils.isNotEmpty(taskNo)){
            jpql += " and task_no=:task_no";
            params.put("task_no", taskNo);
        }
        if (StringUtils.isNotEmpty(stationNo)){
            jpql += " and stack_station_no=:stack_station_no ";
            params.put("stack_station_no", stationNo);
        }
        if (StringUtils.isNotEmpty(pallet_position_no)){
            jpql += " and pallet_position_no=:pallet_position_no";
            params.put("pallet_position_no", pallet_position_no);
        }
        if (status != null){
            jpql += " and status=:status";
            params.put("status", status);
        }
        return find(jpql, params);
    }

    public VirtualPallets getVirtualPallets(String pallet_position_no , Date end_time, Integer status) {
        String jpql = "from VirtualPallets where pallet_position_no =:pallet_position_no and status=:status and" +(end_time==null?" end_time is null":" end_time = "+end_time);
        Map<String, Object> params = new HashMap<>();
        params.put("pallet_position_no", pallet_position_no);
        params.put("status", status);
        return find(jpql, params);
    }
    public VirtualPallets findByStackStationNoAndStatus(String stack_station_no,Integer status) {
        String jpql = "from VirtualPallets where sort_station_no =:sort_station_no and status=:status";
        Map<String, Object> params = new HashMap<>();
        params.put("sort_station_no", stack_station_no);
        params.put("status", status);
        return find(jpql, params);
    }

    public VirtualPallets findByTaskNoAndStationNoAndStatus(String task_no, String station2, Integer status) {
        String jpql = "from VirtualPallets where sort_station_no =:sort_station_no and status=:status and task_no=:task_no";
        Map<String, Object> params = new HashMap<>();
        params.put("sort_station_no", station2);
        params.put("status", status);
        params.put("task_no", task_no);
        return find(jpql, params);
    }
    public VirtualPallets findByPalletPositionNoAndStatus(String pallet_position_no,Integer status) {
        String jpql = "from VirtualPallets where status=:status and pallet_position_no=:pallet_position_no";
        Map<String, Object> params = new HashMap<>();
        params.put("pallet_position_no", pallet_position_no);
        params.put("status", status);
        return find(jpql, params);
    }

    public void updateStartSortingFilename(String task_no, String station_no, String fileName) {
        String sql = "update virtual_pallets set start_soring_filename = '"+fileName+"' where task_no = '"+task_no+"' and stack_station_no = '"+station_no+"' ";
        execteSql(sql,null);
    }

    public void updateStartSortingFilenameById(String id, String fileName) {
        String sql = "update virtual_pallets set start_soring_filename = '"+fileName+"' where id = '"+id+"'";
        execteSql(sql,null);
    }

    public List<Map<String, Object>> queryByTaskNoAndSortNumber(String taskNo, Integer sortNumber) {
        String sql = "select vpp.id as vppid,vp.status,vpp.virtual_pallet_id,vpp.new_sort_number from virtual_pallets vp left join virtual_pallet_parts vpp on vp.id = vpp.virtual_pallet_id " +
                "where vpp.task_no = '"+taskNo+"' and vpp.sort_number = "+sortNumber;
        List<Map<String, Object>> mapList = super.findBySql(sql);
        return mapList;
    }

    public void deleteByTaskNo(String taskNo) {
        String sql = "delete from virtual_pallets where task_no = '"+taskNo+"'";
        execteSql(sql,null);
    }

    public void updateStatusById(String id, int status) {
        String sql = "update virtual_pallets set `status` = '"+status+"' where id = '"+id+"' ";
        execteSql(sql,null);
    }

    public List<Map<String, Object>> findVirNumberByStationNoAndStatus(String parentId, int status) {
        String sql = "SELECT\n" +
                "\ta.* \n" +
                "FROM\n" +
                "\tvirtual_pallets a\n" +
                "WHERE\n" +
                "\ta.sort_station_no = '"+parentId+"' \n" +
                "\tAND a.STATUS = '"+status+"' \n" +
                "ORDER BY\n" +
                "\ta.start_time";
        return findBySql(sql,null);
    }

    public List<Map<String, Object>> findByStationNoAndStatusAndPartModel(String parentStation, String part_model, int status) {
        String sql = "select b.part_flow from virtual_pallets a INNER JOIN virtual_pallet_parts b on a.id = b.virtual_pallet_id " +
                "where a.stack_station_no = '"+parentStation+"' and b.part_model = '"+part_model+"' and a.status = '"+status+"'";
        return findBySql(sql,null);
    }

    public List<Map<String, Object>> getRunningById(List<String> batchNoList) {
        String sql = "select id from virtual_pallets  where  (status = 3 or status = 5)";

        if(batchNoList.size() == 1){
            sql += "and id = '"+batchNoList.get(0)+"'";
        }else{
            String params = "";
            for(String s : batchNoList){
                params += "'" + s+"',";
            }
            if(params.endsWith(",")){
                params = params.substring(0,params.length()-1);
            }
            sql += "and id in ("+params+")";
        }
        return findBySql(sql,null);
    }
}
