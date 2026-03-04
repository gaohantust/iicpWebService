angular.module('app')
    .controller('sortingTasksCtrl', ['$scope', 'commonService', function ($scope, commonService) {
        $scope.query = function () {
            var condition = $scope.queryCondition;
            commonService.post("sortingTasks/query.do", condition).success(function (data, status, headers, config) {
                $scope.sortings = data;
            });
        };
        $scope.viewDetail = function(taskNo) {
            var url = 'app/matching/tasks/sortingTasks/tasksDetail.html';
            commonService.open(url, taskNo, 'sortingTasksDetailCtr', 'width:40%', $scope.query);
        };
        $scope.finish = function (taskNo){
            $scope.taskNo=taskNo
            commonService.showConMes("是否确定强制结束任务。", function() {
                commonService.post("sortingTasks/finish.do",taskNo).success((function (data, status, headers, config) {
                    $scope.query();
                    commonService.showMes("操作成功");
                }))
            })
        };
        $scope.queryStationName = function () {
            commonService.post("sortingTasks/queryStationName.do").success(function (data, status, headers, config) {
                $scope.stationNames = data;
            })
        }
        $scope.remove = function (taskNo, taskStatus) {
            $("#remove" + taskStatus).blur();
            if (taskStatus === 1){
                commonService.showErrorMes("任务执行中，不可删除。")
            }else {
                commonService.showConMes("确定删除吗？", function () {
                    var url = "sortingTasks/delete.do";
                    commonService.post(url, taskNo).success(function (data, status, headers, config) {
                        $scope.query();
                        commonService.showMes("删除成功！");
                    });
                });
            }
        };
        $scope.queryStationName();
        $scope.query();
    }]).controller('sortingTasksDetailCtr',['$scope','commonService','$modalInstance','data',function ($scope,commonService,$modalInstance,data) {
    console.log("sortingTasksDetailCtr","进入sortingTasksDetailCtr")
    $scope.query = function () {
        var taskNo = data;
        $scope.taskNo=taskNo
        commonService.post("sortingTasks/queryCountBy.do", taskNo).success(function (data, status, headers, config) {
            $scope.details = data;
        });
    };
    $scope.cancel = function() {
        $modalInstance.dismiss('cancel');
    };
    $scope.query();
}]);
