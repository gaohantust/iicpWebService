/**
 * NAME：查询指令
 * AT：2015-08-25 11:35:45
 * BY：TONGLZ
 */
angular.module('directiveModule')
	.directive('dSearch', ['$parse', function($parse) {
		return {
			controller: ['$scope', function(scope) {
				this.queryCondition = new Map();
				this.seachFun;
				this.orderProperty = null;
				this.page = {};
				this.page.currentPage=1;
				this.elems = [];
				this.pageSize = null;
				this.orderByElements = [];
				this.setPage = function(p) {
					this.page = p;
				};
				this.addElems = function(el) {
					this.elems[this.elems.length] = el;
				};
				this.splitBySimt = function(str) {
					if(str.indexOf('.') < 0) {
						return str;
					} else {
						return str.split('.');
					}
				};
				this.doReset = function(fun) {
					var size = this.elems.length;
					for(var i = 0; i < size; i++) {
						var temp = this.elems[i];
						scope.$eval(temp + "=''");
					}
					if(angular.isFunction(fun)) {
						scope.$apply(function() {
							fun(scope);
						});
					}
				};
				this.trim = function(str) {
					str = str.replace(/(^\s*)/g, ""); //左
					str = str.replace(/(\s*$)/g, ""); //右
					str = str.replace(/\s+/g, ' '); //合并
					return str;
				};
				this.add = function(key, opreator, value, type) {
					var element = {
						"property": key,
						"operator": opreator,
						"value": value,
						"type": type
					};
					this.queryCondition.put(key + opreator, element);
					scope.queryCondition = this.getConditon();
				};
				this.getConditon = function() {
					var condition = {};
					condition.filters = this.queryCondition.getData();
					condition.currentPage = this.page.currentPage;
					condition.orderProperty = this.page.orderProperty;
					condition.orderDirection = this.page.orderDirection;
					if(this.pageSize != null) {
						condition.pageSize = this.pageSize;
					}
					return condition;
				};
				this.refreshCodtion = function() {
					scope.queryCondition = this.getConditon();
				};
				this.setPageSize = function(size) {
					this.pageSize = size;
					this.doSeach(this.seachFun);
				};
				this.doSeachByPage = function(pageNo) {
					this.page.currentPage = pageNo;
					this.seach(this.seachFun);
				};
				this.seach=function(fun){
					scope.queryCondition = this.getConditon();
					if(angular.isFunction(fun)) {
						scope.$apply(function() {
							fun(scope);
						});
					}
				};
				this.doSeachByOrder = function(orderProperty, orderDirection) {
					this.page.orderProperty = orderProperty;
					this.page.orderDirection = orderDirection;
					this.seach(this.seachFun);
				};
				this.doSeach = function(fun) {
					this.clearAllOrderByElementStyle();
					delete this.page.orderProperty;
					delete this.page.orderDirection;
					this.seach(fun);
				};
				this.clearAllOrderByElementStyle = function() {
					$("span.orderby").remove();
				};
			}],
			link: function(scope, parent, attr, ctrl) {

			},
			priority: 1
		};
	}]).directive('dSearchElement', ['$timeout', '$log', function($timeout, $log) {
		return {
			require: ["^dSearch", "^ngModel"],
			link: function(scope, parent, attr, ctrls) {
				var info = attr.dSearchElement;
				var temp = info.split("-");
				if(temp.length != 3)
					$log.error('dSearchElement:不符合规则A_B_C');
				var filter = {};
				var type = temp[1];
				if("D" == type) {
					type = "Date";
				} else if("B" == type) {
					type = "boolean";
				} else {
					type = "String";
				}
				var property = temp[0];
				var op = temp[2].toLowerCase();
				var ctrl = ctrls[0];
				ctrl.addElems(attr.ngModel);
				scope.$watch(attr.ngModel, function(newValue) {
					if(newValue && attr.isEnd && typeof newValue != "string") {
						newValue = new Date(newValue.getFullYear(), newValue.getMonth(), newValue.getDate(), 23, 59, 59, 999);
					}
					ctrl.add(property, op, newValue, type);
					ctrl.refreshCodtion();
				});
			}
		};
	}]).directive('dSearchSubmit', ['$parse', function($parse) {
		return {
			require: "^dSearch",
			link: function(scope, elem, attr, ctrl) {
				var fun = $parse(attr.dSearchSubmit);
				ctrl.seachFun = fun;
				elem.bind("click", function() {
					ctrl.page.currentPage = 1;
					ctrl.doSeach(fun);
				});
			}
		};
	}]).directive('dSearchReset', ['$parse', function($parse) {
		return {
			require: "^dSearch",
			link: function(scope, elem, attr, ctrl) {
				var fun = $parse(attr.dSearchReset);
				elem.bind("click", function() {
					ctrl.doReset(fun);
				});
			}
		};
	}]).directive('dSearchOrder', function() {
		return {
			require: "^dSearch",
			link: function(scope, elem, attr, ctrl) {
				var orderDirection = "asc";
				var orderInfo = attr.dSearchOrder;
				orderInfo = ctrl.trim(orderInfo);
				var orderProperty = orderInfo;
				var reg = /\s/;
				var isFull = reg.exec(orderInfo) == null;
				if(!isFull) {
					var arrys = orderInfo.split(reg);
					orderProperty = arrys[0];
					orderDirection = arrys[1];
				}
				var defOrderDirection = orderDirection;
				elem.attr("role", "button");
				var orderByIcon = angular.element('<span class="orderby icon icon-chevron-up" aria-hidden="true"></span>');
				var $elem = angular.element(elem);
				var setStyle = function() {
					ctrl.clearAllOrderByElementStyle();
					var span = $elem.find("span .orderby");
					if(span.length == 0) {
						$elem.append(orderByIcon);
						span = orderByIcon;
					}
					if(orderDirection == "asc") {
						span.removeClass("icon-chevron-down").addClass("icon-chevron-up");
					} else {
						span.removeClass("icon-chevron-up").addClass("icon-chevron-down");
					}
				};
				elem.bind("click", function() {
					if(ctrl.orderProperty != null) {
						if(orderProperty != ctrl.orderProperty)
							orderDirection = defOrderDirection;
					}
					ctrl.doSeachByOrder(orderProperty, orderDirection);
					setStyle();
					ctrl.orderProperty = orderProperty;
					orderDirection = orderDirection == "asc" ? "desc" : "asc";
				});
			}
		};
	}).directive('dSearchPage', function() {
		return {
			require: "^dSearch",
			link: function(scope, elem, attr, ctrl) {
				scope.$watch(attr.dSearchPage, function(p,op,s) {
					if(p){
						ctrl.setPage(p);
						printPageElement();
					}
				},true);
				var printPageElement = function() {
					if(!ctrl.page)
						return;
					var curPage = ctrl.page.currentPage;
					var totPage = ctrl.page.totalPage;
					var total = ctrl.page.total;
					var pageSize = ctrl.page.pageSize;
					elem.empty();
					if( total == 0){
						if(elem.parent()){
							elem.parent().addClass("text-center");
						}
						elem.show();
						var width = document.documentElement.clientWidth;
						//elem.append(angular.element('<button type="button" class="btn btn-default ">无数据</button>'));
						elem.append(angular.element('<div >未查询到匹配的数据！</div>'));
						return;
					}else{
						if(elem.parent()){
							elem.parent().removeClass("text-center");
						}
					}
					var fe = angular.element('<button type="button" class="btn btn-default ">首页</button>');
					var ue = angular.element('<button type="button" class="btn btn-default ">上一页</button>');
					var de = angular.element('<button type="button" class="btn btn-default ">下一页</button>');
					var le = angular.element('<button type="button" class="btn btn-default ">末页</button>');
					var eleSize = angular.element('<div class="btn-group dropup"></div>');
					var eleSizeBtn = angular.element('<button class="btn btn-default ">每页显示' + pageSize + '条</button>');
					var eleSizeBtnIcon = angular.element('<button class="btn btn-default  dropdown-toggle" data-toggle="dropdown"><span class="caret"></span></button>');
					var eleSizeUl = angular.element('<ul class="dropdown-menu"></ul>');
					var sizes = [10, 20, 30, 50, 100, 500, 1000];
					var eleSizeUlLi = angular.element('<li></li>');
					for(var i = 0; i < sizes.length; i++) {
						var eleSizeUlLiA = angular.element('<a role="button">每页显示' + sizes[i] + '条</a>');
						eleSizeUlLiA.bind("click", function(size) {
							return function() {
								ctrl.setPageSize(size);
							};
						}(sizes[i]));
						eleSizeUlLi.append(eleSizeUlLiA);
					}
					eleSizeUl.append(eleSizeUlLi);
					eleSize.append(eleSizeBtn);
					eleSize.append(eleSizeBtnIcon);
					eleSize.append(eleSizeUl);
					fe.bind("click", function() {
						ctrl.doSeachByPage(1);
					});
					ue.bind("click", function() {
						ctrl.doSeachByPage(curPage - 1);
					});
					de.bind("click", function() {
						ctrl.doSeachByPage(curPage + 1);
					});
					le.bind("click", function() {
						ctrl.doSeachByPage(totPage);
					});
					if(curPage <= 1) {
						fe.attr("disabled", "disabled");
						ue.attr("disabled", "disabled");
					}
					if(curPage >= totPage) {
						de.attr("disabled", "disabled");
						le.attr("disabled", "disabled");
					}
					elem.append(fe);
					elem.append(ue);
					elem.append(de);
					elem.append(le);
					var pageInfoValue = "0/0&nbsp&nbsp&nbsp0-0";
					if(total && total > 0) {
						elem.show();
						pageInfoValue = curPage + "/" + totPage + "&nbsp&nbsp&nbsp";
						pageInfoValue += ((curPage - 1) * pageSize) + 1 + '-' + ((curPage - 1) * pageSize + ctrl.page.rows.length);
						pageInfoValue += "&nbsp&nbsp&nbsp共" + total + "条数据";
					} else {
						elem.hide();
					}
					var pageInfo = ' <button type="button" class="btn btn-default ">' + pageInfoValue + '</button>';
					elem.append(angular.element(pageInfo));
					elem.append(eleSize);
					//跳转页码
					//                    elem.append(angular.element('<button class="btn btn-default">第</button>'));
					//                    var pageNumInput=angular.element('<input type="text" class="btn " style="width:40px">');
					//                    pageNumInput.val(curPage);
					//                    pageNumInput.bind("input", function () {
					//                    	var value=pageNumInput.val();
					//                    	if(value==null||value.length==0){
					//                    		return;
					//                    	}
					//                    	if(isNaN(value)){
					//                    		pageNumInput.val(curPage);
					//                    		return;
					//                    	}
					//                    	var num=parseInt(value);
					//                    	if(num<=0){
					//                    		num=1;
					//                    	}
					//                    	if(num>totPage){
					//                    		num=totPage;
					//                    	}
					//                    	pageNumInput.val(num);
					//                    });
					//                    elem.append(pageNumInput);
					//                    var goBtn=angular.element('<button class="btn btn-default">页-&gt;</button>');
					//                    goBtn.bind("click", function () {
					//                    	var value=pageNumInput.val();
					//                    	if(value==null||value.length==0)
					//                    		value=curPage;
					//                    	ctrl.doSeachByPage(value);
					//                    });
					//                    elem.append(goBtn);
				};
			}
		};
	});