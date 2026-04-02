package shukangbao.ai.aiprof;

import java.util.ArrayList;
import java.util.List;

import org.json.JSONObject;

public class OrganLabel {
    public static String reportTime = "";

    public static List<LabelResult> classify(JSONObject jsonData, String reportType) {
        List<LabelResult> organMap = new ArrayList<>(); //最终处理结果 关于器官的类
        
        //reportTime = TimeCalculate.calc(jsonData); //计算报告时间

        if(reportType.equals("体检报告")){ //处理体检报告
            TiJianProcessor.process(jsonData, organMap);
        }
        else{ //AI处理其他报告
            AIProcessor.process(jsonData, reportType, organMap);
        }

        System.out.println(organMap+"666");
        return organMap; //返回结果：关于结果类的列表
    }
}