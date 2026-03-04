package com.tjpd.platform.util.excel;

import com.tjpd.platform.exception.BusinessException;
import com.tjpd.platform.util.StringUtils;
import org.apache.poi.ss.usermodel.Cell;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Map;

/**
 * 用于获取Excel单元格的各类型值
 *
 * @author PanFei
 * @description
 * @date 2019年8月26日
 */
public class CellValueUtil {
    /**
     * 获取Double类型的数值
     */
    public static Double getDouble(Map<String, Object> map, int index) {
        Object object = map.get("" + index);
        if (object == null) {
            return Double.valueOf("-1");
        } else {
            object = object.toString().trim();
            if (StringUtils.isEmpty(object.toString())) {
                return Double.valueOf("-1");
            }
        }
        try {
            // 数据中带L的，类似26L 按照一半13算，导入时折半处理
            String val_str = object.toString().toUpperCase();
            if (val_str.indexOf("L") > 0) {
                val_str = val_str.replace("L", "");
                return Double.valueOf(val_str) / 2;
            } else if (val_str.indexOf("°") > 0) {
                val_str = val_str.replace("°", "");
                return Double.valueOf(val_str);
            }
            return Double.valueOf(val_str);
        } catch (Exception e) {
            throw new BusinessException("parse_double", "第" + (index + 1) + "列数值不正确");
        }
    }

    /**
     * 获取Double类型的数值，如果为空则等于-1
     */
    public static Double getNoNullDouble(Object object) {
        try {
            // 数据中带L的，类似26L 按照一半13算，导入时折半处理
            String val_str = object.toString().toUpperCase();
            if (val_str.indexOf("L") > 0) {
                val_str = val_str.replace("L", "");
                return Double.valueOf(val_str) / 2;
            }
            return Double.valueOf(object.toString());
        } catch (Exception e) {
            return (double) -1;
        }
    }

    /**
     * 获取Integer类型的数值
     */
    public static Integer getInteger(Object object) {
        try {
            return Integer.valueOf(object.toString());
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 获取Integer类型的数值，如果为空则等于-1
     */
    public static Integer getNoNullInteger(Object object) {
        try {
            return Integer.valueOf(object.toString());
        } catch (Exception e) {
            return -1;
        }
    }

    /**
     * 获取String类型的数值
     */
    public static String getString(Object object) {
        try {
            return object.toString().trim();
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 获取Date类型的数据
     * YMD 数据格式为 yyyy-MM-dd，默认 yyyy-MM-dd HH:mm:ss
     */
    public static Date getDate(Object... object) {
        try {
            SimpleDateFormat sdf = null;
            if ("YMD".equals(object[1])) {
                sdf = new SimpleDateFormat("yyyy-MM-dd");
            } else {
                sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            }
            if (object[0] instanceof Date) {//判断是否是日期
                return new Date(object[0].toString());
            } else {
                return sdf.parse(object[0].toString());
            }
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 用于导入字符串长度检查
     *
     * @param object
     * @param col_name
     * @param max_length
     * @return
     * @author hexj
     * @date 2019年11月6日
     */
    public static String checkStringLength(Object object, String col_name, int max_length) {
        String str = getString(object);
        if (str != null && max_length > 0 && str.toString().length() > max_length) {
            throw new BusinessException("parse_double", col_name + "列的数据过长，不能超过" + max_length + "字");
        }
        return str;
    }

    /**
     * 得到行数据
     *
     * @param cell
     * @return
     */
    @SuppressWarnings("deprecation")
    public static Object getCellValue(Cell cell) {
        if (cell == null)
            return null;
        switch (cell.getCellType()) {
            case Cell.CELL_TYPE_BOOLEAN:
                return cell.getBooleanCellValue();
            case Cell.CELL_TYPE_NUMERIC:
                NumberFormat numberFormat = NumberFormat.getInstance();
                return numberFormat.format(cell.getNumericCellValue());
            case Cell.CELL_TYPE_STRING:
                return cell.getStringCellValue();
            case Cell.CELL_TYPE_BLANK:
                return null;
            case Cell.CELL_TYPE_ERROR:
                return cell.getErrorCellValue();
            // CELL_TYPE_FORMULA will never occur
            case Cell.CELL_TYPE_FORMULA:
                return cell.getCellFormula();
        }
        return null;

    }
}
