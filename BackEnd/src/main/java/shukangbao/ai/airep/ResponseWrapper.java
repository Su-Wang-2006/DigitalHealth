package shukangbao.ai.airep;

import java.util.HashMap;
import java.util.LinkedHashMap;
import org.json.JSONObject;

/**
 * 统一响应包装类，用于封装所有 API 调用的返回结果
 * <p>
 * 该类提供了标准化的响应格式，确保所有接口返回的数据结构一致。
 * 响应包含三个核心字段：状态码（code）、消息（msg）和数据（data）。
 * </p>
 * 
 * <h4>响应格式</h4>
 * <pre>
 * {
 *   "code": "状态码",      // 标识请求处理结果
 *   "msg": "状态消息",     // 描述性消息，便于理解状态码含义
 *   "data": 数据内容       // 成功时包含具体数据，失败时为 null
 * }
 * </pre>
 * 
 * <h4>状态码分类</h4>
 * <table border="1">
 *   <tr>
 *     <th>状态码范围</th>
 *     <th>类型</th>
 *     <th>说明</th>
 *   </tr>
 *   <tr>
 *     <td>0000</td>
 *     <td>成功</td>
 *     <td>业务处理成功</td>
 *   </tr>
 *   <tr>
 *     <td>2xx</td>
 *     <td>HTTP 成功</td>
 *     <td>HTTP 请求成功（通常不直接返回给客户端）</td>
 *   </tr>
 *   <tr>
 *     <td>4xx</td>
 *     <td>客户端错误</td>
 *     <td>请求参数错误、认证失败等客户端问题</td>
 *   </tr>
 *   <tr>
 *     <td>5xx</td>
 *     <td>服务端错误</td>
 *     <td>服务器错误、网络问题、配置错误等</td>
 *   </tr>
 *   <tr>
 *     <td>9999</td>
 *     <td>系统错误</td>
 *     <td>系统级异常，如请求被中断</td>
 *   </tr>
 * </table>
 * 
 * <h3>使用示例</h3>
 * <pre>{@code
 * // 创建成功响应
 * ResponseWrapper success = new ResponseWrapper("0000", "业务成功", "{\"result\":\"data\"}");
 * String jsonStr = success.toString();
 * // 输出: {"code":"0000","msg":"业务成功","data":{"result":"data"}}
 * 
 * // 创建错误响应
 * ResponseWrapper error = new ResponseWrapper("4001", "数据格式错误，请检查请求内容");
 * JSONObject jsonObj = error.toJsonObject();
 * // 输出: {"code":"4001","msg":"数据格式错误，请检查请求内容","data":null}
 * 
 * // 查询状态码含义
 * String message = ResponseWrapper.STATUS_CODE_MAP.get("5001");
 * // 输出: "网络连接失败，请检查网络连接"
 * }</pre>
 * 
 * @author Medical AI Team
 * @version 1.0
 * @since 2025-10-29
 * @see LLMClient 使用此类封装所有响应的接口
 */
public class ResponseWrapper
{

    // ==================== 状态码与消息映射 ====================
    
