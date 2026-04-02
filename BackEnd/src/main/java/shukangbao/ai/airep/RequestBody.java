package shukangbao.ai.airep;

import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class RequestBody
{
    private String model;
    private List<Message> messages;
    private double temperature;
    private int max_tokens;
    private boolean stream;
    private ResponseFormat responseFormatObj;
    static class ResponseFormat
    {
        String type;
        public ResponseFormat(String type)
        {
            this.type = type;
        }
        public JSONObject toJsonObject()
        {
            JSONObject json = new JSONObject();
            json.put("type",type);
            return json;
        }
    }
    private RequestBody(Builder builder)
    {
        this.model = builder.model;
        this.messages = builder.messages;
        this.temperature = builder.temperature;
        this.max_tokens=builder.max_tokens;
        this.stream = builder.stream;
        this.responseFormatObj=builder.responseFormatObject;
    }

    public void show()
    {
        System.out.println(model);
        System.out.println(messages);
        System.out.println(temperature);
        System.out.println(stream);
        System.out.println(responseFormatObj);
    }
    public JSONObject toJSONObject()
    {
        JSONObject json = new JSONObject();
        json.put("model", model);
        json.put("temperature", temperature);
        json.put("max_tokens", max_tokens);
        json.put("stream", stream);

        if (responseFormatObj != null) {
            json.put("response_format", responseFormatObj.toJsonObject());
        }

        JSONArray messagesArray = new JSONArray();
        for (Message message : messages) {
            JSONObject messageJson = new JSONObject();
            messageJson.put("role", message.getRole());
            messageJson.put("content", message.getContent());
            messagesArray.put(messageJson);
        }
        json.put("messages", messagesArray);

        return json;
    }

    public static class Builder
    {
        private String model;
        private List<Message> messages;
        private double temperature;
        private int max_tokens;
        private boolean stream;
        private ResponseFormat responseFormatObject;

        Builder()
        {
            this.model="deepseek-reasoner";
            this.messages = new ArrayList<Message>();
            this.temperature=0.0;
            this.max_tokens=64000;
            this.stream=true;

        }
        public Builder setModel(String model)
        {
            this.model=model;
            return this;
        }
        public Builder setMessages(List<Message> messages)
        {
            this.messages=messages;
            return this;
        }
        public Builder setTemperature(double temperature)
        {
            this.temperature=temperature;
            return this;
        }
        public Builder setMaxTokens(int max_tokens)
        {
            this.max_tokens=max_tokens;
            return this;
        }
        public Builder setStream(boolean stream)
        {
            this.stream=stream;
            return this;
        }
        public Builder setResponseType(String formatType) {
            this.responseFormatObject = new ResponseFormat(formatType);
            return this;
        }
        public Builder setJsonType()
        {
            this.responseFormatObject=new ResponseFormat("json_object");
            return this;
        }
        public Builder setTextType()
        {
            this.responseFormatObject=new ResponseFormat("text");
            return this;
        }
        public RequestBody build()
        {
            return new RequestBody(this);
        }
    }

    public static void main(String[] args)
    {
        List<Message> messages = new ArrayList<Message>();
        RequestBody requestBody=new RequestBody.Builder()
                .setModel("deepseek-reasoner")
                .setMessages(messages)
                .setTemperature(0.0)
                .setMaxTokens(64000)
                .setTextType()
                .setStream(true)
                .build();
        requestBody.show();
        System.out.println(requestBody.toJSONObject().toString());
    }
}
