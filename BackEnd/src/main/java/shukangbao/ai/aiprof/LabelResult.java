package shukangbao.ai.aiprof;

import org.json.JSONObject;

public class LabelResult {
    public String time; //报告时间
    public String organ; //器官名称
    public JSONObject subrep = new JSONObject(); //该器官对应的子报告

    public String getTime(){
        return time;
    }

    @Override
    public String toString() {
        return "organ=" + organ  + ", time=" + time + ", subrep=" + subrep;
    }
}
