angular.module('app')
    .controller('partCategoryCtrl', ['$rootScope', '$scope', 'commonService', '$timeout', '$stateParams', '$rootScope', '$compile', '$state', function ($rootScope, $scope, commonService, $timeout, $stateParams, $rootScope, $compile, $state) {
        var store = window.sessionStorage;
        $scope.standardPart ={}
        $scope.iicp_url = store.getItem("monitor_center_url");
        $scope.getPermissionsBoolean = true;
        //获取“是否拥有打码模块的访问权限
        $scope.getPermissions = function () {
            var url = "/stations/getPermissions.do";
            commonService.post(url).success(function (data, status, headers, config) {
                $scope.getPermissionsBoolean = data;
            });
        };
        $scope.getPermissions();

        $scope.query = function () {
            var url = "partCategories/query.do";
            var condition = angular.copy($scope.queryCondition);
            if (!condition.filters) {
                condition.filters = [];
            }
            commonService.post(url, condition).success(function (data, status, headers, config) {
                $scope.pages = data;
            });
        };
        $scope.query();

        $scope.optId = [];
        $scope.isSel = function (data) {
            return commonService.isInArray($scope.optId, data.id);
        };
        $scope.addSel = function (data) {
            var isIn = commonService.isInArray($scope.optId, data.id);
            if (isIn) {
                commonService.removeArrayelement($scope.optId, data.id);
            } else {
                $scope.optId.push(data.id);
            }
        };
        $scope.selAll = function () {
            if ($scope.isSelAll()) {
                $scope.optId = [];
            } else {
                $scope.optId = [];
                for (var i = 0; i < $scope.pages.rows.length; i++) {
                    $scope.optId.push($scope.pages.rows[i].id);
                }
            }
        };

        $scope.isSelAll = function () {
            if ($scope.pages && $scope.pages.rows.length > 0) {
                return $scope.pages.rows.length == $scope.optId.length;
            }
            return false;
        };

        $scope.delete = function (data) {
            var url = "partCategories/delete.do";
            commonService.showConMes("确定要删除当前工件分类吗？", function () {
                commonService.post(url, data.id).success(function (data, status, headers, config) {
                    commonService.showMes("删除成功。");
                    $scope.query();
                });
            });
        }

        $scope.batchDelete = function () {
            if ($scope.optId.length == 0) {
                commonService.showErrorMes("请选择要删除的工件分类。");
                return;
            }
            var checks = [];
            for (let i = 0; i < $scope.optId.length; i++) {
                if($scope.optId[i].indexOf("$$")==-1){
                    checks.push($scope.optId[i]);
                }
            }
            var url = "partCategories/delete.do";
            commonService.showConMes("确定要删除当前选中工件分类吗？", function () {
                commonService.post(url, checks.join(",")).success(function (data, status, headers, config) {
                    $scope.optId = [];
                    commonService.showMes("删除成功。");
                    $scope.query();
                });
            });
        }



        $scope.formatPostureBaseline = function(value) {
            if (value === null || value === undefined || value === '') return '';

            var intValue;

            // 处理不同情况的数据类型
            if (typeof value === 'string') {
                // 如果是字符串，可能是十六进制或十进制
                if (value.startsWith('0x')) {
                    // 十六进制格式：0x...
                    intValue = parseInt(value, 16);
                } else if (/^[0-9]+$/.test(value)) {
                    // 纯数字字符串：十进制
                    intValue = parseInt(value, 10);
                } else if (/^[0-9A-Fa-f]+$/.test(value)) {
                    // 十六进制字符串（不带0x）
                    intValue = parseInt(value, 16);
                } else {
                    return value; // 返回原始值
                }
            } else if (typeof value === 'number') {
                // 如果是数字，直接使用
                intValue = value;
            } else {
                return String(value);
            }

            if (isNaN(intValue)) return String(value);

            // 定义选项映射
            var postureOptions = [
                { value: 0x00000001, label: '正反面相同' },
                { value: 0x00000002, label: '俯视投影' },
                { value: 0x00000004, label: '仰视投影' },
                { value: 0x00000008, label: '左视投影' },
                { value: 0x00000010, label: '右视投影' },
                { value: 0x00000020, label: '前视投影' },
                { value: 0x00000040, label: '后视投影' },
                { value: 0x00000100, label: '弯头朝前' },
                { value: 0x00000200, label: '弯头朝后' },
                { value: 0x00000400, label: '坡口面朝上' },
                { value: 0x00000800, label: '坡口面朝下' },
                { value: 0x00001000, label: '单圆孔在左' },
                { value: 0x00002000, label: '单圆孔在右' }
            ];

            var selectedLabels = [];

            // 遍历所有选项，检查哪些被选中
            for (var i = 0; i < postureOptions.length; i++) {
                var option = postureOptions[i];
                if ((intValue & option.value) === option.value) {
                    selectedLabels.push(option.label);
                }
            }

            // 返回连接后的字符串
            return selectedLabels.join('、');
        };

        //新增
        $scope.add = function () {
            var url = 'app/drawing/partCategory/edit.html';
            var style = "width:60%;";
            commonService.open(url, '', 'partCategorySaveCtrl', style, $scope.query);
        };
        $scope.view = function (data) {
            var url = 'app/drawing/partCategory/edit.html';
            var style = "width:60%;";
            var viewData = angular.copy(data); // 复制数据，不修改原始数据
            viewData.isEdit = false;
            commonService.open(url, viewData, 'partCategorySaveCtrl', style, $scope.query);
        };
        //修改
        $scope.edit = function (data) {
            var url = 'app/drawing/partCategory/edit.html';
            var style = "width:60%;";
            var editData = angular.copy(data);
            editData.isEdit = true;
            commonService.open(url, editData, 'partCategorySaveCtrl', style, $scope.query);
        };

    }]).controller('partCategorySaveCtrl', ['$scope', 'commonService', '$modalInstance', 'data', function ($scope, commonService, $modalInstance, data) {
    $scope.title = data && data.id ? "查看工件分类" : "新增工件分类";
    $scope.partCategory = data;
    $scope.isViewMode = data && data.id && !data.isEdit;
    $scope.isEditMode = data && data.isEdit;
    if (data && data.isEdit) {
        $scope.title = "修改工件分类";
        $scope.isViewMode = false;
        $scope.isEditMode = true;
    }

    $scope.verifyId = function (id){
        if (id == undefined||id==''){
            return false;
        }
        if ($scope.isEditMode) {
            return false;
        }
        var url = "partCategories/verifyId.do";
        commonService.post(url, id).success(function (data, status, headers, config) {
            if (data.id!=null){
                // commonService.showErrorMes("该工件分类编号已存在，请重新输入！");
                return true;
            }
        });
    };
    // 在控制器中定义选项映射
    $scope.postureOptions = [
        { id: 1, label: '正反面相同', value: 0x00000001, isSpecial: true },
        { id: 2, label: '俯视投影', value: 0x00000002, isSpecial: true },
        { id: 3, label: '仰视投影', value: 0x00000004, isSpecial: true },
        { id: 4, label: '左视投影', value: 0x00000008, isSpecial: true },
        { id: 5, label: '右视投影', value: 0x00000010, isSpecial: true },
        { id: 6, label: '前视投影', value: 0x00000020, isSpecial: true },
        { id: 7, label: '后视投影', value: 0x00000040, isSpecial: true },
        { id: 8, label: '弯头朝前', value: 0x00000100, isSpecial: true },
        { id: 9, label: '弯头朝后', value: 0x00000200, isSpecial: true },
        { id: 10, label: '坡口面朝上', value: 0x00000400, isSpecial: true },
        { id: 11, label: '坡口面朝下', value: 0x00000800, isSpecial: true },
        { id: 12, label: '单圆孔在左', value: 0x00001000, isSpecial: false },
        { id: 13, label: '单圆孔在右', value: 0x00002000, isSpecial: false }
    ];
    // 初始化选择状态对象 - 与模板中使用的属性名保持一致
    $scope.postureSelections = {
        option1: false,
        option2: false,
        option3: false,
        option4: false,
        option5: false,
        option6: false,
        option7: false,
        option8: false,
        option9: false,
        option10: false,
        option11: false,
        option12: false,
        option13: false
    };

    // 判断选项是否应该被禁用
    $scope.isPostureOptionDisabled = function(optionId) {
        // 获取当前选中的特殊选项（1-11）
        var selectedSpecialOption = null;
        for (var i = 1; i <= 11; i++) {
            if ($scope.postureSelections['option' + i]) {
                selectedSpecialOption = i;
                break; // 特殊选项只能选一个
            }
        }

        // 获取当前选中的单圆孔选项（12-13）
        var selectedHoleOption = null;
        if ($scope.postureSelections.option12) selectedHoleOption = 12;
        if ($scope.postureSelections.option13) selectedHoleOption = 13;

        // 处理特殊选项（1-11）
        if (optionId >= 1 && optionId <= 11) {
            // 如果当前已经有选中的特殊选项，且不是当前选项本身，则禁用
            if (selectedSpecialOption && selectedSpecialOption !== optionId) {
                return true;
            }
            return false; // 如果没有选中的特殊选项，或者就是当前选中的选项，不禁用
        }

        // 处理单圆孔选项（12-13）
        if (optionId === 12 || optionId === 13) {
            // 如果当前已经有选中的单圆孔选项，且不是当前选项本身，则禁用
            if (selectedHoleOption && selectedHoleOption !== optionId) {
                return true;
            }
            return false; // 如果没有选中的单圆孔选项，或者就是当前选中的选项，不禁用
        }

        return false; // 默认不禁用
    };
    // 更新选择逻辑
    $scope.updatePostureSelection = function() {
        // 重新计算16进制值
        $scope.calculatePostureValue();

        // 特殊选项组（1-11）互斥逻辑
        // 获取当前选中的特殊选项
        var selectedSpecialOption = null;
        for (var i = 1; i <= 11; i++) {
            if ($scope.postureSelections['option' + i]) {
                selectedSpecialOption = i;
                break;
            }
        }

        // 单圆孔选项组（12-13）互斥逻辑
        var holeLeftSelected = $scope.postureSelections.option12;
        var holeRightSelected = $scope.postureSelections.option13;

        // 如果同时选择了两个单圆孔选项，只保留一个
        if (holeLeftSelected && holeRightSelected) {
            // 可以根据需求调整，这里保留最后选择的
            // 简单起见，这里取消右边的选择
            $scope.postureSelections.option13 = false;
        }
    };

    // 计算16进制值
    $scope.calculatePostureValue = function() {
        var value = 0;

        // 根据选择状态计算值
        for (var i = 0; i < $scope.postureOptions.length; i++) {
            var option = $scope.postureOptions[i];
            if ($scope.postureSelections['option' + option.id]) {
                value += option.value;
            }
        }

        // 关键修改：保存为十进制数值，因为数据库期望十进制
        $scope.partCategory.pose_baseline = value;
        // 如果需要显示，可以额外保存一个十六进制格式的字符串
        $scope.partCategory.pose_baselineHex = '0x' + value.toString(16).toUpperCase().padStart(8, '0');
    };

    $scope.save=function(){
        // 计算最终值
        $scope.calculatePostureValue();
        if ($scope.partCategory.id == undefined||$scope.partCategory.id==''){
            commonService.showErrorMes("该工件分类编号不能为空！");
            return false;
        }
        var url = "partCategories/verifyId.do";
        commonService.post(url, $scope.partCategory.id).success(function (data, status, headers, config) {
            if (data.id!=null && !$scope.isEditMode){
                commonService.showErrorMes("该工件分类编号已存在，请重新输入！");
            }else{
                if ($scope.partCategory.pose_baseline==0){
                    commonService.showErrorMes("工件姿态基准不能为空！");
                    return;
                }
                if ($scope.partCategory.mirror_type === '' || $scope.partCategory.mirror_type === undefined) {
                    // 现在 0 不会进入这个判断
                    commonService.showErrorMes("镜像工件类型不能为空！");
                    return;
                }
                var obj = $scope.partCategory;
                var url = "partCategories/save.do";
                commonService.post(url, obj).success(function (data, status, headers, config) {
                    if (data) {
                        commonService.showMes("保存成功");
                        $scope.cancel();
                    } else {
                        commonService.showErrorMes("保存失败");
                    }
                });
            }
        });
    }
    // 从数据库加载数据时，将16进制值解析恢复复选框状态
    $scope.loadPostureFromValue = function(value) {
        if (value === null || value === undefined || value === '') return;

        var intValue;

        // 处理不同格式的输入值
        if (typeof value === 'string') {
            if (value.startsWith('0x')) {
                // 十六进制格式：0x...
                intValue = parseInt(value, 16);
            } else if (/^[0-9]+$/.test(value)) {
                // 纯数字字符串：十进制（数据库返回的格式）
                intValue = parseInt(value, 10);
            } else if (/^[0-9A-Fa-f]+$/.test(value)) {
                // 十六进制字符串（不带0x）
                intValue = parseInt(value, 16);
            } else {
                console.error('无法解析的pose_baseline值:', value);
                return;
            }
        } else if (typeof value === 'number') {
            // 直接是数字
            intValue = value;
        } else {
            console.error('不支持的pose_baseline类型:', typeof value, value);
            return;
        }

        if (isNaN(intValue)) {
            console.error('pose_baseline解析为NaN:', value);
            return;
        }

        // 重置所有选择
        for (var key in $scope.postureSelections) {
            $scope.postureSelections[key] = false;
        }

        // 根据值设置选中状态
        for (var i = 0; i < $scope.postureOptions.length; i++) {
            var option = $scope.postureOptions[i];
            if ((intValue & option.value) === option.value) {
                $scope.postureSelections['option' + option.id] = true;
            }
        }

        // 重新计算显示值（保持十进制或十六进制一致性）
        $scope.calculatePostureValue();
    };

    // 如果有传入的数据（编辑模式），加载数据
    if (data && data.pose_baseline) {
        $scope.loadPostureFromValue(data.pose_baseline);
    }

    //关闭
    $scope.cancel = function () {
        $modalInstance.close('');
    };

}]);

