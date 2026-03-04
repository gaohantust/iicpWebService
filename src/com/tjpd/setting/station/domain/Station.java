package com.tjpd.setting.station.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;
import javax.persistence.Transient;
import java.util.List;

@Table(name = "stations")
@Entity
@org.hibernate.annotations.Table(appliesTo = "stations", comment = "工位表")
public class Station extends BusinessEntity {

    @Column(name = "station_no", nullable = true, length = 40)
    @ColumnExt(comment = "工位编号", order = 1)
    private String stationNo;

    @Column(name = "sort_number", nullable = true)
    @ColumnExt(comment = "顺序号", order = 10)
    private int sortNumber;

    @Column(name = "station_name", nullable = true, length = 30)
    @ColumnExt(comment = "工位名称", order = 20)
    private String stationName;

    @Transient
    private String stationNameL1; //一级工位名称

    public String getStationNameL1() {
        return stationNameL1;
    }

    public void setStationNameL1(String stationNameL1) {
        this.stationNameL1 = stationNameL1;
    }

    @Column(name = "station_short_name", nullable = true, length = 30)
    @ColumnExt(comment = "工位简称", order = 30)
    private String stationShortName;

    @Column(name = "station_type", nullable = true)
    @ColumnExt(comment = "工位类型", order = 40)
    private int stationType;

    //状态 -1：已删除，0：已禁用，1：已启用 默认为已启用
    @Column(name = "status", nullable = true, columnDefinition = "int default 1")
    @ColumnExt(comment = "状态", order = 50)
    private int status;

    @Column(name = "station_level", nullable = true, columnDefinition = "int default 1")
    @ColumnExt(comment = "工位级别", order = 60)
    private int stationLevel;

    @Column(name = "parent_id", nullable = true, length = 40)
    @ColumnExt(comment = "上级工位ID", order = 70)
    private String parentId;

    //用于分拣系统内部抓取坐标处理的基础坐标系
    //（虚拟）钢板停靠方式的配置需要与此字段保持一致，端拾器可达范围基于此字段进行配置
    //只用于一级分拣、虚拟钢板码盘工位和虚拟钢板打码工位配置 0左上角 1左下角 2右上角 3右下角 4中心点 5左中 6右中
    @Column(name = "origin_position", nullable = true)
    @ColumnExt(comment = "工位坐标原点位置 ", order = 80)
    private int originPosition;

    public int getOriginPosition() {
        return originPosition;
    }

    public void setOriginPosition(int originPosition) {
        this.originPosition = originPosition;
    }

    //用于给视觉返回抓取坐标的处理坐标系 只用于一级分拣、虚拟钢板码盘工位和虚拟钢板打码工位配置 0左上角 1左下角 2右上角 3右下角 4中心点 5左中 6右中
    @Column(name = "vision_origin_position", nullable = true)
    @ColumnExt(comment = "视觉坐标原点位置", order = 85)
    private int visionOriginPosition; //基于钢板停靠方式计算的工位坐标原点位置	扩展字段 用于分拣系统内部抓取坐标处理vision_origin_position

    public int getVisionOriginPosition() {
        return visionOriginPosition;
    }

    public void setVisionOriginPosition(int visionOriginPosition) {
        this.visionOriginPosition = visionOriginPosition;
    }

    @Column(name = "coding_position", nullable = true)
    @ColumnExt(comment = "打码基准点位置", order = 90)
    private int codingPosition;

    @Column(name = "center_reach_left", nullable = true)
    @ColumnExt(comment = "端拾器中心点可达左侧x坐标", order = 100)
    private double centerReachLeft;

    @Column(name = "center_reach_right", nullable = true)
    @ColumnExt(comment = "端拾器中心点可达右侧x坐标", order = 110)
    private double centerReachRight;

    @Column(name = "center_reach_top", nullable = true)
    @ColumnExt(comment = "端拾器中心点可达上方y坐标", order = 120)
    private double centerReachTop;

    @Column(name = "center_reach_bottom", nullable = true)
    @ColumnExt(comment = "端拾器中心点可达下方y坐标", order = 130)
    private double centerReachBottom;

    @Column(name = "edge_reach_left", nullable = true)
    @ColumnExt(comment = "端拾器边缘可达左侧x坐标", order = 140)
    private double edgeReachLeft;

    @Column(name = "edge_reach_right", nullable = true)
    @ColumnExt(comment = "端拾器边缘可达右侧x坐标", order = 150)
    private double edgeReachRight;

    @Column(name = "edge_reach_top", nullable = true)
    @ColumnExt(comment = "端拾器边缘可达上方y坐标", order = 160)
    private double edgeReachTop;

    @Column(name = "edge_reach_bottom", nullable = true)
    @ColumnExt(comment = "端拾器边缘可达下方y坐标", order = 170)
    private double edgeReachBottom;

    @Column(name = "screw_tolerance", nullable = true)
    @ColumnExt(comment = "丝杠误差值", order = 180)
    private double screwTolerance;

    @Column(name = "vision_share_folder", nullable = true, length = 255)
    @ColumnExt(comment = "视觉报文共享文件夹根目录", order = 190)
    private String visionShareFolder;

