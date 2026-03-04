package com.tjpd.platform.util.excel;

import com.tjpd.platform.exception.BusinessException;
import org.apache.poi.hssf.usermodel.HSSFCell;
import org.apache.poi.hssf.usermodel.HSSFRow;
import org.apache.poi.hssf.usermodel.HSSFSheet;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.xssf.usermodel.XSSFCell;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.*;

/**
 * @author LZ.T
 * @version V1.0
 * @ClassName: ImportExcel
 * @Description: TODO Excel导入
 * @date 2017年6月7日 下午4:52:50
 */
public class ImportExcel {
    private XSSFWorkbook workbook = null;
    private XSSFSheet sheet = null;

    private HSSFWorkbook workbook03 = null;
    private HSSFSheet sheet03 = null;

    private ImportExcel() {
    }

    public XSSFWorkbook getWorkbook() {
        return workbook;
    }

    public XSSFSheet getSheet() {
        return sheet;
    }

    /**
     * 得到execl
     *
     * @param path
     * @return
     */
    public static ImportExcel getExcel(String path) {
        File file = new File(path);
        ImportExcel _this = new ImportExcel();
        try {
            FileInputStream in_file = new FileInputStream(file);
            MultipartFile mFile = new MockMultipartFile(file.getName(), in_file);
            _this.createExcel(mFile, file.getName());
        } catch (Exception e) {
            e.printStackTrace();
        }
        return _this;
    }

    /**
     * 创建excel
     *
     * @param file
     * @return
     */
    public static ImportExcel getExcel(MultipartFile file) {
        ImportExcel _this = new ImportExcel();
        _this.createExcel(file);
        return _this;
    }

    /**
     * 创建excel
     *
     * @param file
     * @return
     */
    private void createExcel(MultipartFile file) {
        if (file == null)
            return;
        String fileName = file.getOriginalFilename();
        String ext = fileName.substring(fileName.lastIndexOf(".") + 1).toUpperCase();
        if (!"XLSX".equals(ext) && !"XLS".equals(ext)) {
            throw new BusinessException("ext", "文件格式不正确");
        }
        try {
            if ("XLSX".equals(ext)) {
                workbook = new XSSFWorkbook(file.getInputStream());
                sheet = workbook.getSheetAt(0);
            } else {
                workbook03 = new HSSFWorkbook(file.getInputStream());
                sheet03 = workbook03.getSheetAt(0);
            }
        } catch (IOException e) {
            e.printStackTrace();
            throw new BusinessException("--", "读取excel错误");
        }
    }

    /**
     * 创建excel
     *
     * @param file
     * @return
     */
    private void createExcel(MultipartFile file, String fileName) {
        if (file == null)
            return;
        String ext = fileName.substring(fileName.lastIndexOf(".") + 1).toUpperCase();
        if (!"XLSX".equals(ext) && !"XLS".equals(ext)) {
            throw new BusinessException("ext", "文件格式不正确");
        }
        try {
            if ("XLSX".equals(ext)) {
                workbook = new XSSFWorkbook(file.getInputStream());
                sheet = workbook.getSheetAt(0);
            } else {
                workbook03 = new HSSFWorkbook(file.getInputStream());
                sheet03 = workbook03.getSheetAt(0);
            }
        } catch (IOException e) {
            e.printStackTrace();
            throw new BusinessException("--", "读取excel错误");
        }
    }

    /**
     * @param @return
     * @return List<Map < String, Object>>
     * @throws
     * @Title: readToListMap
     * @Description: TODO 一List<Map>的方式输出，Map.key 为列的索引 从0开始
     * @author LZ.T
     */
    public List<Map<String, Object>> readToListMap() {
        List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
        if (sheet == null && sheet03 == null)
            return list;
        if (sheet != null) {
            int rowCount = sheet.getLastRowNum();
            Map<String, Object> map;
            XSSFRow row;
            int cellCount = 0;
            XSSFCell cell;
            for (int r = 0; r <= rowCount; r++) {
                map = new HashMap<String, Object>();
                row = sheet.getRow(r);
                if (row != null) {
                    cellCount = row.getLastCellNum();
                    for (int c = 0; c < cellCount; c++) {

                        cell = row.getCell(c);
                      /*  if (r == 4 && c == 14) {
                            System.out.println("" + getCellValue(cell));
                        }*/
                        map.put(String.valueOf(c), getCellValue(cell));
                    }
                    list.add(map);
                }
            }
        }
        if (sheet03 != null) {
            int rowCount = sheet03.getLastRowNum();
            Map<String, Object> map;
            HSSFRow row;
            int cellCount = 0;
            HSSFCell cell;
            for (int r = 0; r <= rowCount; r++) {
                map = new HashMap<String, Object>();
                row = sheet03.getRow(r);
                if (row != null) {
                    cellCount = row.getLastCellNum();
                    for (int c = 0; c < cellCount; c++) {
                        cell = row.getCell(c);
                        map.put(String.valueOf(c), CellValueUtil.getCellValue(cell));
                    }
                    list.add(map);
                }
            }
        }

        return list;
    }

    /**
     * 到达execl中的值
     *
     * @return
     */
    public String readToString() {
        if (sheet == null && sheet03 == null)
            return "";
        StringBuffer content = new StringBuffer("");
        if (sheet != null) {
            int rowCount = sheet.getLastRowNum();
            XSSFRow row;
            int cellCount = 0;
            XSSFCell cell;
            for (int r = 0; r <= rowCount; r++) {
                row = sheet.getRow(r);
                cellCount = row.getLastCellNum();
                for (int c = 0; c < cellCount; c++) {
                    cell = row.getCell(c);
                    content.append(getCellValue(cell));
                }
            }
        } else {
            int rowCount = sheet03.getLastRowNum();
            HSSFRow row;
            int cellCount = 0;
            HSSFCell cell;
            for (int r = 0; r <= rowCount; r++) {
                row = sheet03.getRow(r);
                cellCount = row.getLastCellNum();
                for (int c = 0; c < cellCount; c++) {
                    cell = row.getCell(c);
                    content.append(CellValueUtil.getCellValue(cell));
                }
            }
        }

        return content.toString();
    }

    /**
     * 得到列数据
     *
     * @param cell
     * @return
     */
    @SuppressWarnings("deprecation")
    private Object getCellValue(XSSFCell cell) {
        if (cell == null)
            return null;
        switch (cell.getCellType()) {
            case Cell.CELL_TYPE_BOOLEAN:
                return cell.getBooleanCellValue();
            case Cell.CELL_TYPE_NUMERIC: {
                if (DateUtil.isCellDateFormatted(cell)) {//判断是否是日期
                    double value = cell.getNumericCellValue();
                    Date date = org.apache.poi.ss.usermodel.DateUtil.getJavaDate(value);
                    return date;
                } else {
                    return cell.getNumericCellValue();
                }
//			short format = cell.getCellStyle().getDataFormat();
//            if (format == 14 || format == 31 || format == 57 || format == 58  || (176<=format && format<=178) || (182<=format && format<=196)
//                    || (210<=format && format<=213) || (208==format ) ) { // 日期
//            	 //sdf = new SimpleDateFormat("yyyy-MM-dd");
//            } else if (format == 20 || format == 32 || format==183 || (200<=format && format<=209) ) { // 时间
//            	//sdf = new SimpleDateFormat("HH:mm");
//            }else{
//            	return cell.getNumericCellValue();
//            }
//            double value = cell.getNumericCellValue();
//            Date date = org.apache.poi.ss.usermodel.DateUtil.getJavaDate(value);
//            return date;

            }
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
