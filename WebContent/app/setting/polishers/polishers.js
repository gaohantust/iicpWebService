angular.module('app')
    .controller('polisherCtrl',['$scope', 'commonService', '$timeout','$compile','$stateParams', function ($scope, commonService,$timeout,$compile,$stateParams) {
        $scope.polisher={};
        $scope.polisher.status = 1;
        //查询
        $scope.query = function () {
            var condition = angular.copy($scope.queryCondition);
            if(!condition.filters){
                condition.filters=[];
            }
            if(condition.filters.length == 0){
                condition.filters.push({
                    "property": "status",
                    "operator": "eq",
                    "type": 'String',
                    "value": $scope.polisher.status
                });
            }
            commonService.post("polisher/query.do", condition).success(function (data, status, headers, config) {
                $scope.polishers = data;
            });
        };
        $scope.reset = function (){
            $scope.polisher.status = 1;
        }

        //新增（isView为0）、修改（isView为0）、查看（isView为1）
        $scope.editPolisher = function(data,isView){
            var url = 'app/setting/polishers/edit.html';
            var style = "width:50%;";
            var param = {};
            param.polisher = data;
            param.isView = isView;
            commonService.open(url, param, 'editPolisherCtrl', style, $scope.query);
        }

        //删除
        $scope.removePolisher = function (data){
            commonService.showConMes("确定删除该磨具参数吗？", function() {
                commonService.post("polisher/delete.do", data.id).success(function (data, status, headers, config) {
                    $scope.query();
                });
            });
        }

        //启用、禁用
        $scope.enablePolisher = function (data,polisherStatus){
            var msg = "当前磨具参数已启用，是否进行禁用操作？"
            if(polisherStatus == 1){
                msg = "当前磨具参数已禁用，是否进行启用操作？"
            }
            commonService.showConMes(msg, function() {
                data.status = polisherStatus;
                commonService.post("polisher/savePolisher/"+polisherStatus+".do", data).success(function (data, status, headers, config) {
                    $scope.query();
                });
            });
        }

        $scope.query();

    }]).controller('editPolisherCtrl', ['$scope', 'commonService', '$modalInstance', 'data', function ($scope, commonService, $modalInstance, data) {
    $scope.title = "新增磨具配置";
    $scope.saveMsg = "添加成功";
    $scope.polisher = JSON.parse(JSON.stringify(data.polisher));
    $scope.isView = data.isView;
    $scope.saveType = 2;//保存
    $scope.dateAndTime = {};

    if($scope.polisher){
        if(data.isView == 1){
            commonService.post("polisher/get.do", $scope.polisher.id).success(function (data, status, headers, config) {
                $scope.polisher = JSON.parse(JSON.stringify(data));
            });
            $scope.title = "查看磨具配置";
        }else{
            commonService.post("polisher/get.do", $scope.polisher.id).success(function (data, status, headers, config) {
                $scope.polisher = JSON.parse(JSON.stringify(data));
            });
            $scope.title = "修改磨具配置";
            $scope.saveMsg = "修改成功";
            $scope.saveType = 3;//修改
        }
        if($scope.polisher.polisher_type==2){
            if($scope.polisher.start_use_date){
                var date = $scope.polisher.start_use_date.replace(/T/, ' ').replace(/\..+/, '').substring(0, 10);
                var time = $scope.polisher.start_use_date.replace(/T/, ' ').replace(/\..+/, '').substring(11, 19);
                $scope.dateAndTime.polisher_date =  new Date(Date.parse(date));
                $scope.dateAndTime.polisher_time = time;
            }
        }
    }else {
        $scope.polisher = {}
        $scope.polisher.rotation_direction = 0;
    }

    /**
     * 加载树形查询工位结构
     */
    $scope.initStationTree = function () {
        var url = "polisher/initStationTree.do";
        commonService.post(url).success(function (data, status, headers, config) {
            $scope.stationTree = data;
            console.log($scope.stationTree);
        });

    }
    $scope.initStationTree();
    $scope.dateFormat = function(date){
        var month = date.getMonth() + 1;
        var strDate = date.getDate();
        if (month >= 1 && month <= 9) {
            month = "0" + month;
        }
        if (strDate >= 0 && strDate <= 9) {
            strDate = "0" + strDate;
        }
        var currentdate = date.getFullYear() + "-" + month + "-" + strDate;
        return currentdate;
    };

    $scope.isValidTime =function (timeStr) {
        // 定义正则表达式，匹配HH:mm或HH:mm:ss格式
        const timeRegex = /^([01]?\d|2[0-3]):([0-5]?\d)(:([0-5]?\d))?$/;
        // 使用正则表达式的test方法进行匹配
        return timeRegex.test(timeStr);
    }



    $scope.changeDate = function(){
        if($scope.dateAndTime.polisher_date){
            $scope.dateAndTime.polisher_time = "00:00:00";
        }
    }

    //保存
    $scope.save = function () {
        console.log("(!$scope.polisher.status&&$scope.saveType===2)",(!$scope.polisher.status&&$scope.saveType===2))
        if($scope.polisher.status === "" || (!$scope.polisher.status&&$scope.saveType===2)){
            $scope.polisher.status = 1;
        }

        if($scope.polisher.polisher_type == 2){
            if($scope.dateAndTime.polisher_date){
                var b_date = $scope.dateFormat($scope.dateAndTime.polisher_date);
                var b_time = ($scope.dateAndTime.polisher_time == undefined || $scope.dateAndTime.polisher_time == '' ? '00:00:00' : $scope.dateAndTime.polisher_time);
                b_time = b_time.replaceAll("：",":");
                if (!$scope.isValidTime(b_time)) {
                   commonService.showErrorMes("开始使用日期必须是时间格式");
                   return;
                }

                $scope.polisher.start_use_date = new Date(Date.parse(b_date +" "+ b_time));
            }
        }
        commonService.post("polisher/savePolisher/"+$scope.saveType+".do", $scope.polisher).success(function (data, status, headers, config) {
            commonService.showMes($scope.saveMsg);
            $modalInstance.close('');
        });
    };

    //修改磨具类型
    $scope.changePolisherType = function (){
        if($scope.polisher.polisher_type == 2){
            $scope.polisher.tip_diameter = '';
            $scope.polisher.fat_diameter = '';
            $scope.polisher.thin_diameter = '';
            $scope.polisher.min_work_height = '';
            $scope.polisher.polish_depth = '';
            $scope.polisher.max_part_templates = '';
        }
    }

    $scope.clearDate = function (){
        if($scope.isView != 1){
            $scope.dateAndTime.polisher_date=null;
            $scope.dateAndTime.polisher_time=null;
            $scope.polisher.start_use_date=null;
        }
    }
    //关闭
    $scope.cancel = function () {
        $modalInstance.close('');
    };

}]);
