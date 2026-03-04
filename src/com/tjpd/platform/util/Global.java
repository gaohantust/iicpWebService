package com.tjpd.platform.util;

/**
 * @author LZ.T
 * @version V1.0
 * @ClassName: Global
 * @Description: TODO 全局常量
 * @date 2017年8月15日 上午10:55:24
 */
public class Global {
    public static final String CUR_USER = "CUR_USER";
    public static final String USER_LOGIN_KEY = "TJPDSOFT";
    public static final String USER_DEF_PASSWORD = "123456";
    //监控中心网址前缀默认值 注意修改是需与前端登录成功后比对的前缀同步修改
    public static final String MONITOR_CENTER_URL_IP = "http://127.0.0.1";
    public static final String MONITOR_CENTER_URL_PORT = "9999";
    //最大整形对应的二进制位数
    public static final int MAX_NUMBER_DIGIT = 63;
    //工位类型
    public static final int stationType_1101 = 1101; //机器人分拣到运动传送带
    public static final int stationType_1102 = 1102; //机器人分拣到托盘
    public static final int stationType_1201 = 1201; //桁架分拣到静止链板线
    public static final int stationType_1202 = 1202; //桁架分拣到运动链板线
    public static final int stationType_1203 = 1203; //桁架分拣到托盘
    public static final int stationType_1301 = 1301; //人工分拣（支持功能：基础引导、PDA完工、拍按钮完工）
    public static final int stationType_2201 = 2201; //人工分拣位（用于PDA区分完工工位）
    public static final int stationType_1401 = 1401; //机器人运动传送带码盘
    public static final int stationType_1501 = 1501; //桁架静止链板线码盘
    public static final int stationType_1502 = 1502; //桁架运动链板线码盘
    public static final int stationType_2101 = 2101; //停靠位
    public static final int stationType_3101 = 3101; // 机器人
    public static final int stationType_3501 = 3501; // 左单桁架
    public static final int stationType_3502 = 3502; // 中单桁架（三根桁架时）
    public static final int stationType_3503 = 3503; // 右单桁架
    public static final int stationType_3504 = 3504; // 左右双桁架（两根桁架时）
    public static final int stationType_3505 = 3505; // 左中双桁架（三根桁架时）
    public static final int stationType_3506 = 3506; // 右中双桁架（三根桁架时）
    public static final int stationType_3301 = 3301; //分拣人员
    public static final int stationType_3401 = 3401; //打码机
    public static final int stationType_1601 = 1601; //分拣前钢板打码
    public static final int stationType_1602 = 1602; //分拣后小件打码
    public static final int stationType_1603 = 1603; //分拣后中大件打码
    public static final int stationType_1701 = 1701; //托盘更换预处理
    public static final int stationType_1801 = 1801; //配盘
    public static final int stationType_1803 = 1803; //合盘
    public static final int stationType_1405 = 1405; //异常件工位
    public static final int stationType_1901 = 1901; //工件边缘打磨
    public static final int stationType_1902 = 1902; //工件上表面打磨
    public static final int stationType_2301 = 2301; //识别钢板位置工位
    //常用redis KEY值
    public static final String redis_hasNewTask = "iicpWeb:trussSortingStation1:hasNewTask";
    public static final String redis_partRequestId = "iicpWeb:part:RequestId:";
    public static final String redis_partPreStackPart = "iicpWeb:part:PreStackPart:";
    public static final String redis_palletPreAllocatePartRealtimesId = "iicpWeb:part:redis_palletPreAllocatePartRealtimesId:";//小件码盘找到实时表工件之后立马存入redis占用
    public static final String pallet_pre_allocate_part_realtimes_out = "pallet_pre_allocate_part_realtimes_out:";
    public static final String redis_alreadySavePart = "iicpWeb:part:alreadySavePart:";//联抬工件是否已经保存过当前工件
    public static final String redis_planPalletPosition = "iicpWeb:planPalletPosition:";//联抬工件是否已经保存过当前工件
    public static final String redis_lock_pallet_pre = "iicpWeb:lock:pre:pallet:"; //视觉的get或者save方法专用的托盘位置锁前缀
    public static final String redis_locks_palletSaveMethod_pre = "saveMethod:"; // 托盘基础信息表保存专用锁前缀
    public static final String redis_locks_palletGetSingleData_pre = "getSingleData:"; // 并发情况下托盘基础信息表获取唯一托盘数据专用锁前缀
    public static final String redis_lock_task_pre = "iicpWeb:lock:task:pre:";
    public static final String redis_lock_casingModel_pre = "iicpWeb:lock:casingModel:pre:";
    public static final String redis_locks = "iicpWeb:locks:"; //供托盘save并发请求时缓存之前所用实时表ID使用
    public static final String redis_params = "iicpWeb:params:";
    public static final String redis_existException = "iicpWeb:trussSortingStation1:existException";
    public static final String redis_existException2 = "iicpWeb:trussSortingStation2:existException";
    public static final String redis_existException3 = "iicpWeb:trussSortingStation3:existException"; //太重302工位因等待303工位 第二次反馈不发送打码内容等信息
    public static final String redis_virtualPalletStep = "iicpWeb:trussSortingStation1:virtualPalletStep";
    public static final String redis_loadedTaskQueue1 = "iicpWeb:synxfj:loadedTaskQueue1";
    public static final String redis_loadedTaskQueue2 = "iicpWeb:synxfj:loadedTaskQueue2";
    public static final String redis_loadedTaskQueue3 = "iicpWeb:synxfj:loadedTaskQueue3";
    public static final String redis_steelPlateCornerResult = "iicpWeb:synxfj:steelPlateCornerResult";
    public static final String redis_asynKeyForSaveGet = "iicpWeb:asynKeyForSaveGet:";
    public static final String redis_PLCChangePallet = "iicpWeb:synxfj:PLCChangePallet";
    public static final String redis_RootSortigSteelPlatesInfo = "iicpWeb:synxfj:rootSortigSteelPlatesInfo";
    public static final String redis_changePalletByPart = "iicpWeb:changePalletByPart:";
    public static final String redis_inflectionLogFlag_cloudStations = "iicpWeb:inflectionLogFlag:cloudStations"; //为查询工位接口添加拐点日志标记

