angular.module('app')
    .controller('partSizeTypeCtrl', ['$scope', 'commonService','$timeout', '$compile',function ($scope, commonService, $timeout,$compile) {
        //获取“是否拥有打码模块的访问权限
        $scope.getPermissions = function () {
            var url = "/stations/getPermissions.do";
            commonService.post(url).success(function (data, status, headers, config) {
                $scope.getPermissionsBoolean = data;
                $scope.query();
            });
        };
       // 以下改为从初始化时调用
       // $scope.getPermissions();
        $scope.size_type_status = 1;
        $scope.getOptions = function () {
            return {
                fixedHeader: true,  //是否固定表格头部，如果启用当页面滚动到下方导致表头不可见时重新定位表头到页面顶部保持可见。固定头部是相对页面 <body> 元素，如果数据表格已经在一个已被固定的元素中，此功能可能无法生效。
                checkable: false,   //是否启用行选中状态维护，启用后将在列首显示多选按钮
                storage: false, //true (默认)是否启用本地存储来增强用户体验。启用该选项之后，表格排序状态及选中的行在用户刷新页面之后仍然会还原为之前的状态。
                fixedLeftWidth: '18%',  //数字或者表示百分比的字符串，默认值为"30%"  左侧固定的所有列的宽度，可以指定为百分比
                fixedRightWidth: '17%', //数字或者表示百分比的字符串，默认值为"30%"  右侧固定的所有列的宽度，可以指定为百分比
                minColWidth: '30',  //数字，默认为20 列的最小宽度
                minFixedLeftWidth: '100',   //数字，默认为200    左侧所有固定列的最小宽度
                minFixedRightWidth: '100',  //数字，默认为200    右侧所有固定列的最小宽度
                minFlexAreaWidth: '100' //数字，默认为200    中间可变区域最小宽度
            }
        }

        var is_first_flag = true;
        $scope.query = function () {
            //var condition = $scope.queryCondition;
            var condition = angular.copy($scope.queryCondition);
            var url = "partSizeType/query.do";
            commonService.post(url, condition).success(function (data, status, headers, config) {
                $scope.partSizes = data;
                $timeout(function () {
                    //是否第一次创建表格
                    if (is_first_flag) {
                        $('table.datatable').datatable($scope.getOptions());
                        is_first_flag = false;
                    } else {
                        $('table.datatable').datatable('load');
                    }
                    //是否显示滚动条
                    if ($scope.partSizes.length == 0) {
                        $('.datatable>.scroll-wrapper').css('display', 'none');
                    }
                    //编译按钮,否则删除按钮失效
                    $compile($('.controllbtn'))($scope);
                }, 50, true);
            });
        };

        //新增
        $scope.edit = function (id) {
            var url = 'app/setting/partSizeType/edit.html';
            var style = "width:80%;";
            commonService.open(url, id, 'partSizeEditCtrl', style, $scope.query);
        };
        //启用
        $scope.enable = function (id, size_type_no) {
            commonService.showConMes("确定启用该工件尺寸类型吗？", function () {
                var url01 = "partSizeType/findByPartSizeTypeNo.do";
                commonService.post(url01, size_type_no).success(function (data, status, headers, config) {
                    // if (data > 0) {
                    //     commonService.showErrorMes("启用中的尺寸编号只能有一个，请先禁用已启用的工件尺寸类型");
                    //     return;
                    // } else {
                    // }
                    var url = "partSizeType/enable.do";
                    commonService.post(url, id).success(function (data, status, headers, config) {
                        $scope.query();
                        commonService.showMes("该工件尺寸类型已启用。");
                    });
                });
            })
        };
        //禁用
        $scope.disable = function (id) {
            commonService.showConMes("确定禁用该工件尺寸类型吗？", function () {
                var url01 = "partSizeType/findAllEnable.do";
             /*   commonService.post(url01, id).success(function (data, status, headers, config) {
                    if (data == 0) {
                        commonService.showErrorMes("不能继续操作，工件尺寸类型配置表中至少维护一条已启用的参数");
                        return;
                    } else {*/
                        var url = "partSizeType/disable.do";
                        commonService.post(url, id).success(function (data, status, headers, config) {
                            $scope.query();
                            commonService.showMes("该工件尺寸类型已禁用。");
                        });
                    /*}
                });*/
            })
        };

        //删除
        $scope.remove = function (id, size_type_no) {
            var mapInfo = {
                'size_type_no': size_type_no,
                'size_type_id': id,
            }
            commonService.showConMes("确定删除该工件尺寸类型吗？", function () {
                    var url01 = "partSizeType/findAllEnable.do";
                    commonService.post(url01,id).success(function (data, status, headers, config) {
                      /*  if (data == 0) {
                            commonService.showErrorMes("不能继续操作，工件尺寸类型配置表中至少维护一条已启用的参数");
                            return;
                        } else {*/
                            var url = "partSizeType/deleteData.do";
                            commonService.post(url, mapInfo).success(function (data, status, headers, config) {
                                $scope.query();
                                commonService.showMes("删除成功！");
                            });
                        /*}*/
                    });
            })
        };

       // 以下改为从$scope.getPermissions()验证授权之后再调用
       // $scope.query();

    }]).controller('partSizeEditCtrl', ['$scope', 'commonService', '$modalInstance', 'data', function ($scope, commonService, $modalInstance, data) {
    $scope.title = "新增工件尺寸类型";
    $scope.code_qty = 0;
    $scope.coding_form = 1;
    //新增
    $scope.save = function () {
        //启用状态的尺寸类型编号不能重复
        var url02 = "partSizeType/findByPartSizeTypeNo.do";
        commonService.post(url02, $scope.sizeTypeNo).success(function (data, status, headers, config) {
            // if (data > 0) {
            //     commonService.showErrorMes("存在已启用的该尺寸类型编号的工件尺寸类型！");
            //     return;
            // } else {
            // }
            var url = "partSizeType/insertPartSizeType.do";
            if (parseFloat($scope.minLength) >= parseFloat($scope.maxLength)) {
                commonService.showErrorMes("输入的最小长度应小于最大长度。");
                return;
            }
            if (parseFloat($scope.minWidth) >= parseFloat($scope.maxWidth)) {
                commonService.showErrorMes("输入的最小宽度应小于最大宽度。");
                return;
            }
            if (parseFloat($scope.minWeight) >= parseFloat($scope.maxWeight)) {
                commonService.showErrorMes("输入的最小重量应小于最大重量。");
                return;
            }
            if (parseFloat($scope.minThickness) >= parseFloat($scope.maxThickness)) {
                commonService.showErrorMes("输入的最小厚度应小于最大厚度。");
                return;
            }
            /*    if (parseFloat($scope.screwMinLength) >= parseFloat($scope.screwMaxLength)) {
                    commonService.showErrorMes("输入的丝杠最小拉伸长度应小于丝杠最大拉伸长度。");
                    return;
                }*/
            if ($scope.minLength === undefined) {
                $scope.minLength = 0;
            }
            if ($scope.maxLength === undefined) {
                $scope.maxLength = 0;
            }
            if ($scope.minWidth === undefined) {
                $scope.minWidth = 0;
            }
            if ($scope.maxWidth === undefined) {
                $scope.maxWidth = 0;
            }
            if ($scope.minWeight === undefined) {
                $scope.minWeight = 0;
            }
            if ($scope.maxWeight === undefined) {
                $scope.maxWeight = 0;
            }
            if ($scope.minThickness === undefined) {
                $scope.minThickness = 0;
            }
            if ($scope.maxThickness === undefined) {
                $scope.maxThickness = 0;
            }
            var dataT = {
                'sizeTypeNo': $scope.sizeTypeNo,
                /*    'processRoute': $scope.processRoute,*/
                'sizeTypeName': $scope.sizeTypeName,
                'minLength': $scope.minLength,
                'maxLength': $scope.maxLength,
                'minWidth': $scope.minWidth,
                'maxWidth': $scope.maxWidth,
                'minWeight': $scope.minWeight,
                'maxWeight': $scope.maxWeight,
                'minThickness': $scope.minWeight,
                'maxThickness': $scope.maxWeight,
                'status': 1,
                'featureNum': $scope.featureNum,
                /* 'screwMinLength': $scope.screwMinLength === undefined ? 0 : $scope.screwMinLength,
                 'screwMaxLength': $scope.screwMaxLength === undefined ? 0 : $scope.screwMaxLength,*/
                'codeLength': $scope.codeLength === undefined ? 0 : $scope.codeLength,
                'codeLengthMiddle': $scope.codeLengthMiddle === undefined ? 0 : $scope.codeLengthMiddle,
                'codeLengthSmall': $scope.codeLengthSmall === undefined ? 0 : $scope.codeLengthSmall,
                'codeWidth': $scope.codeWidth === undefined ? 0 : $scope.codeWidth,
                'codeWidthMiddle': $scope.codeWidthMiddle === undefined ? 0 : $scope.codeWidthMiddle,
                'codeWidthSmall': $scope.codeWidthSmall === undefined ? 0 : $scope.codeWidthSmall,

                'plainLength': $scope.plainLength === undefined ? 0 : $scope.plainLength,
                'plainLengthMiddle': $scope.plainLengthMiddle === undefined ? 0 : $scope.plainLengthMiddle,
                'plainLengthSmall': $scope.plainLengthSmall === undefined ? 0 : $scope.plainLengthSmall,
                'plainWidth': $scope.plainWidth === undefined ? 0 : $scope.plainWidth,
                'plainWidthMiddle': $scope.plainWidthMiddle === undefined ? 0 : $scope.plainWidthMiddle,
                'plainWidthSmall': $scope.plainWidthSmall === undefined ? 0 : $scope.plainWidthSmall,
                'forecastSortingTime': $scope.forecastSortingTime === undefined ? 0 : $scope.forecastSortingTime,
                'code_qty': $scope.code_qty,
                'coding_form': $scope.coding_form
            }
            commonService.post(url, dataT).success(function (data, status, headers, config) {
                $modalInstance.close(data);
                commonService.showMes("添加成功", function () {
                    $modalInstance.close('');
                });
            });
        });
    };

    //关闭
    $scope.cancel = function () {
        $modalInstance.close('');
    };

}]);