    /**
     * 状态码与消息映射表，定义了所有可能的状态码及其对应的标准消息
     * <p>
     * 该映射表用于统一管理系统中所有的状态码定义，确保状态码的一致性和可维护性。
     * 客户端可以通过查询此映射表来理解各个状态码的含义。
     * </p>
     * 
     * <h4>状态码详细说明</h4>
     * <table border="1">
     *   <tr>
     *     <th>状态码</th>
     *     <th>消息</th>
     *     <th>说明</th>
     *     <th>建议处理方式</th>
     *   </tr>
     *   <tr>
     *     <td><b>0000</b></td>
     *     <td>业务成功</td>
     *     <td>请求处理成功，data 字段包含有效数据</td>
     *     <td>正常处理返回的数据</td>
     *   </tr>
     *   <tr>
     *     <td colspan="4" style="background-color:#f0f0f0;"><b>HTTP 响应码（来自 LLM API）</b></td>
     *   </tr>
     *   <tr>
     *     <td><b>200</b></td>
     *     <td>响应成功</td>
     *     <td>HTTP 请求成功</td>
     *     <td>内部使用，通常不直接返回</td>
     *   </tr>
     *   <tr>
     *     <td><b>400</b></td>
     *     <td>请求格式错误，请修改请求体</td>
     *     <td>发送给 LLM API 的请求格式不正确</td>
     *     <td>检查输入数据格式，联系技术支持</td>
     *   </tr>
     *   <tr>
     *     <td><b>401</b></td>
     *     <td>认证失败，请检查API密钥</td>
     *     <td>API 密钥无效或已过期</td>
     *     <td>检查配置文件中的 API 密钥</td>
     *   </tr>
     *   <tr>
     *     <td><b>402</b></td>
     *     <td>余额不足，请充值</td>
     *     <td>LLM API 账户余额不足</td>
     *     <td>为 API 账户充值</td>
     *   </tr>
     *   <tr>
     *     <td><b>422</b></td>
     *     <td>请求体参数错误，请修改相关参数</td>
     *     <td>请求参数不符合 API 要求</td>
     *     <td>检查输入参数，联系技术支持</td>
     *   </tr>
     *   <tr>
     *     <td><b>429</b></td>
     *     <td>请求速率（TPM 或 RPM）达到上限</td>
     *     <td>请求频率超过限制</td>
     *     <td>稍后重试，系统会自动重试</td>
     *   </tr>
     *   <tr>
     *     <td><b>500</b></td>
     *     <td>服务器内部错误，请稍后重试</td>
     *     <td>LLM API 服务器错误</td>
     *     <td>稍后重试，系统会自动重试</td>
     *   </tr>
     *   <tr>
     *     <td><b>503</b></td>
     *     <td>服务器繁忙，请稍后重试</td>
     *     <td>LLM API 服务器负载过高</td>
     *     <td>稍后重试，系统会自动重试</td>
     *   </tr>
     *   <tr>
     *     <td colspan="4" style="background-color:#f0f0f0;"><b>业务错误码（应用层）</b></td>
     *   </tr>
     *   <tr>
     *     <td><b>4001</b></td>
     *     <td>数据格式错误，请检查请求内容</td>
     *     <td>输入数据格式不正确或缺少必要字段</td>
     *     <td>检查输入的 JSON 格式和必填字段</td>
     *   </tr>
     *   <tr>
     *     <td><b>5000</b></td>
     *     <td>请求失败</td>
     *     <td>通用错误，具体原因见 msg 字段</td>
     *     <td>查看详细错误信息，联系技术支持</td>
     *   </tr>
     *   <tr>
     *     <td><b>5001</b></td>
     *     <td>网络连接失败，请检查网络连接</td>
     *     <td>无法连接到 LLM API 服务器</td>
     *     <td>检查网络连接，系统会自动重试</td>
     *   </tr>
     *   <tr>
     *     <td><b>5002</b></td>
     *     <td>API响应内容为空或格式错误</td>
     *     <td>LLM API 返回的数据无法解析</td>
     *     <td>稍后重试，系统会自动重试</td>
     *   </tr>
     *   <tr>
     *     <td><b>5003</b></td>
     *     <td>配置文件加载失败</td>
     *     <td>无法读取配置文件或配置项缺失</td>
     *     <td>检查 config.properties 文件</td>
     *   </tr>
     *   <tr>
     *     <td><b>5004</b></td>
     *     <td>请求超时，请检查网络或稍后重试</td>
     *     <td>请求处理时间超过限制</td>
     *     <td>检查网络状况，系统会自动重试</td>
     *   </tr>
     *   <tr>
     *     <td colspan="4" style="background-color:#f0f0f0;"><b>系统错误码</b></td>
     *   </tr>
     *   <tr>
     *     <td><b>9999</b></td>
     *     <td>请求被中断</td>
     *     <td>请求处理过程被中断（如线程中断）</td>
     *     <td>检查系统状态，必要时重启服务</td>
     *   </tr>
     * </table>
     * 
     * <h4>重试策略</h4>
     * 以下状态码会触发自动重试（最多3次）：
     * <ul>
     *   <li>429 - 请求速率达到上限</li>
     *   <li>500 - 服务器内部错误</li>
     *   <li>503 - 服务器繁忙</li>
     *   <li>5001 - 网络连接失败</li>
     *   <li>5002 - API响应格式错误</li>
     *   <li>5004 - 请求超时</li>
     *   <li>5000 - 通用请求失败</li>
     * </ul>
     * 
     * @see #ResponseWrapper(String, String) 使用状态码创建响应
     * @see #ResponseWrapper(String, String, String) 使用状态码和数据创建响应
     */
    public static final HashMap<String,String> STATUS_CODE_MAP=new HashMap<String,String>();

