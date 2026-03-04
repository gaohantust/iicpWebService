package com.tjpd.sortingMatching.ccs.startTask.servive;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.DateUtils;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Date;

@Service
public class StartTaskCommonService {
    @Autowired
    private ReceiveTaskService receiveTaskService;
    /**
     * 方法名称：initTaskWhenSteelReady //钢板就位初始化生产任务
     * 方法入参：
     * Station station2二级工位实体
     * Task task生产任务实体
     * JSONObject jsonObject接口入参对象
     * 方法返回值：
     * ResponseBody
     */
    public IicpResponseBody initTaskWhenSteelReady(Station station2, Tasks task, JSONObject jsonObject) {
        //方法执行逻辑：
        //①　更新“生产任务实体”的相关属性，并保存到数据库。相关属性说明：
        //任务状态：1执行中
        //二级工位编号：入参“二级工位实体”的“工位编号”
        //开始时间：当前时间
        //强制结束任务状态：0，
        //强制报工状态：0，
        //暂停任务状态：0，
        //结束任务后处理：0，
        //钢板就位报文文件名：“钢板就位报文文件名”变量
        //是否基于工位原点偏移量：如果“生产任务信息”中存在“是否基于工位原点偏移量”，则设置此属性。
        //钢板X方向偏移量：如果“生产任务信息”中存在“X偏移量”，则设置此属性。
        //钢板Y方向偏移量：如果“生产任务信息”中存在“Y偏移量”，则设置此属性。
        //钢板角度偏移量：如果“生产任务信息”中存在“角度偏移量”，则设置此属性。
        task =  receiveTaskService.findByID(task.getId());
        task.setTask_status(1);
        task.setStation_no(station2.getStationNo());
        task.setStart_time(new Date());
        task.setForce_finish_status(0);
        task.setReport_status(0);
        task.setPause_status(0);
        task.setAction_after_finished(0);
        task.setStart_soring_filename(task.getStart_soring_filename());
        Integer isOriginOffset = jsonObject.getInteger("is_origin_offset");
        if (isOriginOffset != null) {
            task.setIs_origin_offset(isOriginOffset);
        }
//        task.setIs_origin_offset(isOriginOffset);
        Double offsetX = jsonObject.getDouble("offset_x");
        if (offsetX != null) {
            task.setSteel_x_offset(offsetX);
        }
        Double offsetY = jsonObject.getDouble("offset_y");
        if (offsetY != null) {
            task.setSteel_y_offset(offsetY);
        }
        Double offsetAngle = jsonObject.getDouble("offset_angle");
        if (offsetAngle != null) {
            task.setSteel_angle_offset(offsetAngle);
        }
        receiveTaskService.save( task);

        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        iicpResponseBody.setResponse_result(0);

        iicpResponseBody.setRequest_code(jsonObject.getString("request_code"));
        iicpResponseBody.setResponse_time(DateUtils.getDate2());
        return iicpResponseBody;
    }
}
