angular.module('app')
	.controller('deptListCtrl', ['$scope', 'commonService', function($scope, commonService) {
		$scope.query = function() {
			var url = "dept/getDept.do";
			commonService.post(url).success(function(data, status, headers, config) {
				$scope.depts = data;
			});
		};
		$scope.query();
		$scope.add = function(node) {
			var parent=angular.copy(node);
			if(parent!=null){
				delete parent.parent;
			}
			var d={};
			d.parent=parent;
			var url = 'app/system/dept/edit.html';
			commonService.open(url, d, 'deptEditCtrl', '', $scope.query);
		};
		$scope.edit = function(node) {
			var url = 'app/system/dept/edit.html';
			commonService.open(url, node, 'deptEditCtrl', '', $scope.query);
		};
		$scope.remove = function(node) {
			commonService.post("dept/getSubDept.do", node.id).success(function(data, status, headers, config) {
				if(data>0){
					commonService.showErrorMes("当前点位被引用，请先删除子点位！");
					return;
				}else{
					commonService.showConMes("你确定删除吗？", function() {
						var url = "dept/delete.do";
						commonService.post(url, node.id).success(function(data, status, headers, config) {
							$scope.query();
							commonService.showMes("删除成功！");
						});
					});
				}
			});	
		};
	}]).controller('deptEditCtrl', ['$scope', 'commonService', '$modalInstance', 'data', function($scope, commonService, $modalInstance, data) {
		console.log("data====",data)
		
		$scope.title=""
		if(data.parent == undefined){
			$scope.title="新增PLC点位";
		}else{
			if(data.parent=="" && data.id){
				$scope.title="修改PLC点位"	
			}else if(data.parent!="" && data.id){
				$scope.title="修改PLC点位"	
			}else{
				$scope.title="新增PLC点位";
			}
		}
//		if(data.id) {
//			$scope.title="修改主部门"	
//		}
		$scope.load = function(id) {
			var url = "dept/get.do";
			commonService.post(url, id).success(function(data, status, headers, config) {
				$scope.d = data;
			});
		};
		$scope.save = function() {
			var url = "dept/save.do";
			commonService.post(url, $scope.d).success(function(data, status, headers, config) {
				$modalInstance.close(data);
				commonService.showMes("保存成功");
			});
		};
		$scope.cancel = function() {
			$modalInstance.dismiss('cancel');
		};
		if(data.id) {
			$scope.load(data.id);
		}else{
			$scope.d=data;
		}
	}]);