    static
    {
        // 成功码
        STATUS_CODE_MAP.put("0000","业务成功");

        // HTTP响应码
        STATUS_CODE_MAP.put("200", "响应成功");
        STATUS_CODE_MAP.put("400", "请求格式错误，请修改请求体");
        STATUS_CODE_MAP.put("401", "认证失败，请检查API密钥");
        STATUS_CODE_MAP.put("402", "余额不足，请充值");
        STATUS_CODE_MAP.put("422", "请求体参数错误，请修改相关参数");
        STATUS_CODE_MAP.put("429", "请求速率（TPM 或 RPM）达到上限 ");
        STATUS_CODE_MAP.put("500", "服务器内部错误，请稍后重试");
        STATUS_CODE_MAP.put("503", "服务器繁忙，请稍后重试");

        // 业务错误码
        STATUS_CODE_MAP.put("4001", "数据格式错误，请检查请求内容");
        STATUS_CODE_MAP.put("5000", "请求失败");
        STATUS_CODE_MAP.put("5001", "网络连接失败，请检查网络连接");
        STATUS_CODE_MAP.put("5002", "API响应内容为空或格式错误");
        STATUS_CODE_MAP.put("5003", "配置文件加载失败");
        STATUS_CODE_MAP.put("5004", "请求超时，请检查网络或稍后重试");

        // 系统错误码
        STATUS_CODE_MAP.put("9999", "请求被中断");
    }


    // ==================== 实例属性 ====================
    
    /**
     * 状态码，标识请求处理结果
     * <p>
     * "0000" 表示成功，其他值表示各种错误情况。
     * 所有可能的状态码定义在 {@link #STATUS_CODE_MAP} 中。
     * </p>
     */
    private String code;
    
    /**
     * 状态消息，描述状态码的具体含义
     * <p>
     * 通常从 {@link #STATUS_CODE_MAP} 中获取标准消息，
     * 也可以附加额外的详细信息。
     * </p>
     */
    private String msg;
    
    /**
     * 响应数据，包含实际的业务数据
     * <p>
     * 成功时（code="0000"）包含有效的 JSON 字符串或对象，
     * 失败时为 null。
     * </p>
     */
    private String data;

    /**
     * 创建包含完整信息的响应对象（成功响应）
     * <p>
     * 该构造方法用于创建成功的响应，包含状态码、消息和数据三个字段。
     * 通常用于业务处理成功的场景。
     * </p>
     * 
     * <h4>使用示例</h4>
     * <pre>{@code
     * // 创建成功响应，data 为 JSON 字符串
     * String jsonData = "{\"indicators\":{\"2\":{\"指标名称\":\"血糖\",\"数值\":6.5}}}";
     * ResponseWrapper response = new ResponseWrapper("0000", "业务成功", jsonData);
     * 
     * // 转换为 JSON 对象
     * JSONObject result = response.toJsonObject();
     * // 输出: {"code":"0000","msg":"业务成功","data":{"indicators":{...}}}
     * }</pre>
     * 
     * @param code 状态码，建议使用 {@link #STATUS_CODE_MAP} 中定义的标准状态码
     * @param msg 状态消息，描述性文本
     * @param data 响应数据（JSON 字符串），在调用 {@link #toJsonObject()} 或 {@link #toString()} 时会被自动解析为 JSON 对象。
     *             <p><b>注意：</b>本项目中，成功响应（code="0000"）时 data 为 LLM 返回的 JSON 格式解读结果，
     *             会被解析为 JSON 对象；失败响应时使用两参数构造函数，data 为 null。</p>
     *             <p><b>示例：</b></p>
     *             <pre>{@code
     * // 成功响应：data 是 JSON 字符串，会被解析为对象
     * String llmResult = "{\"检验报告解读\":{\"概述\":\"您的血糖偏高...\"}}";
     * ResponseWrapper success = new ResponseWrapper("0000", "业务成功", llmResult);
     * System.out.println(success.toString());
     * // 输出: {"code":"0000","msg":"业务成功","data":{"检验报告解读":{...}}}
     * // 调用方可以通过 result.getJSONObject("data") 访问
     *             }</pre>
     * @see #ResponseWrapper(String, String) 创建不包含数据的响应（错误响应）
     * @see #toJsonObject() 转换为 JSONObject
     * @see #toString() 转换为 JSON 字符串
     */
    public ResponseWrapper(String code, String msg, String data)
    {
        this.code = code;
        this.msg = msg;
        this.data = data;
    }
    