    @Column(name = "vision_templates_share_folders", nullable = true, length = 1000)
    @ColumnExt(comment = "视觉模板共享文件夹根目录", order = 200)
    private String visionTemplatesShareFolders;

    @Column(name = "is_immediate_pallet", nullable = true)
    @ColumnExt(comment = "视觉识别后是否立即请求托盘位置", order = 201)
    private int isImmediatePallet;

    @Column(name = "code_content_share_folder", nullable = true, length = 1000)
    @ColumnExt(comment = "打码内容共享文件夹根目录", order = 210)
    private String codeContentShareFolder;

    @Column(name = "vision_sender_bean_name", nullable = true, length = 255)
    @ColumnExt(comment = "视觉报文发送器bean名称", order = 211)
    private String visionSenderBeanName;
    @Column(name = "is_last_station", nullable = true)
    @ColumnExt(comment = "是否完工工位", order = 220)
    private int isLastStation;

    public int getIsLastStation() {
        return isLastStation;
    }

    public void setIsLastStation(int isLastStation) {
        this.isLastStation = isLastStation;
    }

    //1:按工件排列顺序分拣。
    //2:按工件型号数量尺寸流向分拣。托盘已有工件优先分拣，型号数量多、尺寸大、同工件流向的优先分拣。
    //3:按需分拣。在策略2的基础上锁定托盘位置。
    @Column(name = "sorting_strategy", nullable = true)
    @ColumnExt(comment = "分拣策略", order = 230)
    private int sortingStrategy;


    @Column(name = "identify_steel_plate_type", nullable = true)
    @ColumnExt(comment = "识别钢板方式", order = 238)
    private int identifySteelPlateType;

    @Column(name = "steel_base_point", nullable = true)
    @ColumnExt(comment = "钢板基准点", order = 239)
    private Integer steelBasePoint;

    @Column(name = "support_on_demand", nullable = true)
    @ColumnExt(comment = "是否支持按需分拣", order = 240)
    private boolean supportOnDemand;

    public int getSortingStrategy() {
        return sortingStrategy;
    }

    public Station setSortingStrategy(int sortingStrategy) {
        this.sortingStrategy = sortingStrategy;
        return this;
    }

    public boolean getSupportOnDemand() {
        return supportOnDemand;
    }

    public Station setSupportOnDemand(boolean supportOnDemand) {
        this.supportOnDemand = supportOnDemand;
        return this;
    }

    @Column(name = "stack_station_no", nullable = true, length = 40)
    @ColumnExt(comment = "码盘工位编号", order = 250)
    private String stackStationNo;

    @Column(name = "find_pallet_scope", nullable = true)
    @ColumnExt(comment = "寻找托盘范围", order = 251)
    private int findPalletScope;

    @Column(name = "normal_stack_robot_nums", nullable = true)
    @ColumnExt(comment = "常规码盘机器人数量", order = 252)
    private int normalStackRobotNums;

    public int getNormalStackRobotNums() {
        return normalStackRobotNums;
    }

    public void setNormalStackRobotNums(int normalStackRobotNums) {
        this.normalStackRobotNums = normalStackRobotNums;
    }

    @Column(name = "carry_away_strategy", nullable = true)
    @ColumnExt(comment = "拉走托盘策略", order = 255)
    private int carryAwayStrategy;

    /*
     *   在一级分拣或码盘工位上配置
     *   1：视觉请求工件，2：分拣主动发送工件
     *    未设置或0视为方式1（接口自动处理）
     * */
    @Column(name = "return_part_info_type", nullable = true)
    @ColumnExt(comment = "返回工件信息方式", order = 256)
    private int returnPartInfoType;

    @Column(name = "skip_part_when_no_pallet", nullable = true)
    @ColumnExt(comment = "无可用托盘位置是否跳过工件", order = 257)
    private int skipPartWhenNoPallet;

    @Column(name = "debug_device_type", nullable = true)
    @ColumnExt(comment = "调试设备方式", order = 257)
    private int debugDeviceType;

    //在分拣工位、虚拟钢板码盘工位、虚拟钢板打码工位的一级码盘工位配置。
    //2：左撞线停，3：右撞线停，4：左停靠，5：右停靠
    @Column(name = "virtual_pallet_stop_mode", nullable = true)
    @ColumnExt(comment = "（虚拟）钢板停靠方式", order = 260)
    private Integer virtualPalletStopMode;

    @Column(name = "maximum_stop_duration", nullable = true)
    @ColumnExt(comment = "最长停靠时间", order = 270)
    private int maximumStopDuration;

    @Column(name = "put_part_distance", nullable = true)
    @ColumnExt(comment = "放置工件点与分拣工位出口距离", order = 280)
    private int putPartDistance;

    @Column(name = "grab_part_distance", nullable = true)
    @ColumnExt(comment = "抓取工件点与分拣工位出口距离", order = 290)
    private int grabPartDistance;


    @Column(name = "manual_sort_type", nullable = true)
    @ColumnExt(comment = "人工分拣方式 1:基础分拣方式，2:扫码分拣方式，3:PDA分拣方式", order = 292)
    private Integer manualSortType;

