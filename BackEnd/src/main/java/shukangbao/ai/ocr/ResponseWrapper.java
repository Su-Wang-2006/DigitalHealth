package shukangbao.ai.ocr;

import java.util.HashMap;
import java.util.LinkedHashMap;
import org.json.JSONObject;

public class ResponseWrapper {
	// ==================== 状态码与消息映射 ====================
    public static final HashMap<String,String> STATUS_CODE_MAP = new HashMap<String,String>();
    static
    {
        // 成功码
        STATUS_CODE_MAP.put("0000", "操作成功");
        
        // ==================== HTTP标准错误 =============
        STATUS_CODE_MAP.put("400", "请求格式错误");
        STATUS_CODE_MAP.put("401", "API认证失败");
        STATUS_CODE_MAP.put("402", "服务额度不足");
        STATUS_CODE_MAP.put("404", "资源未找到");
        STATUS_CODE_MAP.put("429", "请求频率超限");
        STATUS_CODE_MAP.put("500", "服务器内部错误");
        
        // =================== OCR错误 ========================
        STATUS_CODE_MAP.put("5001", "URL异常");
        STATUS_CODE_MAP.put("5002", "OCR文件下载失败");
        STATUS_CODE_MAP.put("5003", "OCR解析超时");
        STATUS_CODE_MAP.put("5004", "不支持的文档类型");
        STATUS_CODE_MAP.put("5005", "OCR任务创建失败");
        STATUS_CODE_MAP.put("5006", "OCR结果查询失败");
        
        // ==================== 文件处理错误 ====================
        STATUS_CODE_MAP.put("5101", "文件读取失败");
        
        
        // ==================== KIMI解析错误 (5300系列) ====================
        STATUS_CODE_MAP.put("5301", "API响应超时");
        STATUS_CODE_MAP.put("5302", "网络连接异常");
        STATUS_CODE_MAP.put("5303", "响应数据格式错误");

        // ==================== 配置加载错误 =========================
        STATUS_CODE_MAP.put("5201", "模板加载失败");
        STATUS_CODE_MAP.put("5202", "转化为json失败");
        STATUS_CODE_MAP.put("5203", "模板为空");
        STATUS_CODE_MAP.put("5204", "基本配置加载失败");
        STATUS_CODE_MAP.put("5205", "提示词加载失败");
        STATUS_CODE_MAP.put("5206", "资源文件不存在");
        
        
        STATUS_CODE_MAP.put("9999", "未知系统异常");
    }

    private String code;
    private String msg;
    private String data;

    public ResponseWrapper(String code, String msg, String data){
        this.code = code;
        this.msg = msg;
        this.data = data;
    }
    
    public ResponseWrapper(String code, String msg){
        this.code = code;
        this.msg = msg;
    }
    
    public String toString1(){
        LinkedHashMap<String,Object> map=new LinkedHashMap<>();
        map.put("code",this.code);
        map.put("msg",this.msg);
        map.put("data",this.data==null? JSONObject.NULL :this.data);
        return new JSONObject(map).toString();

    }
    
    public String toString(){
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        sb.append("\"code\":\"").append(code).append("\",");
        sb.append("\"msg\":\"").append(msg).append("\",");
        sb.append("\"data\":").append(data == null ? "null" : "\"" + data + "\"");
        sb.append("}");
        return sb.toString();
    }

    public String toJsonString() {
        return new JSONObject()
            .put("code", code)
            .put("msg", msg)
            .toString();
    }
    
    public static void main(String[] args){
        ResponseWrapper rw=new ResponseWrapper(String.valueOf(400),ResponseWrapper.STATUS_CODE_MAP.get("400")+":hhh");
        System.out.println(rw.toString());
    }

}