    /**
     * 创建不包含数据的响应对象（错误响应）
     * <p>
     * 该构造方法用于创建错误响应，只包含状态码和消息，data 字段为 null。
     * 通常用于业务处理失败的场景。
     * </p>
     * 
     * <h4>使用示例</h4>
     * <pre>{@code
     * // 创建错误响应
     * ResponseWrapper error = new ResponseWrapper("4001", "数据格式错误，请检查请求内容");
     * 
     * // 转换为 JSON 字符串
     * String jsonStr = error.toString();
     * // 输出: {"code":"4001","msg":"数据格式错误，请检查请求内容","data":null}
     * 
     * // 使用标准状态码
     * String baseMsg = ResponseWrapper.STATUS_CODE_MAP.get("5001");
     * ResponseWrapper netError = new ResponseWrapper("5001", baseMsg + ": 连接超时");
     * // 输出: {"code":"5001","msg":"网络连接失败，请检查网络连接: 连接超时","data":null}
     * }</pre>
     * 
     * @param code 状态码，建议使用 {@link #STATUS_CODE_MAP} 中定义的标准状态码
     * @param msg 状态消息，描述性文本。可以是标准消息，也可以附加详细信息
     * @see #ResponseWrapper(String, String, String) 创建包含数据的响应（成功响应）
     * @see #STATUS_CODE_MAP 查看所有标准状态码和消息
     */
    public ResponseWrapper(String code, String msg)
    {
        this.code = code;
        this.msg = msg;
    }
    /**
     * 将响应对象转换为 JSONObject
     * <p>
     * 该方法将 ResponseWrapper 对象转换为标准的 JSONObject 格式，
     * 便于进一步的 JSON 操作。转换规则：
     * <ul>
     *   <li>code 和 msg 字段直接转换为字符串</li>
     *   <li>data 字段如果为 null，转换为 JSONObject.NULL</li>
     *   <li>data 字段如果是有效的 JSON 字符串，解析为 JSON 对象</li>
     *   <li>data 字段如果不是有效的 JSON，保持为普通字符串</li>
     * </ul>
     * 
     * <h4>使用示例</h4>
     * <pre>{@code
     * // 成功响应
     * ResponseWrapper success = new ResponseWrapper("0000", "业务成功", "{\"result\":\"ok\"}");
     * JSONObject json = success.toJsonObject();
     * String code = json.getString("code");        // "0000"
     * JSONObject data = json.getJSONObject("data"); // {"result":"ok"}
     * 
     * // 错误响应
     * ResponseWrapper error = new ResponseWrapper("4001", "参数错误");
     * JSONObject errorJson = error.toJsonObject();
     * boolean isNull = errorJson.isNull("data");   // true
     * }</pre>
     * 
     * @return JSONObject 对象，包含 code、msg、data 三个字段
     * @see #toString() 直接转换为 JSON 字符串
     */
    public JSONObject toJsonObject()
    {
        LinkedHashMap<String,Object> map=new LinkedHashMap<>();
        map.put("code",this.code);
        map.put("msg",this.msg);
        if (this.data==null)
        {
            map.put("data",JSONObject.NULL);
        }
        else
        {
            try
            {
                map.put("data", new JSONObject(this.data));
            }
            catch (Exception e) {
                map.put("data", this.data);  // 解析失败时作为普通字符串处理
            }
        }
        return new JSONObject(map);

    }
    
    /**
     * 将响应对象转换为 JSON 字符串
     * <p>
     * 该方法是 {@link #toJsonObject()} 的便捷封装，
     * 直接返回 JSON 格式的字符串表示。
     * </p>
     * 
     * <h4>输出格式</h4>
     * <pre>
     * {"code":"状态码","msg":"状态消息","data":数据内容或null}
     * </pre>
     * 
     * <h4>使用示例</h4>
     * <pre>{@code
     * // 成功响应
     * ResponseWrapper success = new ResponseWrapper("0000", "业务成功", "{\"value\":123}");
     * String jsonStr = success.toString();
     * // 输出: {"code":"0000","msg":"业务成功","data":{"value":123}}
     * 
     * // 错误响应
     * ResponseWrapper error = new ResponseWrapper("5001", "网络连接失败");
     * String errorStr = error.toString();
     * // 输出: {"code":"5001","msg":"网络连接失败","data":null}
     * 
     * // 用于日志记录
     * System.out.println("API响应: " + success.toString());
     * }</pre>
     * 
     * @return JSON 格式的字符串
     * @see #toJsonObject() 转换为 JSONObject 对象
     */
    public String toString()
    {
        return toJsonObject().toString();
    }



    public static void main(String[] args)
    {
        ResponseWrapper rw=new ResponseWrapper(String.valueOf(400),ResponseWrapper.STATUS_CODE_MAP.get("400")+":hhh");
        System.out.println(rw.toString());
    }

}
