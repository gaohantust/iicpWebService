angular.module('app')
    .controller('stationTemplateCtrl', ['$scope', 'commonService', '$timeout', '$stateParams', '$rootScope', '$compile', '$stateParams', function ($scope, commonService, $timeout, $stateParams, $rootScope, $compile, $stateParams) {
        var store = window.sessionStorage;
        $scope.iicp_url = store.getItem("monitor_center_url");

        $scope.query = function () {
            var url = "stationPartTemplateRealtimes/query.do";
            var condition = angular.copy($scope.queryCondition);
            if (!condition.filters) {
                condition.filters = [];
            }
            commonService.post(url, condition).success(function (data, status, headers, config) {
                $scope.pages = data;
                $timeout(function(){
                    for (var i = 0; i < $scope.pages.rows.length; i++) {
                        // commonService.showBigPic("template_part_table"+i,window.sessionStorage.getItem("monitor_center_url")+"/iicp/cloud/image/11/"+$scope.pages.rows[i].part_model+"?"+Date.now());
                        const url = window.sessionStorage.getItem("monitor_center_url")+"/iicp/cloud/image/11/"+$scope.pages.rows[i].part_model+"?"+Date.now();
                        const safeUrl = url.replace(/#/g, '%23');
                        commonService.showBigPic("template_part_table"+i,safeUrl);
                    }
                },200);
            });
        };
        $scope.query();

        //一键同步
        $scope.synchronize = function () {
            if (!$scope.pages.rows.length > 0) {
                commonService.showMes("当前没有可同步的模板");
                return;
            } else {
                commonService.showConMes("确定一键同步吗？", function () {
                    var url = "stationPartTemplateRealtimes/synchronize.do";
                    commonService.post(url).success(function (data, status, headers, config) {
                        commonService.showMes("同步完成！");
                    });
                })
            }
        }
    }])