    @Column(name = "manual_std_no_rule", nullable = true, length = 30)
    @ColumnExt(comment = "人工分拣标准料箱编码规则 例如：“STD*”表示编号固定前缀为“STD”，“*STD”表示编号固定后缀为“STD”", order = 293)
    private String manualStdNoRule;

    @Column(name = "manual_pvc_type", nullable = true)
    @ColumnExt(comment = "人工分拣小塑箱方式 1：无小塑箱，2：小塑箱扫描验证编码规则", order = 294)
    private Integer manualPvcType;

    @Column(name = "manual_pvc_no_rule", nullable = true, length = 30)
    @ColumnExt(comment = "人工分拣小塑箱编码规则 例如：“PVC*”表示编号固定前缀为“PVC”，“*PVC”表示编号固定后缀为“PVC””", order = 295)
    private String manualPvcNoRule;

    @Column(name = "is_support_source_to_target", nullable = true)
    @ColumnExt(comment = "是否支持来料托盘转换为目标托盘 一级配盘合盘、配盘、合盘工位配置", order = 296)
    private boolean isSupportSourceToTarget;

    @Column(name = "transport_station_nos", nullable = true, length = 60)
    @ColumnExt(comment = "可转运工位列表 一级配盘合盘工位配置(多个工位用“,”号分割)", order = 297)
    private String transportStationNos;


    @Column(name = "min_target_pallet_qty", nullable = true)
    @ColumnExt(comment = "最小目标托盘位置数量，一级配盘合盘、配盘、合盘工位配置。最小值为1（默认值）", order = 300)
    private Integer minTargetPalletQty;

    @Column(name = "min_idle_pallet_qty", nullable = true)
    @ColumnExt(comment = "最小空闲托盘位置数量，一级配盘合盘、配盘、合盘工位配置。最小值为0（默认值）", order = 300)
    private Integer minIdlePalletQty;


    @Column(name = "polish_wait_stations", nullable = true, length = 128)
    @ColumnExt(comment = "打磨等待依赖工位 一级打磨工位配置(多个工位用“,”号分割)。工件边缘打磨1（P01000）工位工作时，可以在工件边缘打磨2（P02000）和工件上表面打磨1（P11000）工位点击打磨按钮，缓存“开始打磨工件”报文和路径；工件边缘打磨1完成打磨后，自动发送缓存的打磨报文。", order = 310)
    private String polishWaitStations;

    @Column(name = "polish_exclude_stations", nullable = true, length = 128)
    @ColumnExt(comment = "打磨互斥工位 一级打磨工位配置(多个工位用“,”号分割)。工件边缘打磨2（P02000）工位工作时，工件上表面打磨1（P11000）工位不能发送打磨任务。", order = 320)
    private String polishExcludeStations;

    public String getPolishWaitStations() {
        return polishWaitStations;
    }

    public void setPolishWaitStations(String polishWaitStations) {
        this.polishWaitStations = polishWaitStations;
    }

    public String getPolishExcludeStations() {
        return polishExcludeStations;
    }

    public void setPolishExcludeStations(String polishExcludeStations) {
        this.polishExcludeStations = polishExcludeStations;
    }

    public int getIdentifySteelPlateType() {
        return identifySteelPlateType;
    }

    public void setIdentifySteelPlateType(int identifySteelPlateType) {
        this.identifySteelPlateType = identifySteelPlateType;
    }

    public int getSteelBasePoint() {
        return steelBasePoint;
    }

    public void setSteelBasePoint(int steelBasePoint) {
        this.steelBasePoint = steelBasePoint;
    }

    @Transient
    private boolean isSortingType; //是否（自动）分拣工位
    @Transient
    private boolean isStackType; //是否（自动）码盘工位
    @Transient
    private boolean isSortingOrStackType; //是否（自动）分拣工位/码盘工位
    @Transient
    private boolean isRobotLineType; //是否机器人小件输送线工位
    @Transient
    private boolean isTrussLineType; //是否桁架中大件输送线
    @Transient
    private boolean isCodingType; //是否打码工位
    @Transient
    private boolean isVirtualSteel;//是否虚拟钢板 用于判断从虚拟钢板抓取工件场景
    @Transient
    private boolean isManualSortingType; //是否人工分拣工位
    @Transient
    private String parentName; //上级工位名称
    @Transient
    private String stationNoL1;//一级工位编号
    @Transient
    private String stationShortNameL2; // 二级工位简称
    @Transient
    private String stationShortNameL1; // 一级工位简称

