package shukangbao.ai.airep;

import java.util.List;

public class RequestBodyFactory
{
    private RequestBodyFactory()
    {
        ;
    }
    public static RequestBody DeepSeekRequestBodyJson(List<Message> messages)
    {
        return new RequestBody.Builder()
                .setModel("deepseek-reasoner")
                .setMessages(messages)
                .setTemperature(0.0)
                .setMaxTokens(64000)
                .setJsonType()
                .setStream(false)
                .build();
    }
    public static RequestBody DeepSeekRequestBodyStream(List<Message> messages)
    {
        return new RequestBody.Builder()
                .setModel("deepseek-reasoner")
                .setMessages(messages)
                .setTemperature(0.0)
                .setMaxTokens(64000)
                .setTextType()
                .setStream(true)
                .build();
    }
    public static RequestBody DeepSeekRequestBodyNoStream(List<Message> messages)
    {
        return new RequestBody.Builder()
                .setModel("deepseek-reasoner")
                .setMessages(messages)
                .setTemperature(0.0)
                .setMaxTokens(64000)
                .setTextType()
                .setStream(false)
                .build();
    }
}
