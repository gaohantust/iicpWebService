angular.module('app')
    .controller('palletTypeCtrl', ['$scope', 'commonService', '$timeout', '$stateParams', '$rootScope', '$compile', function ($scope, commonService, $timeout, $stateParams, $rootScope, $compile) {
        $scope.query = function () {
            var url = "palletType/loadData.do";
            var condition = angular.copy($scope.queryCondition);
            commonService.post(url, condition).success(function (data, status, headers, config) {
                $scope.pages = data;
            });
        };
        $scope.query();

        //新增
        $scope.add = function () {
            var url = 'app/setting/palletType/save.html';
            commonService.open(url, '', 'palletTypeSaveCtrl', 'md', $scope.query);
        }
        //修改
        $scope.edit = function (id,type) {//type 1查看 2修改
            //修改前查询该托盘类型是否被使用
            var url = "palletType/findStatus.do";
            commonService.post(url, id).success(function (data, status, headers, config) {
                if (type === 2){
                    if (data !== undefined && data.length > 0) {
                        commonService.showErrorMes("该托盘类型对应的托盘状态（或者父托盘状态）配置为已启用或者已预码放过工件，不能进行修改操作。");
                        //屏蔽回车事件
                        document.onkeydown = function (e) {
                            var ev = (typeof event != 'undefined') ? window.event : e;
                            if (ev.keyCode == 13) {
                                return false;
                            }
                        }
                        return;
                    } else {
                        url = 'app/setting/palletType/edit.html';
                        var params ={
                            id: id,
                            type:type
                        }
                        commonService.open(url, params, 'palletTypeEditCtrl', 'md', $scope.query);
                    }
                }else if (type === 1){
                    url = 'app/setting/palletType/edit.html';
                    var params ={
                        id: id,
                        type:type
                    }
                    commonService.open(url, params, 'palletTypeEditCtrl', 'md', $scope.query);
                }

            });
        };

        //删除
        $scope.del = function (id) {
            var url = "palletPosition/findByPalletTypeId.do";
            commonService.post(url, id).success(function (data, status, headers, config) {
                if (data !== undefined && data.length > 0) {
                    commonService.showErrorMes("该托盘类型已在托盘位置中使用，不允许删除。");
                    //屏蔽回车事件
                    document.onkeydown = function (e) {
                        var ev = (typeof event != 'undefined') ? window.event : e;
                        if (ev.keyCode == 13) {
                            return false;
                        }
                    }
                    return;

                } else {
                    commonService.showConMes("确定要删除吗？", function () {
                        var url = "palletType/deletePalletType.do";
                        commonService.post(url, id).success(function (data, status, headers, config) {
                            $scope.query();
                            commonService.showMes("删除成功！");
                        });
                    });
                }
            })
        };

    }]).controller('palletTypeEditCtrl', ['$scope', 'commonService', '$modalInstance', 'data', function ($scope, commonService, $modalInstance, data) {
    $scope.editType = data.type;
    if (data.type == 1) {
        $scope.title = "查看托盘类型";
    }else if (data.type == 2) {
        $scope.title = "修改托盘类型";
    }


    //加载数据
    $scope.load = function () {
        var url = "palletType/findById.do";
        commonService.post(url, data.id).success(function (data, status, headers, config) {
            //绑定修改页面的实体
            $scope.palletType = data;
            //该托盘可放置工件尺寸类型
            $scope.part_types = $scope.palletType.part_types.split(",");

            //所有工件尺寸类型
            var url = "partSizeType/getDistinctPartSizeType.do";
            commonService.post(url, 1).success(function (data, status, headers, config) {
                console.log("data===",data)
                for (var i = 0; i < data.length; i++) {
                    for (var j = 0; j < $scope.part_types.length; j++) {
                        if ($scope.part_types[j] === data[i].size_type_no.toString()) {
                            //type值为1的多选框为选中状态
                            data[i].type = 1;
                        }
                    }
                }
                $scope.partSizeType = data;
                console.log("$scope.partSizeType=====",$scope.partSizeType)

            });
        });
    };
    $scope.load();
    Array.prototype.contains = function (obj) {
        var i = this.length;
        while (i--) {
            if (this[i] === obj) {
                return i;  // 返回的这个 i 就是元素的索引下标，
            }
        }
        return false;
    };
    $scope.sub = function (size_type_no) {
        if ($scope.part_types.indexOf(size_type_no.toString()) === -1) {
            $scope.part_types.push(size_type_no.toString());
        } else {
            $scope.part_types.splice($scope.part_types.contains(size_type_no.toString()), 1);
        }
    }

    $scope.edit = function () {
        $scope.palletType.part_types = $scope.part_types.join(",");
        if ($scope.palletType.part_types.charAt(0) === ",") {
            $scope.palletType.part_types = $scope.palletType.part_types.substring(1, $scope.palletType.part_types.length);
        }
        console.log("$scope.palletType.part_types",$scope.palletType.part_types);
         // if ($scope.palletType.part_types === "") {
         //      commonService.showErrorMes("请选择可放置工件尺寸。")
         //      //屏蔽回车事件
         //      document.onkeydown = function (e) {
         //          var ev = (typeof event != 'undefined') ? window.event : e;
         //          if (ev.keyCode == 13) {
         //              return false;
         //          }
         //      }
         //      return;
         // }
        var url = "palletType/savePalletType.do";
        if (!$scope.palletType.height) {
            $scope.palletType.height = 0;
        }
        if (!$scope.palletType.max_height) {
            $scope.palletType.max_height = 0;
        }
        if (!$scope.palletType.max_qty) {
            $scope.palletType.max_qty = 0;
        }
        if (!$scope.palletType.max_weight) {
            $scope.palletType.max_weight = 0;
        }
        var dataMap = {
            'id': $scope.palletType.id,
            'size_type_no': $scope.palletType.size_type_no,
            'size_type_name': $scope.palletType.size_type_name,
            'length': $scope.palletType.length,
            'width': $scope.palletType.width,
            'height': $scope.palletType.height,
            'max_height': $scope.palletType.max_height,
            'max_qty': $scope.palletType.max_qty,
            'max_weight': $scope.palletType.max_weight,
            'is_virtual': $scope.palletType.is_virtual,
            'part_types': $scope.palletType.part_types,
            'empty_grid_rate': $scope.palletType.empty_grid_rate,
            'version': $scope.palletType.version
        };

        commonService.post(url, dataMap).success(function (data, status, headers, config) {
            $modalInstance.close(data);
            commonService.showMes("保存成功");
        });
    };
    //关闭
    $scope.cancel = function () {
        $modalInstance.close('');
    };

}]).controller('palletTypeSaveCtrl', ['$scope', 'commonService', '$modalInstance', 'data', function ($scope, commonService, $modalInstance, data) {
    $scope.title = "新增托盘类型";
    $scope.part_types = [];
    $scope.is_virtual = 0;
    //加载数据
    $scope.load = function () {
        //所有启用的工件尺寸类型
        // var url = "partSizeType/getPartSizeType.do";
        var url = "partSizeType/getDistinctPartSizeType.do";
        commonService.post(url, 1).success(function (data, status, headers, config) {
            $scope.partSizeType = data;
        });

    };
    $scope.load();

    Array.prototype.contains = function (obj) {
        var i = this.length;
        while (i--) {
            if (this[i] === obj) {
                return i;  // 返回的这个 i 就是元素的索引下标，
            }
        }
        return false;
    };
    $scope.sub = function (size_type_no) {
        if ($scope.part_types.indexOf(size_type_no.toString()) === -1) {
            $scope.part_types.push(size_type_no.toString());
        } else {
            $scope.part_types.splice($scope.part_types.contains(size_type_no.toString()), 1);
        }
    }

    $scope.save = function () {
        var newStr = $scope.part_types.join(",");
        /* if (newStr === "") {
             commonService.showErrorMes("请选择可放置工件尺寸。")
             return;
         }*/
        console.log("$scope.part_types",$scope.part_types);
        console.log("$scope.part_types.length",$scope.part_types.length);
        // if ($scope.part_types=== ""||$scope.part_types.length===0) {
        //     commonService.showErrorMes("请选择可放置工件尺寸。")
        //     //屏蔽回车事件
        //     document.onkeydown = function (e) {
        //         var ev = (typeof event != 'undefined') ? window.event : e;
        //         if (ev.keyCode == 13) {
        //             return false;
        //         }
        //     }
        //     return;
        // }
        var url = "palletType/savePalletType.do";

        var palletType = {
            'size_type_no': $scope.size_type_no,
            'size_type_name': $scope.size_type_name,
            'length': $scope.length,
            'width': $scope.width,
            'height': $scope.height === undefined ? 0 : $scope.height,
            'max_height': $scope.max_height === undefined ? 0 : $scope.max_height,
            'max_qty': $scope.max_qty === undefined ? 0 : $scope.max_qty,
            'max_weight': $scope.max_weight === undefined ? 0 : $scope.max_weight,
            'is_virtual': $scope.is_virtual,
            'empty_grid_rate': $scope.palletType.empty_grid_rate,
            'part_types': newStr
        }
        commonService.post(url, palletType).success(function (data, status, headers, config) {
            commonService.showMes("保存成功");
            $modalInstance.close(data);
        });
    };

    //关闭
    $scope.cancel = function () {
        $modalInstance.close('');
    };
}]);
