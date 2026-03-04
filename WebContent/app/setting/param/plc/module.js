angular.module('app')
    .controller('plcCtrl', ['$scope', 'commonService', '$timeout', function ($scope, commonService, $timeout) {
        var store = window.sessionStorage;
        $scope.currentUser = JSON.parse(store.getItem("currentUser"));


        $scope.query = function () {
            var condition = $scope.queryCondition;
            commonService.post("plc/loadData.do", condition).success(function (data, status, headers, config) {
                $scope.pages = data;
            });
        };
        //启用禁用按钮
        $scope.startPlc = function(page) {
            var data = {};
            data.id = page.id;
                data.state = 1;
            commonService.post("plc/changeValidate.do", data).success(function(data, status, headers, config) {
                $scope.query();
            });
        };
        //启用禁用按钮
        $scope.stopPlc = function(page) {
            var data = {};
            data.id = page.id;
            data.state = 0;
            commonService.post("plc/changeValidate.do", data).success(function(data, status, headers, config) {
                $scope.query();
            });
        };
        //新增
        $scope.add = function () {
            var url = 'app/setting/param/plc/add.html';
            commonService.open(url, "", 'plcAddCtrl', 'lg', $scope.query);
        };
        //修改
        $scope.edit = function (id) {
            var url = 'app/setting/param/plc/edit.html';
            commonService.open(url, id, 'plcEditCtrl', 'lg', $scope.query);
        };

        //删除
        $scope.del = function (id) {
            commonService.showConMes("确认要删除吗？", function () {
                var url = "plc/delete.do";
                commonService.post(url, id).success(function (data, status, headers, config) {
                    url = "plcDetails/deleteByMainId.do"
                    commonService.post(url, id).success(function (data, status, headers, config) {

                    });
                    $scope.query();
                    commonService.showMes("删除成功！");
                });
            });
        }
        //查看子配置信息
        $scope.showDetails = function (id,plc_type) {
            var url = 'app/setting/param/plc/showDetails.html';
            var style = "width:80%;";
            var obj = {};
            obj.id = id;
            obj.plc_type = plc_type;
            commonService.open(url, obj, 'showDetailsCtrl', style, $scope.query);
        }
        $scope.query();
    }]).controller('plcAddCtrl', ['$scope', 'commonService', '$modalInstance', 'data', function ($scope, commonService, $modalInstance, data) {
    $scope.title = "新增PLC配置";
    $scope.timeout = 10000;

    $scope.save = function () {
        var url = "plc/save.do";
        $scope.plcDetails.status = 1;
        commonService.post(url, $scope.plcDetails).success(function (data, status, headers, config) {
            $modalInstance.close(data);
            commonService.showMes("添加成功");
        });
    };
    //关闭
    $scope.cancel = function () {
        $modalInstance.close('');
    };

}]).controller('plcEditCtrl', ['$scope', 'commonService', '$modalInstance', 'data', function ($scope, commonService, $modalInstance, data) {
    $scope.title = "修改PLC配置";


    //加载数据
    $scope.load = function () {
        var url = "plc/findById.do";
        commonService.post(url, data).success(function (data, status, headers, config) {
            //绑定修改页面的实体
            $scope.plcInfo = data;
            console.log("data",data)
        });
    };
    $scope.load();


    $scope.save = function () {
        var plcMain = {
            'id': $scope.plcInfo.id,
            'plc_name': $scope.plcInfo.plc_name,
            'plc_type': $scope.plcInfo.plc_type,
            'plc_ip': $scope.plcInfo.plc_ip,
            'plc_post': $scope.plcInfo.plc_post,
            's7_block': $scope.plcInfo.s7_block,
            'rack': $scope.plcInfo.rack,
            'sockets': $scope.plcInfo.sockets,
            'timeout': $scope.plcInfo.timeout,
            'version': $scope.plcInfo.version,
            'status':$scope.plcInfo.status,
            'kep_username':$scope.plcInfo.kep_username,
            'kep_password':$scope.plcInfo.kep_password,
            'kep_clsid':$scope.plcInfo.kep_clsid
        }
        var url = "plc/save.do";
        console.log($scope.plcInfo.plc_type)
        console.log($scope.plcInfo.status)
        commonService.post(url, plcMain).success(function (data, status, headers, config) {
            $modalInstance.close(data);
            commonService.showMes("修改成功", function () {
                $modalInstance.close('');
            });
        });
    };
    //关闭
    $scope.cancel = function () {
        $modalInstance.close('');
    };

}]).controller('showDetailsCtrl', ['$scope', 'commonService', '$modalInstance', 'data', function ($scope, commonService, $modalInstance, data) {
    $scope.pid = data.id;
    $scope.plc_type = data.plc_type;
    $scope.title = "PLC子配置详情";
    $scope.query = function () {
        var url = "plcDetails/findByMainId.do";
        commonService.post(url, $scope.pid).success(function (data, status, headers, config) {
            $scope.pages = data;
        });
    };
    $scope.query();

    //关闭
    $scope.cancel = function () {
        $modalInstance.close('');
    };
    //新增
    $scope.addDetails = function () {
        var url = 'app/setting/param/plc/addDetails.html';
        commonService.open(url, $scope.pid, 'addDetailsCtrl', 'lg', $scope.query);
    }
    //删除
    $scope.del = function (id) {
        commonService.showConMes("确认删除该PLC子配置信息？", function () {
            var url = "plcDetails/delete.do";
            commonService.post(url, id).success(function (data, status, headers, config) {
                $scope.query();
                commonService.showMes("删除成功！");
            });
        });
    }
    //保存
    $scope.save = function () {
        var url = "plcDetails/saveDetails.do";
        commonService.post(url, $scope.pages).success(function (data, status, headers, config) {
            commonService.showMes("保存成功", function () {
                $modalInstance.close('');
            });
            $scope.query();
        });
    }

}]).controller('addDetailsCtrl', ['$scope', 'commonService', '$modalInstance', 'data', function ($scope, commonService, $modalInstance, data) {
    $scope.plc_type = data;
    $scope.title = "新增PLC子配置";

    //保存
    $scope.save = function () {
        var plcDetails = {
            'config_main_id': data,
            'interface_zh_name': $scope.interface_zh_name,
            'interface_en_name': $scope.interface_en_name,
            'attribute_zh_name': $scope.attribute_zh_name,
            'attribute_en_name': $scope.attribute_en_name,
            'description': $scope.description,
            'bean_name': $scope.bean_name,
            'origin_address': $scope.origin_address,
            'reg_numbers': $scope.reg_numbers,
            'data_type':$scope.data_type,
            'id':$scope.interface_en_name+"_"+$scope.description
        }
        var url = "plcDetails/save.do";
        commonService.post(url, plcDetails).success(function (data, status, headers, config) {
            $modalInstance.close(data);
            commonService.showMes("添加成功", function () {
                $modalInstance.close('');
            });
            $scope.query();
        });
    }
    //关闭
    $scope.cancel = function () {
        $modalInstance.close('');
    };

}]);
