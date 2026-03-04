angular.module('app')
	.controller('authListCtrl', ['$scope', 'commonService', function($scope, commonService) {
		$scope.load = function() {
			var url = "auth/getAuth.do";
			commonService.post(url).success(function(data, status, headers, config) {
				$scope.auths = data;
			});
		};
		$scope.load();
		$scope.canAdd = function(node) {
			return node.levels < 2;
		};
		$scope.add = function(node) {
			var data={};
			if(node){
				data.parent = { id: node.id,code:node.code, name: node.name, levels: node.levels };
			}
			var url="app/system/auth/edit.html";
			commonService.open(url, data, 'editAuthCtrl', '', $scope.load);
		};
		$scope.edit = function(auth) {
			var url="app/system/auth/edit.html";
			commonService.open(url, auth, 'editAuthCtrl', '', $scope.load);
		};
		$scope.del = function(id) {
			commonService.post("auth/getSubmenu.do", id).success(function(data, status, headers, config) {
				if(data>0){
					commonService.showErrorMes("当前菜单被引用，请先删除子菜单！");
					return;
				}else{
					commonService.showConMes("你确定删除吗？", function() {
						var url = "auth/delete.do";
						commonService.post(url, id).success(function(data, status, headers, config) {
							$scope.load();
							commonService.showMes("删除成功！");
						});
					});
				}
			}); 
		};
		$scope.dbclick=function(id){
	    	console.log('id==>',id);
			if(!$('#'+id).treegrid("isExpanded")){
				$('#'+id).treegrid("expand");
			}else{
				$('#'+id).treegrid("collapse")	;
			}
		}
		
	}]).controller('assAuthCtrl', ['$scope', 'commonService', '$modalInstance', 'data', function($scope, commonService, $modalInstance, data) {
		$scope.load = function(id) {
			var url = "auth/getAuthByRole.do";
			commonService.post(url, id).success(function(data, status, headers, config) {
				$scope.treeAuths = data.auths;
				$scope.checked = data.checked;
			});
		};
		var addNext=function(cs,pid){
			for(var i=0;i<$scope.treeAuths.length;i++){
				var cur=$scope.treeAuths[i];
				if(cur.parent==pid){
					cs.push(cur.id);
					addNext(cs,cur.id);
				}
			}
		}
		var getAuthById=function(id){
			for(var i=0;i<$scope.treeAuths.length;i++){
				var cur=$scope.treeAuths[i];
				if(id==cur.id){
					return cur;
				}
			}
		}
//		$scope.onCheck=function(){
//			var id=$scope.cm.id;
//			var isCheck=commonService.isInArray($scope.checked,id);
//			var cs=[];
//			addNext(cs,id);
//			if($scope.cm.parent&&!isCheck){
//				cs.push($scope.cm.parent);
//				var _parent=getAuthById($scope.cm.parent);
//				if(_parent.parent){
//					if(!commonService.isInArray($scope.checked,_parent.parent)){
//						cs.push(_parent.parent);
//					}
//				}
//			}
//			for(var i=0;i<cs.length;i++){
//				if(isCheck){
//					commonService.removeArrayelement($scope.checked, cs[i]);
//				}else{
//					if(!commonService.isInArray($scope.checked,cs[i])){
//						$scope.checked.push(cs[i]);
//					}
//				}
//			}
//		};
		var isCheck="";
		$scope.onCheck=function(){
			var id=$scope.cm.id;
			 isCheck=commonService.isInArray($scope.checked,id);
			var cs=[];
			addNext(cs,id);
			console.log("$scope.cm======",$scope.cm);
			if($scope.cm.parent&&!isCheck){
				cs.push($scope.cm.parent);
				$scope.getParent($scope.cm.parent,cs);
			}else{
				for(var i=0;i<cs.length;i++){
					if(!commonService.isInArray($scope.checked,cs[i])){
						$scope.checked.push(cs[i]);
					}
			}
			}
			if(isCheck){
				for(var i=0;i<cs.length;i++){
				commonService.removeArrayelement($scope.checked, cs[i]);
				}
			}
			
		};
		//递归获取选取
		$scope.getParent=function(id,cs){
			//获取父id
			var url = "auth/get.do";
			commonService.post(url, id).success(function(data, status, headers, config) {
				console.log("data",data)
				if(data.parent!=""&&data.parent!=null){
					cs.push(data.parent.id);
					return $scope.getParent(data.parent.id,cs)
				}else{
					for(var i=0;i<cs.length;i++){
							if(!commonService.isInArray($scope.checked,cs[i])){
								$scope.checked.push(cs[i]);
							}
					}
					return true;	
				}
			});
		}
		$scope.cancel = function() {
			$modalInstance.dismiss('cancel');
		};
		if(data) {
			$scope.load(data);
		}
		$scope.save = function() {
			var url = "auth/saveRoleAuth.do";
			var json = {};
			json.roleId = data;
			json.auths = $scope.checked;
			commonService.post(url, json).success(function(data, status, headers, config) {
				commonService.showMes("保存成功");
				$scope.cancel();
			});
		};
	}]).controller('editAuthCtrl', ['$scope', 'commonService', '$modalInstance', 'data', function($scope, commonService, $modalInstance, data) {
//		$scope.title="添加菜单";
//		if(data.id){
//			$scope.title="编辑菜单";
//		}
		$scope.title=""
			if(data.parent == undefined){
				$scope.title="新增主菜单";
			}else{
				if(data.parent=="" && data.id){
					$scope.title="修改主菜单"	;
				}else if(data.parent!="" && data.id){
					$scope.title="修改子菜单"	;
				}else{
					$scope.title="新增子菜单";
				}
			}
		$scope.load=function(id){
			var url = "auth/get.do";
			commonService.post(url, id).success(function(data, status, headers, config) {
				$scope.auth = data;
			});
		};
		var validateAuth=function(){
			var type=$scope.auth.type;
			var route=$scope.auth.route;
			var url=$scope.auth.url;
			if(type=='2'){//菜单
				if(route==null||route.length==0){
					commonService.showErrorMes("请填写菜单路由！");
					return false;
				}
				if(url==null||url.length==0){
					commonService.showErrorMes("请填权限URL，以便权限控制！");
					return false;
				}
			}/*else if(type=='3'){//按钮
				if(url==null||url.length==0){
					commonService.showErrorMes("请填权限URL，以便权限控制！");
					return false;
				}
			}*/
			return true;
		};
		$scope.save = function() {
			if(!validateAuth())
				return;
			var url = "auth/save.do";
			commonService.post(url, $scope.auth).success(function(data, status, headers, config) {
				commonService.showMes("保存成功");
				$modalInstance.close(true);
			});
		};
		$scope.cancel = function() {
			$modalInstance.dismiss('cancel');
		};
		if(data){
			if(data.id){
				$scope.load(data.id);
			}else{
				$scope.auth=data;
			}
		}
	}]);