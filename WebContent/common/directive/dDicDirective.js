/**
 * 数据字典下拉select控件
 * AT:2016-10-28 09:40:52
 * BY:TONGLZ
 */

angular.module("directiveModule").directive("dDic", ['dicService',
function(dicService) {
    return {
        priority: 100,
        require: "^ngModel",
        restrict: 'A',
        compile: function(element, attrs, transcludeFn) {
            return function($scope, $element, $attr) {
                if (!attrs.dDic) return;
                var tagName = $element[0].tagName;
                var isSelect = tagName === 'SELECT';
                if (!isSelect) {
                    return;
                }
                var ngModelName = attrs.ngModel;
                var op;
                if(attrs.dAll=='1'){
                	 op = '<option value ="" >全部</option>';
                }else if(attrs.dAll=='-1'){
                }else{
                	 op = '<option value ="" >请选择</option>';
                }
                var canChoose =  attrs.dCanChoose;
                if(canChoose){
                	canChoose = canChoose.split(",");
                }
                var cannotChoose =  attrs.dCannotChoose;
                if(cannotChoose){
                    cannotChoose = cannotChoose.split(",");
                }
              /*  var canChooseprex =  attrs.dCanChooseprex;
                if(canChooseprex){
                    canChooseprex = canChooseprex.split(",");
                }*/
                $element.append(angular.element(op));
                var promise = dicService.getData(attrs.dDic);
                promise.then(function(resp) {
                    var data = resp.data;
                    var ngModelValue = $scope.$eval(ngModelName);
                    angular.forEach(data,
                    function(v) {
                    	if(canChoose){
                    		var canShow = false;
                    		for(var i=0; i<canChoose.length; i++){
                    			if(canChoose[i] == v.code){
                    				canShow = true;
                    				break;
                    			}
                    		}
                    		if(!canShow) return true;
                    	}
                    	if(cannotChoose){
                    		var canShow = true;
                    		for(var i=0; i<cannotChoose.length; i++){
                    			if($scope[cannotChoose[i]] == v.code){
                    				canShow = false;
                    				break;
                    			}
                    		}
                    		if(!canShow) return true;
                    	}
                    	/*if(canChooseprex){
                    		var canShow = false;
                    		for(var i=0; i<canChooseprex.length; i++){
                    			if( v.code.substr(0,1) == canChooseprex[i]){
                    				canShow = true;
                    				break;
                    			}
                    		}
                    		if(!canShow) return true;
                    	}*/
                        var select = v.code == ngModelValue ? "selected": "";
                        if(attrs.dForCenter=='1'){//dForCenter指令为了给中控发送数据字典时调用，一般页面不用给dForCenter赋值
                        	op = '<option value ="' + v.name + '"' + select + ' > ' + v.name + '</option>';
                        }else{
                        	op = '<option value ="' + v.code + '"' + select + ' > ' + v.name + '</option>';
                        }
                        var option = angular.element(op);
                        $element.append(option);
                    });
                    $scope.$watch('ngModel',
                    function(newVal) {
                        setTimeout(function() {
                            $element.find('[value^="?"]').remove(); // 清除错误的数据
                        },
                        0);
                    },
                    true);
                    $scope.$watch(ngModelName,
                    function(newVal) {
                        setTimeout(function() {
                            var opts = $element.find("option");
                            opts.each(function() {
                                var o = $(this);
                                var id = o.val();
                                if (id == newVal) {
                                    o.attr('selected', 'selected');
                                } else {
                                    o.removeAttr('selected');
                                }
                            });
                            $element.find('[value^="?"]').remove(); // 清除错误的数据
                        },
                        0);
                    },
                    true);
                });

            };
        }
    };
}]).factory('dicService', ['$http',
function($http) {
    return {
        getData: function(type) {
            var promise = $http({
                method: 'get',
                url: "dic/findByParentCode.do",
                params: {
                    'code': type
                }
            });
            return promise;
        }
    };
}]);