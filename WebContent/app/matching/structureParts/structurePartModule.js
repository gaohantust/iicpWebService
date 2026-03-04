angular.module('app')
    .controller('structurePartCtrl', ['$scope', 'commonService','$timeout', '$compile','$state',function ($scope, commonService, $timeout,$compile,$state) {
        $scope.size_type_status = 1;
        $scope.isNoData = true
            //var is_first_flag = true;
        $scope.query = function () {
            var condition = $scope.queryCondition;
            var url = "structureParts/queryStructurePartPage.do";
            commonService.post(url, condition).success(function (data, status, headers, config) {
                $scope.structureParts = data;
                if ($scope.structureParts.rows.length > 0)
                $scope.isNoData = false;
            });
        };
        $scope.query();
        $scope.toCheckCasings = function (structure_model) {
            console.log(structure_model);
            var href = window.location.href;
            href = href.substring(0, href.indexOf("#"));
            console.log(href);
            console.log(href + '#app/drawing');
            //window.open(href + '#app/drawing?structure_model='+encodeURIComponent(structure_model) ,'_blank');
            //window.location.href(href + '#app/drawing?structure_model='+encodeURIComponent(structure_model) ,'_self');
            $state.go("app.casings", {structure_model: structure_model}); //跳转套料图管理界面
        };
    }]);
