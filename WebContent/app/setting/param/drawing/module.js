 angular.module('app')
	.controller('drawingParamsCtrl', ['$scope', 'commonService','$rootScope', function($scope, commonService, $rootScope) {
		$scope.query = function() {
			commonService.post("params/getParams/drawing.do").success(function(data, status, headers, config) {
				$scope.paperPages = data;
			});
		};
		$scope.save = function() {
			commonService.post("params/saveDrawing.do", $scope.paperPages).success(function(data, status, headers, config) {
				commonService.showMes("保存成功");
				$scope.query();
				$rootScope.refreshCenterDate();
			});
		};
		$scope.query();

	}]);