    @Transient
    private int stationTypeL1;//一级工位类型
    @Transient
    private String sortingStationNoL1;//码盘工位对应的一级分拣工位编号
    @Transient
    private String sortingStationNoL2s; // 码盘工位对应的二级分拣工位编号列表(分拣停靠位编号> 多个编号用半角逗号分隔
    @Transient
    private boolean isSingleTruss;//是否单桁架（左单桁架、中单桁架、右单桁架）
    @Transient
    private boolean isDoubleTruss;//是否双桁架（左右双桁架、左中双桁架、右中双桁架）
    @Transient
    private boolean isLeftTruss;//是否左单桁架
    @Transient
    private boolean isMiddleTruss;//是否中单桁架（三根桁架时）
    @Transient
    private boolean isRightTruss;//是否右单桁架
    @Transient
    private boolean isLRDoubleTruss;//是否左右双桁架（两根桁架时）
    @Transient
    private boolean isLMDoubleTruss;//是否左中双桁架（三根桁架时）
    @Transient
    private boolean isRMDoubleTruss;//右中双桁架（三根桁架时）
    @Transient
    private String previousStationNoL2;//前一个二级工位编号 同一个一级工位下有多个停靠位时，根据该字段获取兄弟前一个二级工位编号 没有则为空字符串
    @Transient
    private int sortingStrategyOfSortingType; //对应分拣工位的分拣策略”扩展属性 用于各级（1501：桁架静止链板线码盘）码盘工位获得对应分拣工位的分拣策略。
    @Transient
    private String smallCodingStationNoL1; //一级小件打码工位编号 只有“1101：机器人分拣到运动传送带”工位类型的各级工位有此值
    @Transient
    private boolean isSortingWithPalletsType; //是否带实物托盘的（自动）分拣工位
    @Transient
    private boolean isRobot; //是否机器人
    @Transient
    private int robotPosition; //机器人安装位置 0：钢板上方，1：钢板下方
    @Transient
    private boolean isNormalStackRobot; //是否常规码盘机器人 用于1401：机器人运动传送带码盘工位下的三级工位
    @Transient
    private boolean isMatchingType; //是否配盘工位
    @Transient
    private boolean isCombiningType; //是否合盘工位
    @Transient
    private boolean hasPallets; //是否拥有实物托盘或虚拟托盘
    @Transient
    private boolean hasRealPallets; //是否拥有实物托盘
    @Transient
    private boolean hasVirtualPallets; //是否拥有虚拟托盘
    @Transient
    private String partSizeTypeNos; //可分拣/码盘工件尺寸类型 格式为工件尺寸类型编号拼接。例如,10,20,30,   //也是可配盘合盘工件尺寸类型
    @Transient
    private String nextStationNoL2;
    @Transient
    private boolean isTrussSorting1Type; //是否桁架分拣1工位
    @Transient
    private boolean isTrussSorting2Type; //是否桁架分拣2工位
    @Transient
    private String trussSorting2StationNoL2; //桁架分拣2工位的二级工位编号 只有桁架分拣1工位有该值

    @Transient
    private String trussSorting1StationNoL2; //桁架分拣1工位的二级工位编号 只有桁架分拣2工位有该值
    @Transient
    private String singleTrussStationNos;//双析架使用的单架工位编号·两个单析架工位编号用逗号分隔，即使单析架已禁用也会在列表中
    @Transient
    private String doubleTrussStationNos;//单架对应的双析架工位编号·中单析架会属于左中双析架和右中双析架，两个双析架工位编号用逗号分隔，即使双析架已禁用也会在列表中
    @Transient
    private boolean existManualSorting;//是否存在已启用的人工分拣工位 可在任一工位获得该属性

    //是否最后分拣工位 是否已启用的自动/人工分拣工位中的最后同类型工位。
    // 如果最后工位为2个桁架分拣工位或两个人工分拣工位，则2个一级工位都是最后分拣工位。
    // 该属性已扩展到二级工位，可以在同一个一级自动分拣工位下的最后二级自动分拣工位或所有二级人工分拣工位获得该属性。
    @Transient
    private boolean isLastSorting;
    //是否混码工件    工位下超过一半托盘为混码托盘则为true
    @Transient
    private boolean isMixedPart;

    public boolean getIsMixedPart() {
        return isMixedPart;
    }

    public void setIsMixedPart(boolean isMixedPart) {
        this.isMixedPart = isMixedPart;
    }

    public boolean getIsLastSorting() {
        return isLastSorting;
    }

    public void setIsLastSorting(boolean isLastSorting) {
        this.isLastSorting = isLastSorting;
    }

    public boolean getExistManualSorting() {
        return existManualSorting;
    }

    public void setExistManualSorting(boolean existManualSorting) {
        this.existManualSorting = existManualSorting;
    }

    public String getSingleTrussStationNos() {
        return singleTrussStationNos;
    }

    public void setSingleTrussStationNos(String singleTrussStationNos) {
        this.singleTrussStationNos = singleTrussStationNos;
    }

    public String getDoubleTrussStationNos() {
        return doubleTrussStationNos;
    }

    public void setDoubleTrussStationNos(String doubleTrussStationNos) {
        this.doubleTrussStationNos = doubleTrussStationNos;
    }

    public String getTrussSorting1StationNoL2() {
        return trussSorting1StationNoL2;
    }

    public void setTrussSorting1StationNoL2(String trussSorting1StationNoL2) {
        this.trussSorting1StationNoL2 = trussSorting1StationNoL2;
    }

    @Transient
    private List<Station> subStationList; //当前工位下的子工位列表，用于页面显示的字段

