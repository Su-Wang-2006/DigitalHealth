package shukangbao.ai.aiprof;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.json.JSONObject;
import org.json.JSONArray;

public class TiJianProcessor {
    @SuppressWarnings("ConvertToStringSwitch")
    public static void process(JSONObject jsonData, List<LabelResult> organMap) {
        Map<String, Object> mapData = jsonData.toMap();
        List<Map<String, Map<String, Object>>> extractList = new ArrayList<>(); //提取的指标子报告

        for(String key: mapData.keySet()){ //遍历体检报告一级标题
            if(Knowledge.PROJECT_DICTIONARY.containsKey(key)){ //处理多项指标项目
                List<Map<String, Object>> zhibiaos = (List<Map<String, Object>>) mapData.get(key); //获取该项目下的所有指标
                
                if(zhibiaos.size() == 1) {
                	Map<String, Object> zhibiao = zhibiaos.get(0);
                	if(zhibiao.get("项目名称") == null) continue;
                	if(zhibiao.get("项目名称").toString() == "") continue;
                }

                if(Knowledge.FIXED_DICTIONARY.containsKey(key)){ //如果是死映射 直接整个加进结果
                    if(zhibiaos.isEmpty()) continue; //空值直接跳过
                    List<String> organs = (ArrayList<String>)Knowledge.FIXED_DICTIONARY.get(key);
                    JSONArray jsonValue = new JSONArray(zhibiaos);
                    for(String organ:organs) {
                        AddUtils.addResult(organ, key, jsonValue, organMap);
                    }
                    continue; //死映射结束 不进行活映射 直接跳过
                }

                if(Knowledge.PROJECT_DICTIONARY.get(key).toString().equals("0")) continue; //其余不映射的 直接跳过

                for(Map<String, Object> zhibiao: zhibiaos){ //逐个遍历处理指标
                    Map<String, Map<String, Object>> record = new java.util.HashMap<>();
                    zhibiao.put("项目名称", key + '$' + zhibiao.get("项目名称").toString()); //处理指标名称为项目+指标
                    record.put(key, zhibiao); extractList.add(record);
                }
            }
            else{ //处理单项指标项目
                if(mapData.get(key) instanceof String) continue; //跳过无效内容
                if(mapData.get(key) == null) continue;
                
                Map<String, Object> val = (Map<String, Object>) mapData.get(key);

                boolean checkEmpty = false;

                for(String sub_key: val.keySet()){ //遍历二级标题
                    if(val.get(sub_key) == "" || val.get(sub_key) == null) continue;
                    checkEmpty = true; //说明一级标题下不是空值
                    if(Knowledge.FIXED_DICTIONARY.containsKey(sub_key)){
                    	List<String> organs = (ArrayList<String>)Knowledge.FIXED_DICTIONARY.get(sub_key);
                        Map<String, Object> sub = new java.util.HashMap<>();
                        sub.put(sub_key, val.get(sub_key)); //二级标题+内容
                        JSONObject jsonValue = new JSONObject(sub);
                        for(String organ:organs) {
                            AddUtils.addResult(organ, key, jsonValue, organMap);
                        }
                    }
                }

                if(!checkEmpty) continue;

                if(Knowledge.FIXED_DICTIONARY.containsKey(key)){ //处理一级标题
                	List<String> organs = (ArrayList<String>)Knowledge.FIXED_DICTIONARY.get(key);
                    JSONObject jsonValue = new JSONObject(val);
                    for(String organ:organs) {
                        AddUtils.addResult(organ, key, jsonValue, organMap);
                    }
                }
            }
        }

        Knowledge.queryOrgan(extractList, organMap); //查询指标相关器官并加入结果
    }
}