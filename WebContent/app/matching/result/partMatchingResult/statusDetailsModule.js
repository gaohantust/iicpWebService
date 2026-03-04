angular.module('app')
    .controller('statusDetailsCtr', ['data', '$scope', 'commonService', '$timeout', '$compile', '$stateParams', '$modalInstance', function (data, $scope, commonService, $timeout, $compile, $stateParams, $modalInstance) {
        $scope.basicInfo = {
            id: data.id,
            part_model: data.part_model,
            sorted_state: data.sorted_state,
            sortedStr: data.sortedStr
        }
        $scope.query = () => {
            var url = "";
            var condition = angular.copy($scope.queryCondition);
            if (!condition.filters) {
                condition.filters = [];
            }
            condition.filters.push({
                "property": "station_no",
                "operator": "eq",
                "type": 'String',
                "value": $scope.stations.station_no
            });
            condition.filters.push({
                "property": "status",
                "operator": "eq",
                "type": 'String',
                "value": $scope.status.type
            });
            commonService.post(url, condition).success(function (data, status, headers, config) {
                $scope.pages = data;
                console.log("$scope.pages", $scope.pages);
            });

        };
        $scope.save = function () {
            var url = "partMatchResult/updateSortedStatus.do";
            var sort_state = $scope.sort_state;
            var id = data.checks
            var params = {
                ids: id,
                sort_state: sort_state
            }
            commonService.post(url, params).success(function (data, status, headers, config) {
                $scope.SortedStatus = data;
                commonService.showMes("更新成功！");
                $scope.cancel()
            });

        }
        $scope.querySortedStatus = function () {
            var url = "sortingResults/initSortingResultTree.do";
            commonService.post(url, 2).success(function (data, status, headers, config) {
                $scope.SortedStatus = data;
            });
        }
        $scope.querySortedStatus();

        //关闭
        $scope.cancel = function () {
            $modalInstance.close();
        };


    }]);