    @Transient
    private boolean isMatchingCombiningType; //是否配盘或合盘工位

//    @Transient
//    private boolean needJointGrabPart; //是否需要联抓工件 专用于分拣工位

    @Transient
    private String grabPutTypes; //是否需要联抓工件 专用于分拣工位

    @Transient
    private boolean isSuckerConfigurable; //是否可配置端拾器

    public String getGrabPutTypes() {
        return grabPutTypes;
    }

    public void setGrabPutTypes(String grabPutTypes) {
        this.grabPutTypes = grabPutTypes;
    }

//    public boolean getNeedJointGrabPart() {
//        return needJointGrabPart;
//    }
//
//    public void setNeedJointGrabPart(boolean needJointGrabPart) {
//        this.needJointGrabPart = needJointGrabPart;
//    }

    public Integer getManualSortType() {
        return manualSortType;
    }

    public void setManualSortType(Integer manualSortType) {
        this.manualSortType = manualSortType;
    }

    public String getManualStdNoRule() {
        return manualStdNoRule;
    }

    public void setManualStdNoRule(String manualStdNoRule) {
        this.manualStdNoRule = manualStdNoRule;
    }

    public Integer getManualPvcType() {
        return manualPvcType;
    }

    public void setManualPvcType(Integer manualPvcType) {
        this.manualPvcType = manualPvcType;
    }

    public String getManualPvcNoRule() {
        return manualPvcNoRule;
    }

    public void setManualPvcNoRule(String manualPvcNoRule) {
        this.manualPvcNoRule = manualPvcNoRule;
    }

    public boolean getIsSupportSourceToTarget() {
        return isSupportSourceToTarget;
    }

    public void setIsSupportSourceToTarget(boolean isSupportSourceToTarget) {
        this.isSupportSourceToTarget = isSupportSourceToTarget;
    }

    public boolean getIsSuckerConfigurable() {
        return isSuckerConfigurable;
    }

    public void setIsSuckerConfigurable(boolean suckerConfigurable) {
        isSuckerConfigurable = suckerConfigurable;
    }

    public String getStationShortNameL1() {
        return stationShortNameL1;
    }

    public void setStationShortNameL1(String stationShortNameL1) {
        this.stationShortNameL1 = stationShortNameL1;
    }

    public String getTransportStationNos() {
        return transportStationNos;
    }

    public void setTransportStationNos(String transportStationNos) {
        this.transportStationNos = transportStationNos;
    }

    public boolean getIsMatchingCombiningType() {
        return isMatchingCombiningType;
    }

    public void setIsMatchingCombiningType(boolean matchingCombiningType) {
        this.isMatchingCombiningType = matchingCombiningType;
    }

    public int getSortingStrategyOfSortingType() {
        return sortingStrategyOfSortingType;
    }

    public void setSortingStrategyOfSortingType(int sortingStrategyOfSortingType) {
        this.sortingStrategyOfSortingType = sortingStrategyOfSortingType;
    }

    public List<Station> getSubStationList() {
        return subStationList;
    }

    public void setSubStationList(List<Station> subStationList) {
        this.subStationList = subStationList;
    }

    public boolean getIsTrussSorting1Type() {
        return isTrussSorting1Type;
    }

    public void setIsTrussSorting1Type(boolean trussSorting1Type) {
        this.isTrussSorting1Type = trussSorting1Type;
    }

    public boolean getIsTrussSorting2Type() {
        return isTrussSorting2Type;
    }

    public void setIsTrussSorting2Type(boolean trussSorting2Type) {
        this.isTrussSorting2Type = trussSorting2Type;
    }

    public String getTrussSorting2StationNoL2() {
        return trussSorting2StationNoL2;
    }

    public void setTrussSorting2StationNoL2(String trussSorting2StationNoL2) {
        this.trussSorting2StationNoL2 = trussSorting2StationNoL2;
    }

    public boolean getIsMatchingType() {
        return isMatchingType;
    }

    public void setIsMatchingType(boolean isMatchingType) {
        this.isMatchingType = isMatchingType;
    }

    public boolean getCombiningType() {
        return isCombiningType;
    }

    public void setCombiningType(boolean isCombiningType) {
        this.isCombiningType = isCombiningType;
    }

    public boolean getHasPallets() {
        return hasPallets;
    }

    public void setHasPallets(boolean hasPallets) {
        this.hasPallets = hasPallets;
    }

    public boolean getIsRobot() {
        return isRobot;
    }

    public void setIsRobot(boolean isRobot) {
        this.isRobot = isRobot;
    }

    public int getRobotPosition() {
        return robotPosition;
    }

    public void setRobotPosition(int robotPosition) {
        this.robotPosition = robotPosition;
    }

    public boolean getIsSortingWithPalletsType() {
        return isSortingWithPalletsType;
    }

    public void setIsSortingWithPalletsType(boolean isSortingWithPalletsType) {
        this.isSortingWithPalletsType = isSortingWithPalletsType;
    }

    public String getSmallCodingStationNoL1() {
        return smallCodingStationNoL1;
    }

    public void setSmallCodingStationNoL1(String smallCodingStationNoL1) {
        this.smallCodingStationNoL1 = smallCodingStationNoL1;
    }

