package com.tjpd.sortingMatching.ccs.steelRealtimes.dao;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.sortingMatching.ccs.steelRealtimes.domain.SteelRealTimes;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;


@Repository
public class SteelRealTimesDao extends BaseDao<SteelRealTimes> {


    public List<SteelRealTimes> getAll() {
        String jpql = "from SteelRealTimes order by begin_time ASC";

        return findAll(jpql);
    }

    public void deleteByTaskNo(String task_no) {
        String sql = "delete from STEEL_REALTIMES where task_no ='" + task_no + "'";
        execteSql(sql, null);
    }



    /**
     * 查询“钢板信息实时表”中数据，根据“开始时间”正序排序，
     * @return
     */
    public List<Map<String, Object>> findData() {
        String sql = "select * from STEEL_REALTIMES ORDER BY begin_time";
        return findBySql(sql,null);
    }

    public void deleteSteelRealtimes(String taskNo){
        String sql = "delete from STEEL_REALTIMES where task_no = '"+taskNo+"'";
        execteSql(sql,null);
    }

    public List<Map<String, Object>> findByStatus(int status) {
        String sql = "select * from steel_realtimes where status = '"+status+"' ORDER BY begin_time limit 1";
        return findBySql(sql,null);
    }

    public void updateBeginTime(String task_no) {
        String sql = "update steel_realtimes set begin_time = NOW() where task_no = '"+task_no+"'";
        execteSql(sql,null);
    }
}
