package com.tjpd.common.visionAbnormalResend.dao;

import com.tjpd.common.visionAbnormalResend.domain.SendFailureMessages;
import com.tjpd.platform.core.BaseDao;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class SendFailureMessagesDao extends BaseDao<SendFailureMessages> {
    public void deleteByBusinessKey(String businessKey){
        String sql = "delete from send_failure_messages where business_key = '" + businessKey + "' and interface_id != '2107'";
        execteSql(sql,null);
    }

    public List<Map<String, Object>> getSendFailureInfo() {
        String sql = "SELECT " +
                " sfm.*, " +
                " d.provider, " +
                " d.interface_name, " +
                " d.group_no, " +
                " d.sort_number, " +
                " d.dev_url, " +
                " d.prod_url, " +
                " d.retry_duration, " +
                " d.retry_times, " +
                " d.retry_failed_delete  " +
                "FROM " +
                " send_failure_messages sfm " +
                " INNER JOIN data_interfaces d ON d.id = sfm.interface_id  " +
                "WHERE " +
                " (sfm.sent_times < d.retry_times or  d.retry_times = -1)" +
                " AND need_send = 1  " +
                "ORDER BY " +
                " sfm.station_no1 ASC,"+
                " sfm.interface_id ASC,"+
                " sfm.first_sent_time ASC";
        return findBySql(sql,null);
    }

    public void deleteByBusinessKeyAndPendingContent(String pallet_position_no) {
        String sql ="delete from send_failure_messages where (business_key is null or business_key = '') and pending_content like '%"+pallet_position_no+"%'";
        execteSql(sql,null);
    }
}