    public String getPreviousStationNoL2() {
        return previousStationNoL2;
    }

    public void setPreviousStationNoL2(String previousStationNoL2) {
        this.previousStationNoL2 = previousStationNoL2;
    }

    public String getStationShortNameL2() {
        return stationShortNameL2;
    }

    public void setStationShortNameL2(String stationShortNameL2) {
        this.stationShortNameL2 = stationShortNameL2;
    }

    public String getParentName() {
        return parentName;
    }

    public void setParentName(String parentName) {
        this.parentName = parentName;
    }

    public boolean getIsStackType() {
        return isStackType;
    }

    public void setIsStackType(boolean stackType) {
        this.isStackType = stackType;
    }

    public boolean getIsSortingType() {
        return isSortingType;
    }

    public void setIsSortingType(boolean sortingType) {
        this.isSortingType = sortingType;
    }

    public String getCodeContentShareFolder() {
        return codeContentShareFolder;
    }

    public void setCodeContentShareFolder(String codeContentShareFolder) {
        this.codeContentShareFolder = codeContentShareFolder;
    }

    public String getVisionSenderBeanName() {
        return visionSenderBeanName;
    }

    public void setVisionSenderBeanName(String visionSenderBeanName) {
        this.visionSenderBeanName = visionSenderBeanName;
    }

    public boolean getIsSortingOrStackType() {
        return isSortingOrStackType;
    }

    public void setIsSortingOrStackType(boolean sortingOrStackType) {
        this.isSortingOrStackType = sortingOrStackType;
    }

    public boolean getIsCodingType() {
        return isCodingType;
    }

    public boolean getIsManualSortingType() {
        return isManualSortingType;
    }

    public void setIsManualSortingType(boolean isManualSortingType) {
        this.isManualSortingType = isManualSortingType;
    }

    public void setIsCodingType(boolean codingType) {
        isCodingType = codingType;
    }

    public String getStationNo() {
        return stationNo;
    }

    public void setStationNo(String stationNo) {
        this.stationNo = stationNo;
    }

    public int getSortNumber() {
        return sortNumber;
    }

    public void setSortNumber(int sortNumber) {
        this.sortNumber = sortNumber;
    }

    public String getStationName() {
        return stationName;
    }

    public void setStationName(String stationName) {
        this.stationName = stationName;
    }

    public String getStationShortName() {
        return stationShortName;
    }

    public void setStationShortName(String stationShortName) {
        this.stationShortName = stationShortName;
    }

    public int getStationType() {
        return stationType;
    }

