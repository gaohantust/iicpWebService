package com.tjpd.sortingMatching.virtualPalletParts.dao;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.sortingMatching.virtualPalletParts.domain.VirtualPalletParts;
import com.tjpd.sortingMatching.virtualPallets.domain.VirtualPallets;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class VirtualPalletPartsDao extends BaseDao<VirtualPalletParts> {

    /**
     * 根据虚拟托盘基础信息表id删除虚拟托盘工件表数据
     *
     * @param virtual_pallet_id
     */
    public void deleteVirtualPalletId(String virtual_pallet_id) {
        String sql = "delete from VIRTUAL_PALLET_PARTS where virtual_pallet_id = '" + virtual_pallet_id + "'";
        execteSql(sql, null);
    }

    public boolean isExistSub(String virtual_pallet_id) {
        String sql = "select 1 from VIRTUAL_PALLET_PARTS where virtual_pallet_id = '" + virtual_pallet_id + "'";
        List<Map<String, Object>> bySql = findBySql(sql, null);
        if (bySql.size() > 0)
            return true;
        return false;
    }

    public VirtualPalletParts getByVirtualPalletIdAndPartModelAndSortNumber(String virtualPalletId, String partModel,
                                                                            Integer sortNumber) {
        String jpql = "from VirtualPalletParts where 1=1 ";
        Map<String, Object> params = new HashMap<>();
        if (StringUtils.isNotEmpty(virtualPalletId)) {
            jpql += " and virtual_pallet_id=:virtual_pallet_id";
            params.put("virtual_pallet_id", virtualPalletId);
        }
        if (StringUtils.isNotEmpty(partModel)) {
            jpql += " and part_model=:part_model";
            params.put("part_model", partModel);
        }
        if (sortNumber != null) {
            jpql += "and sort_number=:sort_number";
            params.put("sort_number", sortNumber);
        }
        return find(jpql, params);
    }

    public VirtualPalletParts getByVirtualPalletIdAndNewSortNumber(String virtualPalletId,
                                                                   Integer newSortNumber) {
        String jpql = "from VirtualPalletParts where virtual_pallet_id=:virtual_pallet_id and new_sort_number=:new_sort_number";
        Map<String, Object> params = new HashMap<>();
        params.put("virtual_pallet_id", virtualPalletId);
        params.put("new_sort_number", newSortNumber);
        return find(jpql, params);
    }


    public VirtualPalletParts getByTaskNoAndSortNumber(String taskNo,Integer sortNum){
        String jpql = "from VirtualPalletParts where task_no=:task_no and sort_number=:sort_number order by start_time desc";
        Map<String, Object> params = new HashMap<>();
        params.put("task_no", taskNo);
        params.put("sort_number", sortNum);
        return find(jpql, params);
    }

    public List<Map<String, Object>> getByVirtualPalletId(String virtualPalletId) {
    String sql = "SELECT" +
            " vpp.*," +
            " sp.part_length" +
            " FROM" +
            " virtual_pallet_parts vpp" +
            " inner JOIN standard_parts sp ON vpp.part_model = sp.part_model " +
            " WHERE" +
            " vpp.virtual_pallet_id = '" + virtualPalletId + "'";

    return findBySql(sql,null);
    }
    public List<Map<String, Object>> getByVirtualPalletNo(String virtualPalletNo,Integer stackStatus){
        String sql = "SELECT" +
                " vpp.*" +
                " FROM" +
                " virtual_pallet_parts vpp" +
                " WHERE" +
                " vpp.pallet_position_no = '" + virtualPalletNo + "'";
        if(stackStatus != null){
            sql += " AND vpp.stack_status = " + stackStatus;
        }
        sql += "ORDER BY vpp.grab_type DESC,vpp.station_no3 ASC,vpp.new_sort_number ASC";

        return findBySql(sql,null);
    }

    public List<Map<String, Object>> getByVirtualPalletNoAndStationL3No(String virtualPalletNo,String stationL3No){
        String sql = "SELECT" +
                " vpp.*" +
                " FROM" +
                " virtual_pallet_parts vpp" +
                " WHERE" +
                " vpp.pallet_position_no = '" + virtualPalletNo + "'" +
                " AND vpp.station_no3 ='" + stationL3No + "'" +
                " ORDER BY sort_order_num DESC";
        return findBySql(sql,null);
    }

    public List<Map<String, Object>> getByTaskNoAndStation(String taskNo, String stationNo, int status, int partStatus) {
        String sql = "SELECT" +
                " vpp.* " +
                " FROM" +
                " virtual_pallet_parts vpp" +
                " LEFT JOIN virtual_pallets vp ON vp.id = vpp.virtual_pallet_id " +
                " WHERE vpp.station_no3 is not null " + //剔除虚拟钢板中无法抓取的工件
                " AND vp.id = '" + taskNo + "' " +
                " AND vp.stack_station_no = '" + stationNo + "' " +
                " AND vp.`status` =  " + status +
                " AND vpp.stack_status = " + partStatus;
        return findBySql(sql, null);
    }
    public List<Map<String, Object>> getByTaskNoAndStationCoding(String taskNo, String stationNo, int status, int partStatus,String sub_pallet_no) {
        String sql = "SELECT" +
                " vpp.* " +
                " FROM" +
                " virtual_pallet_parts vpp" +
                " LEFT JOIN virtual_pallets vp ON vp.id = vpp.virtual_pallet_id " +
                " WHERE" +
                " vp.id = '" + taskNo + "' " +
                " AND vp.sort_station_no = '" + stationNo + "' " +
                " AND vp.`status` =  " + status +
//                " AND vpp.sub_pallet_no =  '" + sub_pallet_no +"'"+
                " AND vpp.coding_status = " + partStatus;

        return findBySql(sql, null);
    }

    public List<Map<String, Object>> getByTaskNoAndStation(String taskNo,String stationNo){
        String sql = "SELECT * FROM virtual_pallet_parts WHERE task_no = '"+taskNo+"' AND sort_station_no3 = '"+stationNo+"' ORDER BY new_sort_number DESC LIMIT 1";
        return findBySql(sql, null);
    }

    public void updateStationInfo(String virtual_pallet_id, String station_no2, String station_no3,double virtualPartInterval) {
        String sql = "update virtual_pallet_parts set station_no2 = '" + station_no2
                + "', station_no3 = '" + station_no3 + "' ,left_top_x = left_top_x-"+virtualPartInterval+" where id = '" + virtual_pallet_id + "'";
        execteSql(sql, null);
    }
    public void updateSortOrderNum(String virtualPalletPartId,int sortOrderNo){
        String sql = "update virtual_pallet_parts set sort_order_num = " + sortOrderNo +
                        " where id = '" + virtualPalletPartId + "'";
        execteSql(sql, null);
    }

    public VirtualPalletParts findByParams(String task_no, String station_no3, Integer new_sort_number) {
        String jpql = "from VirtualPalletParts where task_no=:task_no " +
             /*    " and sort_station_no3=:sort_station_no3 "+*/
                "  and sort_number =:sort_number and sort_status = 2"; //1：已码盘（码盘成功），2：码盘中（发送returnPart或returnPallet后更新为此状态）
        Map<String, Object> params = new HashMap<>();
        params.put("task_no", task_no);
        params.put("sort_number", new_sort_number);
        return find(jpql, params);
    }

    public void updateStackStatusByVirtualPalletIdAndStationNo(String taskNoOrVirtualPalletId, String stationNo, int status,String sortNumber) {
        String sql = "update virtual_pallet_parts set stack_status = '"+status+"' where virtual_pallet_id = '"+taskNoOrVirtualPalletId+"' and station_no3 = '"+stationNo+"'";
        if (StringUtils.isNotEmpty(sortNumber)){
            sql += " and new_sort_number not in "+sortNumber;
        }
        execteSql(sql,null);
    }
    public List<Map<String, Object>> getOneByVirtualPalletId(String virtualPalletId){
        String sql = "SELECT * FROM virtual_pallet_parts WHERE virtual_pallet_id = '"+virtualPalletId+"' ORDER BY new_sort_number DESC LIMIT 1";
        return findBySql(sql, null);
    }


    public void deleteByVirtualPalletIdAndStationNo2(String taskNoOrVirtualPalletId, String parentId,String sortNumber) {
        String sql = "delete from virtual_pallet_parts where virtual_pallet_id = '"+taskNoOrVirtualPalletId+"' and station_no2 = '"+parentId+"' and stack_status = 3 ";
        if (StringUtils.isNotEmpty(sortNumber)){
            sql += " and new_sort_number not in "+sortNumber;
        }
        execteSql(sql,null);
    }

    public VirtualPalletParts getByidAndSortNumber(String steel_no, Integer sort_no) {
        String jpql = "from VirtualPalletParts where virtual_pallet_id=:virtual_pallet_id and sort_number=:sort_number order by start_time desc";
        Map<String, Object> params = new HashMap<>();
        params.put("virtual_pallet_id",steel_no );
        params.put("sort_number", sort_no);
        return find(jpql, params);
    }

    public List<VirtualPalletParts> findByIdAndStatus(String task_no, int status) {
        String jpql = "from VirtualPalletParts where virtual_pallet_id=:virtual_pallet_id and stack_status=:stack_status order by start_time desc";
        Map<String, Object> params = new HashMap<>();
        params.put("virtual_pallet_id",task_no );
        params.put("stack_status", status);
        return findAll(jpql, params);
    }

    public List<Map<String, Object>> getByVirtualPalletIdAndStation(String virtualPalletId, String stationNo) {
        // String sql = "SELECT * FROM virtual_pallet_parts WHERE virtual_pallet_id = '"+virtualPalletId+"' AND station_no3 = '"+stationNo+"' and stack_status = 1 ORDER BY sort_order_num DESC ";
        String sql = "SELECT * FROM virtual_pallet_parts WHERE virtual_pallet_id = '"+virtualPalletId+"'  ORDER BY start_time desc,sort_order_num DESC ";
        return findBySql(sql, null);
    }

    public List<Map<String, Object>> getCodeConfigFailedByVirtualPalletId(String virtualPalletId){
        String sql = "SELECT" +
                " vpp.id " +
                " FROM" +
                " virtual_pallet_parts vpp" +
                " LEFT JOIN standard_parts sp ON vpp.part_model = sp.part_model " +
                " WHERE" +
                " vpp.virtual_pallet_id = '" + virtualPalletId + "' " +
                " AND sp.coding_status = 2";
        return findBySql(sql, null);
    }

    public VirtualPalletParts findTaskNoAndSortNumber(String task_no, Integer sort_no) {
        String jpql = "from VirtualPalletParts where virtual_pallet_id=:virtual_pallet_id and new_sort_number=:new_sort_number";
        Map<String, Object> params = new HashMap<>();
        params.put("virtual_pallet_id",task_no );
        params.put("new_sort_number", sort_no);
        return find(jpql, params);
    }

    public List<VirtualPalletParts> findByVirtualPalletIdAndStation(String virtual_pallet_id, String station_no) {
        String jpql = "from VirtualPalletParts where virtual_pallet_id=:virtual_pallet_id and station_no2=:station_no2 and stack_status=:stack_status order by start_time desc";
        Map<String, Object> params = new HashMap<>();
        params.put("virtual_pallet_id",virtual_pallet_id );
        params.put("station_no2",station_no );
        params.put("stack_status", 0);
        return findAll(jpql, params);
    }

    public void deleteByTaskNoAndSortNumber(String taskNo, Integer sortNumber) {
        String sql = "delete from virtual_pallet_parts where tak_no = '"+taskNo+"' and sort_number = "+sortNumber;
        execteSql(sql,null);
    }

    public VirtualPalletParts queryByIdAndSortNumber(String virtual_pallet_id, int new_sort_number) {
        String jpql = "from VirtualPalletParts where virtual_pallet_id=:virtual_pallet_id and new_sort_number=:new_sort_number";
        Map<String, Object> params = new HashMap<>();
        params.put("virtual_pallet_id",virtual_pallet_id );
        params.put("new_sort_number", new_sort_number);
        return find(jpql, params);
    }

    public List<Map<String, Object>> queryByVirtualPalletNoAndSortNumber(String virtualPalletNo, Integer sortNumber) {
        String sql = "select vpp.sort_number,vpp.task_no from virtual_pallets vp left join virtual_pallet_parts vpp on vp.id = vpp.virtual_pallet_id where vp.id = '"+virtualPalletNo+"' and vpp.new_sort_number = "+sortNumber;
        return findBySql(sql, null);
    }
}
