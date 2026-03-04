package com.tjpd.setting.palletPosition.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;
import javax.persistence.Transient;

@Table(name = "pallet_positions")
@Entity
@org.hibernate.annotations.Table(appliesTo = "pallet_positions", comment = "托盘位置配置表")
public class PalletPosition extends BusinessEntity {

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "托盘位置编号", order = 1)
    private String pallet_position_no;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "父托盘位置ID", order = 10)
    private String parent_position_id;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "柔性托盘位置GROUP", order = 20)
    private String flexible_position_group;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "托盘位置简称", order = 30)
    private String pallet_short_name;

    @Column(nullable = true)
    @ColumnExt(comment = "托盘状态", order = 40)
    private int pallet_state;

    @Column(nullable = true)
    @ColumnExt(comment = "托盘用途", order = 45)
    private Integer pallet_usage;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "托盘类型ID", order = 50)
    private String pallet_type_id;

    @Column(nullable = true)
    @ColumnExt(comment = "端拾器固定释放高度", order = 60)
    private Double sucker_fixed_height;

    @Column(nullable = true)
    @ColumnExt(comment = "托盘左上角距父托盘左上角横向长度。虚拟子托盘为必须项", order = 61)
    private Double x_on_parent_pallet;

    @Column(nullable = true)
    @ColumnExt(comment = "托盘左上角距父托盘左上角纵向长度。虚拟子托盘为必须项", order = 62)
    private Double y_on_parent_pallet;

    @Column(nullable = true)
    @ColumnExt(comment = "端拾器动态最大释放高度", order = 70)
    private Double sucker_max_height;

    @Column(nullable = true)
    @ColumnExt(comment = "托盘旋转角度", order = 80)
    private Double rotation_angle;

    @Column(nullable = true)
    @ColumnExt(comment = "托盘坐标原点位置", order = 90)
    private int origin_position;
    @Column(nullable = true)
    @ColumnExt(comment = "端拾器中心点可达左侧x坐标", order = 92)
    private Double center_reach_left;
    @Column(nullable = true)
    @ColumnExt(comment = "端拾器中心点可达右侧x坐标", order = 93)
    private Double center_reach_right;
    @Column(nullable = true)
    @ColumnExt(comment = "端拾器中心点可达上方y坐标", order = 94)
    private Double center_reach_top;
    @Column(nullable = true)
    @ColumnExt(comment = "端拾器中心点可达下方y坐标", order = 95)
    private Double center_reach_bottom;

    @Column(nullable = true)
    @ColumnExt(comment = "端拾器边缘可达左侧x坐标", order = 100)
    private double edge_reach_left;

    @Column(nullable = true)
    @ColumnExt(comment = "端拾器边缘可达右侧x坐标", order = 110)
    private double edge_reach_right;

    @Column(nullable = true)
    @ColumnExt(comment = "端拾器边缘可达上方y坐标", order = 120)
    private double edge_reach_top;

    @Column(nullable = true)
    @ColumnExt(comment = "端拾器边缘可达下方y坐标", order = 130)
    private double edge_reach_bottom;

    @Column(nullable = true, length = 500)
    @ColumnExt(comment = "工件流向", order = 140)
    private String part_flow;

    /*
     *  1：拉回相同规格空托盘
     *  2：拉回相同规格半筐托盘或空托盘（高强钢暂定）
     *  3：拉回柔性相关空托盘
     *  4：拉回柔性相关半筐托盘或空托盘
     * */
    @Column(nullable = true)
    @ColumnExt(comment = "码盘策略", order = 150)
    private int pallet_strategy;

    //拉回托盘策略
    //1：拉回相同规格空托盘
    //2：拉回相同规格半筐托盘或空托盘（高强钢暂定）
    //3：拉回柔性相关空托盘
    //4：拉回柔性相关半筐托盘或空托盘
    @Column(nullable = true,columnDefinition = "2")
    @ColumnExt(comment = "拉回托盘策略", order = 151)
    private int back_strategy;

    @Column(nullable = true)
    @ColumnExt(comment="是否混码 0否，1是",order=160)
    private int is_mixed=0;

    @Column(nullable = true)
    @ColumnExt(comment="是否异常料筐 0否，1是",order=165)
    private Integer is_lost;

    public Integer getIs_lost() {
        return is_lost;
    }

    public void setIs_lost(Integer is_lost) {
        this.is_lost = is_lost;
    }

    @Column(nullable = true)
    @ColumnExt(comment = "放置工件方式 1：凌空固定高度放置工件，2：凌空计算最小高度放置工件，3：按当前垛高度放置工件", order = 170)
    private Integer put_part_type;

    @Column(nullable = true)
    @ColumnExt(comment = "查找码放位置方式 0：随形码放，1：按区域居中码放", order = 172)
    private Integer find_position_type;
    @Column(nullable = true)
    @ColumnExt(comment = "区域行数", order = 174)
    private Integer area_rows;
    @Column(nullable = true)
    @ColumnExt(comment = "区域列数", order = 176)
    private Integer area_columns;

    public Integer getFind_position_type() {
        return find_position_type;
    }

    public void setFind_position_type(Integer find_position_type) {
        this.find_position_type = find_position_type;
    }

    public Integer getArea_rows() {
        return area_rows;
    }

    public void setArea_rows(Integer area_rows) {
        this.area_rows = area_rows;
    }

    public Integer getArea_columns() {
        return area_columns;
    }

    public void setArea_columns(Integer area_columns) {
        this.area_columns = area_columns;
    }

    @Column(nullable = true)
    @ColumnExt(comment = "托盘定位拍照点1的X坐标", order = 180)
    private Double photo_point_x1;
    @Column(nullable = true)
    @ColumnExt(comment = "托盘定位拍照点1的Y坐标", order = 190)
    private Double photo_point_y1;
    @Column(nullable = true)
    @ColumnExt(comment = "托盘定位拍照点2的X坐标", order = 200)
    private Double photo_point_x2;
    @Column(nullable = true)
    @ColumnExt(comment = "托盘定位拍照点2的Y坐标", order = 210)
    private Double photo_point_y2;

    @Transient
    private Integer sort_number;

    public Integer getSort_number() {
        return sort_number;
    }

    public void setSort_number(Integer sort_number) {
        this.sort_number = sort_number;
    }

    public Double getX_on_parent_pallet() {
        return x_on_parent_pallet;
    }

    public void setX_on_parent_pallet(Double x_on_parent_pallet) {
        this.x_on_parent_pallet = x_on_parent_pallet;
    }

    public Double getY_on_parent_pallet() {
        return y_on_parent_pallet;
    }

    public void setY_on_parent_pallet(Double y_on_parent_pallet) {
        this.y_on_parent_pallet = y_on_parent_pallet;
    }

    public String getPallet_position_no() {
        return pallet_position_no;
    }

    public void setPallet_position_no(String pallet_position_no) {
        this.pallet_position_no = pallet_position_no;
    }

    public String getParent_position_id() {
        return parent_position_id;
    }

    public void setParent_position_id(String parent_position_id) {
        this.parent_position_id = parent_position_id;
    }

    public String getFlexible_position_group() {
        return flexible_position_group;
    }

    public void setFlexible_position_group(String flexible_position_group) {
        this.flexible_position_group = flexible_position_group;
    }

    public String getPallet_short_name() {
        return pallet_short_name;
    }

    public void setPallet_short_name(String pallet_short_name) {
        this.pallet_short_name = pallet_short_name;
    }

    public int getPallet_state() {
        return pallet_state;
    }

    public void setPallet_state(int pallet_state) {
        this.pallet_state = pallet_state;
    }

    public String getPallet_type_id() {
        return pallet_type_id;
    }

    public void setPallet_type_id(String pallet_type_id) {
        this.pallet_type_id = pallet_type_id;
    }

    public Double getSucker_fixed_height() {
        return sucker_fixed_height;
    }

    public void setSucker_fixed_height(Double sucker_fixed_height) {
        this.sucker_fixed_height = sucker_fixed_height;
    }

    public Double getSucker_max_height() {
        return sucker_max_height;
    }

    public void setSucker_max_height(Double sucker_max_height) {
        this.sucker_max_height = sucker_max_height;
    }

    public Double getRotation_angle() {
        return rotation_angle;
    }

    public void setRotation_angle(Double rotation_angle) {
        this.rotation_angle = rotation_angle;
    }

    public int getOrigin_position() {
        return origin_position;
    }

    public void setOrigin_position(int origin_position) {
        this.origin_position = origin_position;
    }

    public double getEdge_reach_left() {
        return edge_reach_left;
    }

    public void setEdge_reach_left(double edge_reach_left) {
        this.edge_reach_left = edge_reach_left;
    }

    public double getEdge_reach_right() {
        return edge_reach_right;
    }

    public void setEdge_reach_right(double edge_reach_right) {
        this.edge_reach_right = edge_reach_right;
    }

    public double getEdge_reach_top() {
        return edge_reach_top;
    }

    public void setEdge_reach_top(double edge_reach_top) {
        this.edge_reach_top = edge_reach_top;
    }

    public double getEdge_reach_bottom() {
        return edge_reach_bottom;
    }

    public void setEdge_reach_bottom(double edge_reach_bottom) {
        this.edge_reach_bottom = edge_reach_bottom;
    }

    public String getPart_flow() {
        return part_flow;
    }

    public void setPart_flow(String part_flow) {
        this.part_flow = part_flow;
    }

    public int getPallet_strategy() {
        return pallet_strategy;
    }

    public void setPallet_strategy(int pallet_strategy) {
        this.pallet_strategy = pallet_strategy;
    }

    public int getBack_strategy() {
        return back_strategy;
    }

    public void setBack_strategy(int back_strategy) {
        this.back_strategy = back_strategy;
    }

    public int getIs_mixed() {
        return is_mixed;
    }

    public void setIs_mixed(int is_mixed) {
        this.is_mixed = is_mixed;
    }

    public Integer getPut_part_type() {
        return put_part_type;
    }

    public void setPut_part_type(Integer put_part_type) {
        this.put_part_type = put_part_type;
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

    public Double getCenter_reach_top() {
        return center_reach_top;
    }

    public void setCenter_reach_top(Double center_reach_top) {
        this.center_reach_top = center_reach_top;
    }

    public Double getCenter_reach_bottom() {
        return center_reach_bottom;
    }

    public void setCenter_reach_bottom(Double center_reach_bottom) {
        this.center_reach_bottom = center_reach_bottom;
    }

    public Integer getPallet_usage() {
        return pallet_usage;
    }

    public void setPallet_usage(Integer pallet_usage) {
        this.pallet_usage = pallet_usage;
    }

    public Double getPhoto_point_x1() {
        return photo_point_x1;
    }

    public void setPhoto_point_x1(Double photo_point_x1) {
        this.photo_point_x1 = photo_point_x1;
    }

    public Double getPhoto_point_y1() {
        return photo_point_y1;
    }

    public void setPhoto_point_y1(Double photo_point_y1) {
        this.photo_point_y1 = photo_point_y1;
    }

    public Double getPhoto_point_x2() {
        return photo_point_x2;
    }

    public void setPhoto_point_x2(Double photo_point_x2) {
        this.photo_point_x2 = photo_point_x2;
    }

    public Double getPhoto_point_y2() {
        return photo_point_y2;
    }

    public void setPhoto_point_y2(Double photo_point_y2) {
        this.photo_point_y2 = photo_point_y2;
    }
}