    public void setStationType(int stationType) {
        this.stationType = stationType;
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public int getStationLevel() {
        return stationLevel;
    }

    public void setStationLevel(int stationLevel) {
        this.stationLevel = stationLevel;
    }

    public String getParentId() {
        return parentId;
    }

    public void setParentId(String parentId) {
        this.parentId = parentId;
    }

    public int getCodingPosition() {
        return codingPosition;
    }

    public void setCodingPosition(int codingPosition) {
        this.codingPosition = codingPosition;
    }

    public double getCenterReachLeft() {
        return centerReachLeft;
    }

    public void setCenterReachLeft(double centerReachLeft) {
        this.centerReachLeft = centerReachLeft;
    }

    public double getCenterReachRight() {
        return centerReachRight;
    }

    public void setCenterReachRight(double centerReachRight) {
        this.centerReachRight = centerReachRight;
    }

    public double getCenterReachTop() {
        return centerReachTop;
    }

    public void setCenterReachTop(double centerReachTop) {
        this.centerReachTop = centerReachTop;
    }

    public double getCenterReachBottom() {
        return centerReachBottom;
    }

    public void setCenterReachBottom(double centerReachBottom) {
        this.centerReachBottom = centerReachBottom;
    }

    public double getEdgeReachLeft() {
        return edgeReachLeft;
    }

    public void setEdgeReachLeft(double edgeReachLeft) {
        this.edgeReachLeft = edgeReachLeft;
    }

    public double getEdgeReachRight() {
        return edgeReachRight;
    }

    public void setEdgeReachRight(double edgeReachRight) {
        this.edgeReachRight = edgeReachRight;
    }

    public double getEdgeReachTop() {
        return edgeReachTop;
    }

    public void setEdgeReachTop(double edgeReachTop) {
        this.edgeReachTop = edgeReachTop;
    }

    public double getEdgeReachBottom() {
        return edgeReachBottom;
    }

    public void setEdgeReachBottom(double edgeReachBottom) {
        this.edgeReachBottom = edgeReachBottom;
    }

    public double getScrewTolerance() {
        return screwTolerance;
    }

    public void setScrewTolerance(double screwTolerance) {
        this.screwTolerance = screwTolerance;
    }

    public String getVisionShareFolder() {
        return visionShareFolder;
    }

    public void setVisionShareFolder(String visionShareFolder) {
        this.visionShareFolder = visionShareFolder;
    }

    public String getVisionTemplatesShareFolders() {
        return visionTemplatesShareFolders;
    }

    public void setVisionTemplatesShareFolders(String visionTemplatesShareFolders) {
        this.visionTemplatesShareFolders = visionTemplatesShareFolders;
    }


    public String getStackStationNo() {
        return stackStationNo;
    }

    public void setStackStationNo(String stackStationNo) {
        this.stackStationNo = stackStationNo;
    }

    public Integer getVirtualPalletStopMode() {
        return virtualPalletStopMode;
    }

    public void setVirtualPalletStopMode(Integer virtualPalletStopMode) {
        this.virtualPalletStopMode = virtualPalletStopMode;
    }

    public int getMaximumStopDuration() {
        return maximumStopDuration;
    }

    public void setMaximumStopDuration(int maximumStopDuration) {
        this.maximumStopDuration = maximumStopDuration;
    }

    public int getPutPartDistance() {
        return putPartDistance;
    }

    public void setPutPartDistance(int putPartDistance) {
        this.putPartDistance = putPartDistance;
    }

    public int getGrabPartDistance() {
        return grabPartDistance;
    }

    public void setGrabPartDistance(int grabPartDistance) {
        this.grabPartDistance = grabPartDistance;
    }

    public int getStationTypeL1() {
        return stationTypeL1;
    }

    public void setStationTypeL1(int stationTypeL1) {
        this.stationTypeL1 = stationTypeL1;
    }

    public String getStationNoL1() {
        return stationNoL1;
    }

    public void setStationNoL1(String stationNoL1) {
        this.stationNoL1 = stationNoL1;
    }

    public boolean getIsRobotLineType() {
        return isRobotLineType;
    }

    public void setIsRobotLineType(boolean robotLineType) {
        this.isRobotLineType = robotLineType;
    }

    public boolean getIsTrussLineType() {
        return isTrussLineType;
    }

    public void setIsTrussLineType(boolean trussLineType) {
        this.isTrussLineType = trussLineType;
    }

    public boolean getIsVirtualSteel() {
        return isVirtualSteel;
    }

    public void setIsVirtualSteel(boolean virtualSteel) {
        this.isVirtualSteel = virtualSteel;
    }

    public String getSortingStationNoL1() {
        return sortingStationNoL1;
    }

    public void setSortingStationNoL1(String sortingStationNoL1) {
        this.sortingStationNoL1 = sortingStationNoL1;
    }

    public String getSortingStationNoL2s() {
        return sortingStationNoL2s;
    }

    public void setSortingStationNoL2s(String sortingStationNoL2s) {
        this.sortingStationNoL2s = sortingStationNoL2s;
    }

    public int getCarryAwayStrategy() {
        return carryAwayStrategy;
    }

    public void setCarryAwayStrategy(int carryAwayStrategy) {
        this.carryAwayStrategy = carryAwayStrategy;
    }

    public int getReturnPartInfoType() {
        return returnPartInfoType;
    }

    public void setReturnPartInfoType(int returnPartInfoType) {
        this.returnPartInfoType = returnPartInfoType;
    }

    public boolean getIsSingleTruss() {
        return isSingleTruss;
    }

    public void setIsSingleTruss(boolean singleTruss) {
        this.isSingleTruss = singleTruss;
    }

    public boolean getIsDoubleTruss() {
        return isDoubleTruss;
    }

    public void setIsDoubleTruss(boolean doubleTruss) {
        this.isDoubleTruss = doubleTruss;
    }

    public boolean getIsLeftTruss() {
        return isLeftTruss;
    }

    public void setIsLeftTruss(boolean leftTruss) {
        this.isLeftTruss = leftTruss;
    }

    public boolean getIsMiddleTruss() {
        return isMiddleTruss;
    }

    public void setIsMiddleTruss(boolean middleTruss) {
        this.isMiddleTruss = middleTruss;
    }

    public boolean getIsRightTruss() {
        return isRightTruss;
    }

    public void setIsRightTruss(boolean rightTruss) {
        this.isRightTruss = rightTruss;
    }

    public boolean getIsLRDoubleTruss() {
        return isLRDoubleTruss;
    }

    public void setIsLRDoubleTruss(boolean LRDoubleTruss) {
        this.isLRDoubleTruss = LRDoubleTruss;
    }

    public boolean getIsLMDoubleTruss() {
        return isLMDoubleTruss;
    }

    public void setIsLMDoubleTruss(boolean LMDoubleTruss) {
        this.isLMDoubleTruss = LMDoubleTruss;
    }

    public boolean getIsRMDoubleTruss() {
        return isRMDoubleTruss;
    }

    public void setIsRMDoubleTruss(boolean RMDoubleTruss) {
        this.isRMDoubleTruss = RMDoubleTruss;
    }

    public Integer getIsImmediatePallet() {
        return isImmediatePallet;
    }

    public void setIsImmediatePallet(int isImmediatePallet) {
        this.isImmediatePallet = isImmediatePallet;
    }

    public boolean getHasRealPallets() {
        return hasRealPallets;
    }

    public void setHasRealPallets(boolean hasRealPallets) {
        this.hasRealPallets = hasRealPallets;
    }

    public boolean getHasVirtualPallets() {
        return hasVirtualPallets;
    }

    public void setHasVirtualPallets(boolean hasVirtualPallets) {
        this.hasVirtualPallets = hasVirtualPallets;
    }

    public String getPartSizeTypeNos() {
        return partSizeTypeNos;
    }

    public void setPartSizeTypeNos(String partSizeTypeNos) {
        this.partSizeTypeNos = partSizeTypeNos;
    }

    public String getNextStationNoL2() {
        return nextStationNoL2;
    }

    public void setNextStationNoL2(String nextStationNoL2) {
        this.nextStationNoL2 = nextStationNoL2;
    }

    @Transient
    private Double steelLength; //钢板工位长度 用于工位管理界面中工位坐标原点位置发生变化，重新计算坐标使用
    @Transient
    private Double steelWidth; //钢板工位宽度 用于工位管理界面中工位坐标原点位置发生变化，重新计算坐标使用

    public Double getSteelLength() {
        return steelLength;
    }

    public void setSteelLength(Double steelLength) {
        this.steelLength = steelLength;
    }

    public Double getSteelWidth() {
        return steelWidth;
    }

    public void setSteelWidth(Double steelWidth) {
        this.steelWidth = steelWidth;
    }

    @Transient
    private boolean existPlateCoding; //钢板工位宽度 是否存在分拣前钢板打码工位 可在任一工位获得该属性
    @Transient
    private boolean existPartCoding; //是否存在分拣后工件打码工位 可在任一工位获得该属性

    public boolean getExistPlateCoding() {
        return existPlateCoding;
    }

    public void setExistPlateCoding(boolean existPlateCoding) {
        this.existPlateCoding = existPlateCoding;
    }

    public boolean getExistPartCoding() {
        return existPartCoding;
    }

    public void setExistPartCoding(boolean existPartCoding) {
        this.existPartCoding = existPartCoding;
    }

    public int getFindPalletScope() {
        return findPalletScope;
    }

    public void setFindPalletScope(int findPalletScope) {
        this.findPalletScope = findPalletScope;
    }

    public boolean getIsNormalStackRobot() {
        return isNormalStackRobot;
    }

    public void setIsNormalStackRobot(boolean isNormalStackRobot) {
        this.isNormalStackRobot = isNormalStackRobot;
    }

    public Integer getMinTargetPalletQty() {
        return minTargetPalletQty;
    }

    public void setMinTargetPalletQty(Integer minTargetPalletQty) {
        this.minTargetPalletQty = minTargetPalletQty;
    }

    public Integer getMinIdlePalletQty() {
        return minIdlePalletQty;
    }

    public void setMinIdlePalletQty(Integer minIdlePalletQty) {
        this.minIdlePalletQty = minIdlePalletQty;
    }

    public int getDebugDeviceType() {
        return debugDeviceType;
    }

    public void setDebugDeviceType(int debugDeviceType) {
        this.debugDeviceType = debugDeviceType;
    }

    public int getSkipPartWhenNoPallet() {
        return skipPartWhenNoPallet;
    }

    public void setSkipPartWhenNoPallet(int skipPartWhenNoPallet) {
        this.skipPartWhenNoPallet = skipPartWhenNoPallet;
    }

    /**
     * 是否支持多工件同时抓取同时码放
     * @return
     */
    public boolean supportMultiOnceGrabPut(){
        if(this.getGrabPutTypes().contains(",1,")){
            return true;
        }
        return false;
    }

    /**
     * 是否支持多工件同时抓取多次码放
     * @return
     */
    public boolean supportMultiOnceGrabMultiPut(){
        if(this.getGrabPutTypes().contains(",2,")){
            return true;
        }
        return false;
    }
    /**
     * 是否支持多工件多次抓取多次码放
     * @return
     */
    public boolean supportMultiGrabMultiPut(){
        if(this.getGrabPutTypes().contains(",3,")){
            return true;
        }
        return false;
    }
    private String visionSenderBeanNameConvertWay(String visionSenderBeanName){
        String visionSenderBeanNames = getVisionSenderBeanName();
        if(StringUtils.isNotEmpty(visionSenderBeanNames)){
            visionSenderBeanNames += ",";
        }
        int startLocation = visionSenderBeanNames.indexOf(visionSenderBeanName);
        if(startLocation==-1){
            return null;
        }
        return visionSenderBeanNames.substring(startLocation+visionSenderBeanName.length()+1,visionSenderBeanNames.indexOf(",",startLocation));
    }
    public String getSteelReadyBeanName() {
        return visionSenderBeanNameConvertWay("SteelReady");
    }
    public String getReturnPartBeanName() {
        return visionSenderBeanNameConvertWay("ReturnPart");
    }
    public String getReturnPalletBeanName() {
        return visionSenderBeanNameConvertWay("ReturnPallet");
    }
    public String getReturnCodingContentBeanName() {
        return visionSenderBeanNameConvertWay("ReturnCodingContent");
    }
    public String getFinishSortingBeanName() {
        return visionSenderBeanNameConvertWay("FinishSorting");
    }

    public String getReturnTemplateBeanName() {
        return visionSenderBeanNameConvertWay("ReturnTemplate");
    }

}
