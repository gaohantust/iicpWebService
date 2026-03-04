package com.tjpd.sortingMatching.PalletPreAllocatePartHistories.dao;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.sortingMatching.PalletPreAllocatePartHistories.domain.PalletPreAllocatePartHistories;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author hanyubao
 */
@Repository
public class PalletPreAllocatePartHistoriesDao extends BaseDao<PalletPreAllocatePartHistories> {
    public void deleteByTime(String time) {
        //
        String sql = "delete from pallet_pre_allocate_part_histories where entity_createdate <= '"+time +"'";

        execteSql(sql,null);
    }

    public PalletPreAllocatePartHistories findByTaskNoAndSortNumber(String task_no, String sort_number) {
        String jpql = "from PalletPreAllocatePartHistories where task_no =:task_no " +
                " and sort_number= :sort_number";
        Map<String, Object> param = new HashMap<String, Object>();
        param.put("task_no", task_no);
        param.put("sort_number", Integer.valueOf(sort_number));
        return find(jpql, param);
    }

    public PalletPreAllocatePartHistories findByTaskNoAndSortNumber(String task_no, String sort_number,String status) {
        String jpql = "from PalletPreAllocatePartHistories where task_no =:task_no " +
                " and sort_number= :sort_number and status=:status";
        Map<String, Object> param = new HashMap<String, Object>();
        param.put("task_no", task_no);
        param.put("sort_number", Integer.valueOf(sort_number));
        param.put("status", Integer.valueOf(status));
        return find(jpql, param);
    }

    public List<PalletPreAllocatePartHistories> findListByPartModel(String part_model) {
        String jpql = "from PalletPreAllocatePartHistories where part_model=:part_model order by entity_createdate desc";
        Map<String, Object> params = new HashMap<>();
        params.put("part_model",part_model );
        return findAll(jpql, params);
    }
    public List<PalletPreAllocatePartHistories> findListByPartModel(String part_model,String status,String allocated) {
        String jpql = "from PalletPreAllocatePartHistories where part_model=:part_model and status=:status and allocated=:allocated order by entity_createdate desc";
        Map<String, Object> params = new HashMap<>();
        params.put("part_model",part_model );
        params.put("status", Integer.valueOf(status));
        params.put("allocated", Integer.valueOf(allocated));
        return findAll(jpql, params);
    }

    public void deleteByTaskNo(String task_no,int sort_number) {
        String sql = "delete from pallet_pre_allocate_part_histories where task_no = '"+task_no+"' and sort_number = "+sort_number;
        execteSql(sql,null);
    }

    public void deleteTaskNo(String task_no) {
        String sql ="delete from pallet_pre_allocate_part_histories where task_no = '"+task_no+"'";
        execteSql(sql,null);
    }

    public void deleteAllocateParts(String task_no, String stationNo) {
        String sql = "delete from pallet_pre_allocate_part_histories where task_no = '" + task_no + "' and station_no = '" + stationNo + "' ";
        execteSql(sql, null);
    }

    public PalletPreAllocatePartHistories findByCodeContentAndStatus(String qr_code, String plain_code_content, int status, String part_model) {
        Map<String, Object> param = new HashMap<String, Object>();
        String jpql = "from PalletPreAllocatePartHistories where graph_code_content=:graph_code_content and status=:status order by sort_number limit 1 ";
        param.put("status", status);
        param.put("part_model", part_model);
        if (StringUtils.isNotEmpty(qr_code)) { //qr码
            param.put("graph_code_content", qr_code);
            jpql = " from PalletPreAllocatePartHistories where graph_code_content=:graph_code_content and part_model=:part_model and status=:status and code_status = 0  " +
                    " order by sort_number ";
        }else {
            if (StringUtils.isNotEmpty(plain_code_content)) {
                param.put("plain_code_content", plain_code_content);
                jpql = " from PalletPreAllocatePartHistories where plain_code_content=:plain_code_content and part_model=:part_model and status=:status and code_status = 0 " +
                        " order by sort_number ";
            }
        }
        return find(jpql, param);
    }
}
