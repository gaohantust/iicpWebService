angular.module('app')
    .controller('trayTasksCtrl', ['$state','$scope', 'commonService','$stateParams', function ($state,$scope, commonService,$stateParams) {
        //------------------------------------------------------------------------------------------------
        if ($stateParams.b_date) {
            $scope.b_date = $stateParams.b_date;//开始检测时间 起
        }
        if ($stateParams.b_time) {
            $scope.b_time = $stateParams.b_time;//开始检测时间 起
        }
        if ($stateParams.e_date) {
            $scope.e_date = $stateParams.e_date;//开始检测时间 止
        }
        if ($stateParams.e_time) {
            $scope.e_time = $stateParams.e_time;//开始检测时间 止
        }
        $scope.dateFormat = function(date){
            var seperator1 = "-";
            var seperator2 = ":";
            var month = date.getMonth() + 1;
            var strDate = date.getDate();
            var hours = date.getHours();
            var minutes = date.getMinutes();
            var seconds = date.getSeconds();
            if (month >= 1 && month <= 9) {
                month = "0" + month;
            }
            if (strDate >= 0 && strDate <= 9) {
                strDate = "0" + strDate;
            }

            var currentdate = date.getFullYear() + "-" + month + "-" + strDate;
            return currentdate;
        };
        if(!$scope.b_date){
            $scope.b_date = new Date();
            $scope.b_time = "00:00:00";
        }
        if(!$scope.be_date){
            $scope.e_date = new Date();
            $scope.e_time = "23:59:59";
        }
        $scope.initValue = function (val){
            if(val == 'b_time'){
                $scope[val] = "00:00:00";
            }
            if(val == 'e_time'){
                $scope[val] = "23:59:59";
            }
        }
        $scope.reset = function () {
            $stateParams.task_no = "";
            $stateParams.station_no3 = "";
            $stateParams.task_status = "";
            $scope.b_date = new Date();
            $scope.b_time = "00:00:00";
            $scope.e_date = new Date();
            $scope.e_time = "23:59:59";
        };
        //------------------------------------------------------------------------------------------------
        var taskType;//1为配盘  2为合盘
        $scope.tfootCount = 8;
        $scope.displayListType = $state.current.params.taskType;
        if ($state.current.params.taskType === 1){
            $scope.title="配盘生产任务管理";
            $scope.title2="配盘生产任务列表";
            taskType=1
            $scope.tfootCount = 8;
        }else {
            $scope.title="合盘生产任务管理";
            $scope.title2="合盘生产任务列表";
            taskType=2
            $scope.tfootCount = 10;
        }
        $scope.query = function () {
            var RequestData ={
                condition: angular.copy($scope.queryCondition),
                taskType: taskType
            }
            //------------------------------------------------------------------------------------------------

            if(!RequestData.condition.filters){
                RequestData.condition.filters=[];
            }
            var b_date = ""; //开始日期
            var b_time = ""; //开始时间
            var e_date = ""; //结束日期
            var e_time = ""; //结束时间
            if($scope.b_date){
                b_date = $scope.dateFormat($scope.b_date);
                b_time = ($scope.b_time == undefined || $scope.b_time == '' ? '00:00:00' : $scope.b_time);
                b_date = b_date +" "+ b_time;
                //obj.start_time=b_date;
                RequestData.condition.filters.push({"property":"start_time","operator":"ge","type":'String',"value":b_date});
            }
            if($scope.e_date){
                e_date = $scope.dateFormat($scope.e_date);
                e_time = ($scope.e_time == undefined || $scope.e_time == '' ? '00:00:00' : $scope.e_time);
                e_date = e_date +" "+ e_time;
                //obj.end_time=e_date;
                RequestData.condition.filters.push({"property":"end_time","operator":"le","type":'String',"value":e_date});
            }
            if($scope.b_date && $scope.e_date && new Date(b_date) > new Date(e_date)){
                commonService.showErrorMes("开始时间不能大于结束时间！");
                return;
            }
            //验证24小时时间格式
            var reg = /^([01]?[0-9]|2[0-3]):[0-5][0-9]:[0-5][0-9]$/;
            if($scope.b_date && !reg.test(b_time)){
                $scope.b_time = "00:00:00";
                commonService.showErrorMes("请输入正确的开始时间！");
                return;
            }
            if($scope.e_date && !reg.test(e_time)){
                $scope.e_time = "00:00:00";
                commonService.showErrorMes("请输入正确的结束时间！");
                return;
            }
            if(!$scope.e_date && $scope.e_time){
                $scope.e_time = "";
                commonService.showErrorMes("请先输入结束日期！");
                return;
            }
            if($scope.e_date && !$scope.e_time){
                commonService.showErrorMes("请输入结束时间！");
                return;
            }
            //------------------------------------------------------------------------------------------------
            commonService.post("trayTasks/queryList.do", RequestData).success(function (data, status, headers, config) {
                $scope.trays = data;
            });
        };
        $scope.viewDetail = function(params,type) {
            console.log("type",type)
            var condition = {
                type : type
            }
            if (type === 1){
                condition.task_no = params.task_no
                condition.task_status = params.task_status
                condition.isCombiningTask = false//是否为合盘任务详情
                condition.title = "配盘任务详情"
                var url = 'app/matching/tasks/trayTasks/tasksDetail.html';
            }else {
                condition.structure_model = params.structure_model
                condition.task_no = params.task_no
                condition.task_status = params.task_status
                condition.title = "合盘任务层信息"
                var url = 'app/matching/tasks/trayTasks/combiningPalletDetail.html';
            }

            commonService.open(url, condition, 'tasksDetailCtr', 'width:40%', $scope.query);
        };
        $scope.finish = function (taskNo){
            commonService.showConMes("是否确定强制结束任务", function() {
                commonService.post("trayTasks/finish.do",taskNo).success((function (data, status, headers, config) {
                    $scope.query();
                    commonService.showMes("操作成功");
                }))
            })
        };
        $scope.queryStationName = function () {
            commonService.post("trayTasks/queryStationName.do").success(function (data, status, headers, config) {
                $scope.stationNames = data;
            })
        }
        $scope.remove = function (taskNo, taskStatus) {
            console.log("taskNo---taskStatus",taskNo+"---"+taskStatus)
            $("#remove" + taskStatus).blur();
            if (taskStatus === 1){
                commonService.showErrorMes("任务执行中，不可删除。")
            }else {
                commonService.showConMes("确定删除吗？", function () {
                    var url = "trayTasks/deleteInfo.do";
                    commonService.post(url, taskNo).success(function (data, status, headers, config) {
                        debugger;
                        if (data=='删除成功！'){
                            commonService.showMes(data);
                        }else{
                            commonService.showErrorMes(data);
                        }
                        $scope.query();
                    });
                });
            }
        };
        $scope.queryStationName();
        $scope.query();
    }]).controller('tasksDetailCtr',['$scope','commonService','$modalInstance','data',function ($scope,commonService,$modalInstance,data) {
    console.log("进入tasksDetailCtr","进入tasksDetailCtr")
    console.log("进入tasksDetailCtr",data)
    var store = window.sessionStorage;
    console.log("store",store)
    var type = data.type;
    $scope.title=data.title;
    $scope.isCombiningTask=data.isCombiningTask;//是否为合盘任务详情
    $scope.structureModel=data.structure_model;
    console.log("$scope.structure_model",$scope.structure_model)
    $scope.layerNum=data.layerNum;
    $scope.iicp_url = store.getItem("monitor_center_url");
    $scope.casingModel_image_url = '/iicp/cloud/image/22/'
    $scope.query = function () {
        var condition = data;
        console.log("condition",condition)
        $scope.taskNo=data.task_no;
        console.log("---------------",$scope.taskNo+".............."+data)
        commonService.post("trayTasks/queryCountBy.do", condition).success(function (data, status, headers, config) {
            $scope.details = data;
            console.log("$scope.details",$scope.details)
        });
    };
    $scope.query2 = function () {
        var condition = data;
        $scope.taskNo=data.task_no;
        commonService.post("trayTasks/layerInfo.do", condition).success(function (data, status, headers, config) {
            $scope.detailInfo = data.layerDetailInfo;
            $scope.detailInfo.map(function (item) {
                item.casing_model_url = $scope.iicp_url+$scope.casingModel_image_url+item.casing_model
            })
            console.log("$scope.detailInfo",$scope.detailInfo)
            $scope.basicInfo = data.layerBasicInfo[0];
            $scope.stake_height=data.stake_height;
            $scope.structure_model=data.structure_model;
            $scope.total_layers=data.total_layers;
            console.log("$scope.details",$scope.details)
        });
    };
    $scope.cancel = function() {
        $modalInstance.dismiss('cancel');
    };
    if (type === 1){
        $scope.query();
    }else if (type === 2){//合盘层信息
        $scope.query2();
    }
    $scope.viewImage = function (dataUrl) {
        let url = "app/drawing/casing/casingPic.html";
        commonService.open(url, dataUrl, 'casingPicViewCtrl', 'lg', $scope.query);
    };
    $scope.openDetails = function (layerNum) {
        var condition = {
            type : 1,//配盘/合盘任务详情
            task_no : data.task_no,
            task_status : data.task_status,
            structure_model : data.structure_model,
            layerNum:layerNum,
            isCombiningTask:true,//是否为合盘任务详情
            title : "合盘任务第"+layerNum+"层详情"
        }
        let url = "app/matching/tasks/trayTasks/tasksDetail.html";
        commonService.open(url, condition, 'tasksDetailCtr', 'lg', $scope.query2);
    }


    $scope.showPic = {};
    $scope.showIndexPic = function () {
        //加载图片
        $timeout(function () {
            document.getElementById("cur_pic").src = data;
            $scope.drawingPic();
        }, 150)

        $timeout(function () {
            commonService.showBigPic("part_view_table", data);
        }, 200);
    }
}])

