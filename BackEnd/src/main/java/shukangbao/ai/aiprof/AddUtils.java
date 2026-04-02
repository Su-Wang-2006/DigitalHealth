package shukangbao.ai.aiprof;

import java.util.List;

import org.json.JSONArray;

public class AddUtils {
    public static void addResult(String theOrgan, String key, Object tep, List<LabelResult> organMap) {
        for (LabelResult item : organMap) { 
            if (item.organ.equals(theOrgan)) { //检查是否已有该器官的项
                if(!item.subrep.has(key)){ //有该器官 但没有该项目 直接添加新键值对
                    item.subrep.put(key, tep); return ;
                }
                if(item.subrep.get(key) instanceof JSONArray){ //有该器官 也有该项目 是数组 直接加入
                    item.subrep.getJSONArray(key).put(tep);
                }
                else{
                    JSONArray arr = new JSONArray(); //有该器官 也有该项目 但不是数组 变成数组再加入
                    arr.put(item.subrep.get(key)); arr.put(tep);
                    item.subrep.put(key, arr);
                } /* 防止由于一个key只能有一个value 导致更新时覆盖之前的子报告内容 */
                
                return;
            }
        }

        organMap.add(new LabelResult() { //如没有则创建新的一项
            {
                organ = theOrgan;
                time = OrganLabel.reportTime;
                subrep.put(key, tep);
            }
        });
    }
}
