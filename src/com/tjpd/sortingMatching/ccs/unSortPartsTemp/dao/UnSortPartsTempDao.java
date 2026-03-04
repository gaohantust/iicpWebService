package com.tjpd.sortingMatching.ccs.unSortPartsTemp.dao;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.sortingMatching.ccs.unSortPartsTemp.domain.UnSortPartsTemp;
import org.springframework.stereotype.Repository;

import java.util.HashMap;

/**
 * @author hanyubao
 */
@Repository
public class UnSortPartsTempDao extends BaseDao<UnSortPartsTemp> {
    public void deleteByTaskNo(String taskNo){
        String sql = "delete from unsorting_parts_temps where task_no = '" + taskNo + "' ";
        execteSql(sql, null);
    }

    public UnSortPartsTemp queryTaskNoAndSortNumber(String task_no, Integer sort_number) {
        String jpql = "from UnSortPartsTemp where task_no = :task_no and sort_number = :sort_number";
        HashMap<String, Object> hashMap = new HashMap<>();
        hashMap.put("task_no", task_no);
        hashMap.put("sort_number", sort_number);
        UnSortPartsTemp unSortPartsTemp = super.find(jpql, hashMap);
        return unSortPartsTemp;
    }

    public UnSortPartsTemp queryByVirtualIdAndSortNumber(String virtual_pallet_id, Integer new_sort_number) {
        String jpql = "from UnSortPartsTemp where virtual_pallet_id = :virtual_pallet_id and new_sort_number = :new_sort_number";
        HashMap<String, Object> hashMap = new HashMap<>();
        hashMap.put("virtual_pallet_id", virtual_pallet_id);
        hashMap.put("new_sort_number", new_sort_number);
        UnSortPartsTemp unSortPartsTemp = super.find(jpql, hashMap);
        return unSortPartsTemp;
    }

    public UnSortPartsTemp findPartBySortNo(String sort_no, String model, String station_no2, String taskNo) {
        String jpql = "from UnSortPartsTemp where sort_number=:sort_number and casing_model=:model and task_no=:taskNo and station_no=:station_no2";
        HashMap<String, Object> map = new HashMap<>();
        map.put("sort_number", Integer.valueOf(sort_no));
        map.put("model", model);
        map.put("station_no2", station_no2);
        map.put("taskNo", taskNo);
        return super.find(jpql, map);
    }
}
