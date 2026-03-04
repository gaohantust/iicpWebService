package com.tjpd.sortingMatching.ccs.receiveTask.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;
import java.util.Date;

@Table(name = "tasks")
@Entity
@org.hibernate.annotations.Table(appliesTo = "tasks", comment = "生产任务表")
public class Tasks extends BusinessEntity {

//    @Column(nullable = true, length = 40)
//    @ColumnExt(comment = "任务组编号", order = 1)
//    private String task_group_no;


    /*对应下发任务接口的“任务组号（task_group_no）”。即原“任务组号”。
     如果是双板，虚拟成一个任务编号。分拣功能中使用此字段。*/
    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "任务编号", order = 7)
    private String task_no;

    /*
     * 任务组编号
     * */
    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "任务组编号", order = 8)
    private String task_group_no;

    /*
     * 任务顺序号
     * */
    @Column(nullable = true)
    @ColumnExt(comment = "任务顺序号", order = 9)
    private Integer task_sort_number;
    /*
    * 请求报文ID。
    * */
//    @Column(nullable = true, length = 40)
//    @ColumnExt(comment = "请求报文ID", order = 11)
//    private String sub_task_no;


    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "套料图型号", order = 20)
    private String casing_model;

    /**
     * -1待解析，
     * 0解析中，
     * 1解析失败，
     * 2解析成功
     * 3部分解析成功
     */
    @Column(nullable = true)
    @ColumnExt(comment = "解析状态", order = 30)
    private int status;
    /**
     *-1：已下发（未开始），1：执行中，2：已完成，98：自动强制结束，99：手动强制结束
     */
    @Column(nullable = true)
    @ColumnExt(comment = "任务状态", order = 40)
    private int task_status;
    /**
     * 0：默认，1：需结束，2：已结束
     */
    @Column(nullable = true)
    @ColumnExt(comment = "强制结束任务状态", order = 45)
    private Integer force_finish_status = 0;

    public Integer getForce_finish_status() {
        return force_finish_status;
    }

    public void setForce_finish_status(Integer force_finish_status) {
        this.force_finish_status = force_finish_status;
    }

    /**
     * 0：默认，1：需报工，2：已报工
     */
    @Column(nullable = true)
    @ColumnExt(comment = "强制报工状态", order = 50)
    private Integer report_status = 0;

    @Column(nullable = true)
    @ColumnExt(comment = "暂停任务状态,0：默认，1：需暂停，2：已暂停", order = 51)
    private Integer pause_status = 0;

    /**
     * 0未报工（初始值）、1已报工
     */
    @Column(nullable = true)
    @ColumnExt(comment = "完成整张钢板报工状态", order = 55)
    private Integer finish_status = 0;

    @Column(nullable = true)
    @ColumnExt(comment = "结束任务后处理", order = 56)
    private Integer action_after_finished;

    /**
     * 原始图纸路径
     */
    @Column(nullable = true, length = 255)
    @ColumnExt(comment = "套料图文件下载路径", order = 50)
    private String casing_url;


    @Column(nullable = true)
    @ColumnExt(comment = "钢板工件定位1：巡边盲抓，2：单工件定位抓取\n" +
            "如果不需要，不提供该属性，数据库中存储为0。", order = 57)
    private Integer position_type;

    public Integer getPosition_type() {
        if (position_type==null){
            return 0;
        }
        return position_type;
    }

    public void setPosition_type(Integer position_type) {
        if (position_type==null){
            position_type = 0;
        }
        this.position_type = position_type;
    }

    /**
     *
     */
    @Column(nullable = true)
    @ColumnExt(comment = "盲抓工件方式时使用，由切割机提供巡边数据", order = 51)
    private Double steel_x_offset;

    @Column(nullable = true)
    @ColumnExt(comment = "盲抓工件方式时使用，由切割机提供巡边数据", order = 52)
    private Double steel_y_offset;

    @Column(nullable = true)
    @ColumnExt(comment = "盲抓工件方式时使用，由切割机提供巡边数据。基于顺时针方向", order = 53)
    private Double steel_angle_offset;

    /**
     * 是否基于工位原点偏移量	is_origin_offset	int	0：否，1：是 未提供则处理为默认值1
     * 钢板基准点X	steel_base_x	double	存储视觉识别钢板位置结果,基于视觉基准点
     * 钢板基准点Y	steel_base_y	double	基于视觉基准点
     * 钢板实际角度	steel_actual_angle	double	基于横向的钢板顺时针偏移角度
     */
    @Column(nullable = true)
    @ColumnExt(comment = "是否基于工位原点偏移量", order = 54)
    private Integer is_origin_offset = 1;
    @Column(nullable = true)
    @ColumnExt(comment = "基于工位原点偏移量时使用，基于工位原点偏移量", order = 55)
    private Double steel_base_x;
    @Column(nullable = true)
    @ColumnExt(comment = "基于工位原点偏移量时使用，基于工位原点偏移量", order = 56)
    private Double steel_base_y;
    @Column(nullable = true)
    @ColumnExt(comment = "基于工位原点偏移量时使用，基于工位原点偏移量", order = 57)
    private Double steel_actual_angle;

    public Integer getIs_origin_offset() {
        return is_origin_offset;
    }

    public void setIs_origin_offset(Integer is_origin_offset) {
        this.is_origin_offset = is_origin_offset;
    }

    public Double getSteel_base_x() {
        return steel_base_x;
    }

    public void setSteel_base_x(Double steel_base_x) {
        this.steel_base_x = steel_base_x;
    }

    public Double getSteel_base_y() {
        return steel_base_y;
    }

    public void setSteel_base_y(Double steel_base_y) {
        this.steel_base_y = steel_base_y;
    }

    public Double getSteel_actual_angle() {
        return steel_actual_angle;
    }

    public void setSteel_actual_angle(Double steel_actual_angle) {
        this.steel_actual_angle = steel_actual_angle;
    }

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "钢板材质", order = 60)
    private String steel_material;

    /**
     *
     */
    @Column(nullable = true)
    @ColumnExt(comment = "基于排版图原点的抓取点最左侧x坐标", order = 61)
    private Double center_reach_left;

    @Column(nullable = true)
    @ColumnExt(comment = "基于排版图原点的抓取点最右侧x坐标", order = 62)
    private Double center_reach_right;


    /**
     * 单位毫米
     */
    @Column(nullable = true)
    @ColumnExt(comment = "钢板长度", order = 70)
    private double steel_length;

    @Column(nullable = true)
    @ColumnExt(comment = "钢板宽度", order = 80)
    private double steel_width;

    @Column(nullable = true)
    @ColumnExt(comment = "钢板厚度", order = 90)
    private double steel_thickness;

    @Column(nullable = true, length = 10)
    @ColumnExt(comment = "钢板利用率", order = 100)
    private String steel_utilization;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "套料图号", order = 110)
    private String casing_no;

    /**
     * 1：自动分拣，默认值
     * 0：手动分拣
     * 直切钢板自动分拣，坡口切割钢板手动分拣
     */
    @Column(nullable = true)
    @ColumnExt(comment = "是否自动分拣工件", order = 120)
    private int auto_sorting;

    /**
     * 工位编号，中控下发任务时如果有，则赋值。否则在钢板就位时更新
     */
    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "停靠位", order = 130)
    private String station_no;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "三级工位编号", order = 135)
    private String station_no3;

    /**
     * 是否已反馈给中控解析成功结果 1：是，0：否
     */
    @Column(nullable = true)
    @ColumnExt(comment = "已反馈解析成功结果", order = 140)
    private Integer feedback_successful;

    @Column(nullable = true, length = 200)
    @ColumnExt(comment = "钢板就位报文文件名", order = 150)
    private String start_soring_filename;

    @Column(nullable = true)
    @ColumnExt(comment="开始时间",order=160)
    private Date start_time;

    @Column(nullable = true)
    @ColumnExt(comment = "任务类型 0:分拣任务，1配盘任务，2合盘任务", order = 170)
    private Integer task_type;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "结构件型号", order = 180)
    private String structure_model;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "目标托盘类型ID", order = 190)
    private String target_pallet_type_id;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "目标托盘中控编号", order = 200)
    private String target_ccs_pallet_no;

    @Column(nullable = true, length = 4000)
    @ColumnExt(comment = "其它属性", order = 210)
    private String others;

    public String getStation_no3() {
        return station_no3;
    }

    public void setStation_no3(String station_no3) {
        this.station_no3 = station_no3;
    }

    public Integer getTask_type() {
        return task_type;
    }

    public void setTask_type(Integer task_type) {
        this.task_type = task_type;
    }

    public String getStructure_model() {
        return structure_model;
    }

    public void setStructure_model(String structure_model) {
        this.structure_model = structure_model;
    }

    public String getTarget_pallet_type_id() {
        return target_pallet_type_id;
    }

    public void setTarget_pallet_type_id(String target_pallet_type_id) {
        this.target_pallet_type_id = target_pallet_type_id;
    }

    public String getTarget_ccs_pallet_no() {
        return target_ccs_pallet_no;
    }

    public void setTarget_ccs_pallet_no(String target_ccs_pallet_no) {
        this.target_ccs_pallet_no = target_ccs_pallet_no;
    }

