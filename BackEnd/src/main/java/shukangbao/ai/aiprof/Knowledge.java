package shukangbao.ai.aiprof;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

import org.json.JSONObject;

public class Knowledge {
    private static final Logger LOGGER = Logger.getLogger(Knowledge.class.getName());

    public static final Map<String, Object> ORGAN_DICTIONARY = new HashMap<>();
    public static final Map<String, Object> PROJECT_DICTIONARY = new HashMap<>();
    public static final Map<String, Object> INDEX_DICTIONARY = new HashMap<>();
    public static final Map<String, Object> FIXED_DICTIONARY = new HashMap<>();

    static{
        File debug = new File(".");
        System.out.println("！！！程序当前的绝对起点是: " + debug.getAbsolutePath());
        Knowledge.readOrganDictionary("./data/映射知识库/多项指标映射/器官映射"); //加载器官知识库
        Knowledge.readProjectDictionary("./data/映射知识库/多项指标映射/名称映射/项目名称.json"); //加载项目名称库
        Knowledge.readIndexDictionary("./data/映射知识库/多项指标映射/名称映射/指标名称.json"); //加载指标名称库
        Knowledge.readFixedDictionary("./data/映射知识库/固定标题映射/固定标题.json"); //加载固定名称库
    }

    private static void readOrganDictionary(String path){
        System.out.println(path);
        for(File dir : new File(path).listFiles()){ 
            for(File file : dir.listFiles()){
                Map<String, Object> tep = Input.loadJson(file.getAbsolutePath());
                String projectName = file.getName().substring(
                    0,file.getName().lastIndexOf('.'));
                for(String key: tep.keySet()){
                    ORGAN_DICTIONARY.put(projectName + '$' + key, tep.get(key));
                }
            }
        }
    }

    private static void readProjectDictionary(String path){
        Map<String, Object> tep = Input.loadJson(path);
        for(String key: tep.keySet()){
            PROJECT_DICTIONARY.put(key,tep.get(key));
        }
    }

    private static void readIndexDictionary(String path){
        Map<String, Object> tep = Input.loadJson(path);
        for(String key: tep.keySet()){
            INDEX_DICTIONARY.put(key,tep.get(key));
        }
    }

    private static void readFixedDictionary(String path){
        Map<String, Object> tep = Input.loadJson(path);
        for(String key: tep.keySet()){
            FIXED_DICTIONARY.put(key,tep.get(key));
        }
    }

    @SuppressWarnings({"CollectionsToArray", "LoggerStringConcat"})
    public static void queryOrgan(List<Map<String, Map<String, Object>>> ext,  List<LabelResult> organMap){  //查询指标相关的器官
        for(Map<String, Map<String, Object>> sub: ext){ //遍历提取出的每个指标
            Map<String, Object> zhibiao = sub.values().iterator().next(); //获取指标内容(去除一级标题的)
            String[] s = zhibiao.get("项目名称").toString().split("\\$");

            if(!INDEX_DICTIONARY.containsKey(s[1])){ //指标名称映射失败
                LOGGER.severe(ResponseCodes.getMessage(ResponseCodes.E7001) + " " + s[1]);
            }
            else{s[1] = INDEX_DICTIONARY.get(s[1]).toString();}

            zhibiao.put("项目名称", s[0] + '$' + s[1]); //处理为映射后的项目名称+指标名称

            List<String> relatedOrgans = new ArrayList<>();
            
            if(!ORGAN_DICTIONARY.containsKey(zhibiao.get("项目名称").toString())){ //查询指标对应的器官失败
                LOGGER.severe(ResponseCodes.getMessage(ResponseCodes.E7002) + " " + zhibiao.get("项目名称").toString());
            }
            else{relatedOrgans = (ArrayList<String>)ORGAN_DICTIONARY.get(zhibiao.get("项目名称").toString());}

            String key = sub.keySet().iterator().next(); //加回一级标题
            JSONObject jsonValue = new JSONObject(zhibiao); 

            for(String organ: relatedOrgans){
                AddUtils.addResult(organ, key, jsonValue, organMap);
            }
        }
    }
}