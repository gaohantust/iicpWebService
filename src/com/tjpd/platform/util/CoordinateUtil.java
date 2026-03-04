package com.tjpd.platform.util;

public class CoordinateUtil {

    /**
     * * 获取x点的坐标
     *
     * @param pointX 待转换点的X坐标
     * @param type   钢板坐标原点位置，0左上角、1左下角、2右上角、3右下角、4中心点，默认0左上角
     * @param width  钢板的长
     * @return
     * xt eeq
     */
    public static Double getXCoordinate(String pointX, Integer type, Double width) {
        if (StringUtils.isEmpty(pointX)) {
            pointX = "0";
        }
        Double pointXDouble = Double.parseDouble(pointX);
//        switch (type) {
//            case 0://0钢板左上角
//                return pointXDouble;
//            case 1://1钢板左下角
//                return pointXDouble;
//            case 2://2钢板中心
//                return pointXDouble - (0.5 * width);
//            case 3://3钢板右上
//                return width - pointXDouble;
//            case 4://4钢板右下
//                return width - pointXDouble;
//            default:
//                return 0.0;
//        }
        switch (type) {
        case 0://0钢板左上角
            return pointXDouble;
        case 1://1钢板左下角
            return pointXDouble;
        case 2://2钢板右上
        	return width - pointXDouble;
        case 3://3钢板右下
        	return width - pointXDouble;
        case 4://4钢板中心
        	return pointXDouble - (0.5 * width);
        case 5://钢板左侧中心点
            return pointXDouble;
        case 6://钢板右侧中心点
            return width-pointXDouble;
        default:
            return 0.0;
    }
       
    }

    public static Double getXCoordinate(Double pointX, Integer type, Double width) {
        Double pointXDouble = pointX;
        switch (type) {
            case 0://0钢板左上角
                return pointXDouble;
            case 1://1钢板左下角
                return pointXDouble;
            case 2://2钢板中心
                return pointXDouble - (0.5 * width);
            case 3://3钢板右上
                return width - pointXDouble;
            case 4://4钢板右下
                return width - pointXDouble;
            default:
                return 0.0;
        }
    }

    /**
     * * 获取y点的坐标
     *
     * @param pointY 待转换点的X坐标
     * @param type   钢板坐标原点位置，0左上角、1左下角、2右上角、3右下角、4中心点，默认0左上角
     * @param length 钢板的长
     * @return
     * xt eeq
     */
    public static Double getYCoordinate(String pointY, Integer type, Double height) {
        if (StringUtils.isEmpty(pointY)) {
            pointY = "0";
        }
        Double pointYDouble = Double.parseDouble(pointY);
//        switch (type) {
//            case 0://0钢板左上角
//                return pointYDouble;
//            case 1://1钢板左下角  y轴向上为正
//                return height - pointYDouble;
//            case 2://2钢板中心
//                return pointYDouble - (0.5 * height);
//            case 3://3钢板右上
//                return pointYDouble;
//            case 4://4钢板右下
//                return height - pointYDouble;
//            default:
//                return 0.0;
//        }
        switch (type) {
	        case 0://0钢板左上角
	            return pointYDouble;
	        case 1://1钢板左下角  y轴向上为正
	            return height - pointYDouble;
	        case 2://2钢板右上
	        	return pointYDouble;
	        case 3://3钢板右下
	        	return height - pointYDouble;
	        case 4://4钢板中心
	        	return pointYDouble - (0.5 * height);
            case 5://钢板右侧中心点
                return pointYDouble - (0.5 * height);
            case 6://钢板左侧中心点
                return pointYDouble - (0.5 * height);
	        default:
	            return 0.0;
        }
    }

    /**
     * * 获取y点的坐标
     *
     * @param pointY 待转换点的X坐标
     * @param type   0钢板左上角，1钢板左下角，2钢板中心，3钢板右上角、4钢板右下角 配置到参数表
     * @param length 钢板的长
     * @return
     */
    public static Double getYCoordinate(Double pointY, Integer type, Double height) {
        Double pointYDouble = pointY;
        switch (type) {
            case 0://0钢板左上角
                return pointYDouble;
            case 1://1钢板左下角  y轴向上为正
                return height - pointYDouble;
            case 2://2钢板中心
                return pointYDouble - (0.5 * height);
            case 3://3钢板右上
                return pointYDouble;
            case 4://4钢板右下
                return height - pointYDouble;
            default:
                return 0.0;
        }
    }

}