//    public String getSub_task_no() {
//        return sub_task_no;
//    }
//
//    public void setSub_task_no(String sub_task_no) {
//        this.sub_task_no = sub_task_no;
//    }

    public String getTask_group_no() {
        return task_group_no;
    }

    public void setTask_group_no(String task_group_no) {
        this.task_group_no = task_group_no;
    }

    public Integer getTask_sort_number() {
        return task_sort_number;
    }

    public void setTask_sort_number(Integer task_sort_number) {
        this.task_sort_number = task_sort_number;
    }
    //    public String getTask_group_no() {
//        return task_group_no;
//    }
//
//    public void setTask_group_no(String task_group_no) {
//        this.task_group_no = task_group_no;
//    }

    public Integer getAction_after_finished() {
        if (action_after_finished==null){
            action_after_finished=0;
        }
        return action_after_finished;
    }

    public void setAction_after_finished(Integer action_after_finished) {
        if (action_after_finished==null){
            action_after_finished=0;
        }
        this.action_after_finished = action_after_finished;
    }

    public Double getSteel_x_offset() {
        return steel_x_offset;
    }

    public void setSteel_x_offset(Double steel_x_offset) {
        this.steel_x_offset = steel_x_offset;
    }

    public Double getSteel_y_offset() {
        return steel_y_offset;
    }

    public void setSteel_y_offset(Double steel_y_offset) {
        this.steel_y_offset = steel_y_offset;
    }

    public Double getSteel_angle_offset() {
        return steel_angle_offset;
    }

    public void setSteel_angle_offset(Double steel_angle_offset) {
        this.steel_angle_offset = steel_angle_offset;
    }

    public String getTask_no() {
        return task_no;
    }

    public void setTask_no(String task_no) {
        this.task_no = task_no;
    }

    public String getCasing_model() {
        return casing_model;
    }

    public void setCasing_model(String casing_model) {
        this.casing_model = casing_model;
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public int getTask_status() {
        return task_status;
    }

    public void setTask_status(int task_status) {
        this.task_status = task_status;
    }

    public Integer getFinish_status() {
        return finish_status;
    }

    public void setFinish_status(Integer finish_status) {
        this.finish_status = finish_status;
    }

    public String getCasing_url() {
        return casing_url;
    }

    public void setCasing_url(String casing_url) {
        this.casing_url = casing_url;
    }

    public String getSteel_material() {
        return steel_material;
    }

    public void setSteel_material(String steel_material) {
        this.steel_material = steel_material;
    }

    public double getSteel_length() {
        return steel_length;
    }

    public void setSteel_length(double steel_length) {
        this.steel_length = steel_length;
    }

    public double getSteel_width() {
        return steel_width;
    }

    public void setSteel_width(double steel_width) {
        this.steel_width = steel_width;
    }

    public double getSteel_thickness() {
        return steel_thickness;
    }

    public void setSteel_thickness(double steel_thickness) {
        this.steel_thickness = steel_thickness;
    }

    public String getSteel_utilization() {
        return steel_utilization;
    }

    public void setSteel_utilization(String steel_utilization) {
        this.steel_utilization = steel_utilization;
    }

    public String getCasing_no() {
        return casing_no;
    }

    public void setCasing_no(String casing_no) {
        this.casing_no = casing_no;
    }

    public int getAuto_sorting() {
        return auto_sorting;
    }

    public void setAuto_sorting(int auto_sorting) {
        this.auto_sorting = auto_sorting;
    }

    public String getStation_no() {
        return station_no;
    }

    public void setStation_no(String station_no) {
        this.station_no = station_no;
    }

    public Integer getFeedback_successful() {
        return feedback_successful;
    }

    public void setFeedback_successful(Integer feedback_successful) {
        this.feedback_successful = feedback_successful;
    }

    public String getStart_soring_filename() {
        return start_soring_filename;
    }

    public void setStart_soring_filename(String start_soring_filename) {
        this.start_soring_filename = start_soring_filename;
    }

    public Date getStart_time() {
        return start_time;
    }

    public void setStart_time(Date start_time) {
        this.start_time = start_time;
    }

    public Integer getReport_status() {
        return report_status;
    }

    public void setReport_status(Integer report_status) {
        this.report_status = report_status;
    }

    public String getOthers() {
        return others;
    }

    public void setOthers(String others) {
        this.others = others;
    }

    public Integer getPause_status() {
        if (pause_status==null){
            pause_status=0;
        }
        return pause_status;
    }

    public void setPause_status(Integer pause_status) {
        if (pause_status==null){
            pause_status=0;
        }
        this.pause_status = pause_status;
    }

    public Double getCenter_reach_left() {
        return center_reach_left;
    }

    public void setCenter_reach_left(Double center_reach_left) {
        this.center_reach_left = center_reach_left;
    }

    public Double getCenter_reach_right() {
        return center_reach_right;
    }

    public void setCenter_reach_right(Double center_reach_right) {
        this.center_reach_right = center_reach_right;
    }
}
