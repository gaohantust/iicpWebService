angular.module("directiveModule")
	.directive("dOpendiv", [function() {
		return {
			restrict: 'A',
			link: function(scope, element, attr, ngModel) {
				var divId="#"+attr.dOpendiv;
				element=$(element);
				element.attr("readonly","readonly");
				var div=$(divId);
				div.css("display","none");
				div.css("position","absolute");
				div.css("border","1px #CCC solid");
				div.css("background-color","#e5e5e5");
				div.css('z-index',9999);
				div.css("overflow", "scroll");
				div.css("max-height", "350px");
				element.bind("focus click",function(){
					div.css("width",element.width()+16);
					var offset = element.position();
					div.css({left:offset.left + "px", top:offset.top+32 + "px"}).slideDown("fast");  
				    $("body").bind("mousedown", onBodyEnter);  
				});
				var hideDiv=function(){
					div.fadeOut("fast");  
					$("body").unbind("mousedown", onBodyEnter);  
				}
				var onBodyEnter=function(event){
					 if($(event.target).hasClass('node_name')){  
						 hideDiv();  
			    	 }  
				}
			}
		}		
	}]);