    public static final String redis_pullAwayPallet = "iicpWeb:pullAwayPallet:";
    //已插入托盘待更换表的托盘位置号
    public static final String redis_takeAwayPalletPositionId = "iicpWeb:takeAwayPalletPositionId:";


    public static final String adsAddressPre = "."; // .代表读写twincat_configration中的数据
    //重发视觉报文的路径
    public static final String ACTION_RESEND_URL_VISION = "/sendVisionFiles.do";
    //重发PLC的路径
    public static final String ACTION_RESEND_URL_PLC = "/resendSendPlc/{plcType}.do";
    //测试日志存放目录
    public static final String LOG_DIR = "D://website//iicpService//logs//";

    //配盘合盘项目“托盘可就绪角度集合”
    public static final int[] angleArray = {0,90,180,270};

    //配盘合盘项目“允许的误差范围”（5毫米）
    public final static double allowVisionOffset= 5.0;

    //打磨工位对应发送报文内容和路径
    public final static String redis_polishPolishMessage= "iicpWeb:polish:polishMessage:";

    //打磨工位编号
    public final static String redis_polishPolisherNo= "iicpWeb:polish:polisherNo:";

    //当前厚度
    public final static String redis_polishThicknessPolisherNo= "iicpWeb:polish:thickness:polisherNo:";

    //标识给中控发送心跳信号是否超时
    public final static String redis_systemMoniterCcsHeartBeatOK= "iicpWeb:systemMoniter:ccsHeartBeatOK";

    //多工件多次抓取多次码放-最小工件摞数量
    public final static int MIN_PART_PILE_QTY = 4;

    public final static String redis_grabType2Lock= "iicpWeb:getPartSecondLayerStation:";

//    public final static String redis_stationPallet= "iicpWeb:jointGrab:";
public final static String redis_stationPallet= "iicpWeb:";


    public static int stationType_2302 = 2302;
}
