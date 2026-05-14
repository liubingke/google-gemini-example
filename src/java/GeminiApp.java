import com.google.genai.Client;
import com.google.genai.ClientConfig;
import com.google.genai.types.Content;
import com.google.genai.types.GenerateContentConfig;
import com.google.genai.types.GenerateContentResponse;
import com.google.genai.types.HarmBlockThreshold;
import com.google.genai.types.HarmCategory;
import com.google.genai.types.Part;
import com.google.genai.types.SafetySetting;

import java.util.Arrays;
import java.util.Collections;

/**
 * ---------------------------------------------------------------------------
 * 最佳实践：调用 Gemini 平台
 * 区分 Enterprise 平台(需要 IAM) 与 Developer API(支持 API Key)
 * ---------------------------------------------------------------------------
 */
public class GeminiApp {

    private static GenerateContentConfig getBestPracticeConfig() {
        return GenerateContentConfig.builder()
                .systemInstruction(
                        Content.builder()
                                .parts(Collections.singletonList(
                                        Part.builder()
                                                .text("你是一个资深的 Java 架构师。你的回答必须专业、严谨，并且代码必须带有详尽的中文注释。")
                                                .build()
                                ))
                                .build()
                )
                .temperature(0.2f)
                .topP(0.95f)
                .topK(40f)
                .maxOutputTokens(2048)
                .stopSequences(Arrays.asList("END_OF_RESPONSE", "###_STOP_###"))
                .safetySettings(Arrays.asList(
                        SafetySetting.builder()
                                .category(HarmCategory.HARM_CATEGORY_HATE_SPEECH)
                                .threshold(HarmBlockThreshold.BLOCK_ONLY_HIGH)
                                .build(),
                        SafetySetting.builder()
                                .category(HarmCategory.HARM_CATEGORY_DANGEROUS_CONTENT)
                                .threshold(HarmBlockThreshold.BLOCK_MEDIUM_AND_ABOVE)
                                .build()
                ))
                .build();
    }

    public static void main(String[] args) {
        String modelName = "gemini-3-flash-preview";

        System.out.println("【1】使用 GCP 服务账号初始化企业级 (Enterprise) Gemini 客户端...");
        try {
            // Enterprise 鉴权严格基于 IAM (服务账号 / ADC)。
            // 必须传入 enterprise(true), project 和 location，且不能传入 apiKey
            ClientConfig saConfig = ClientConfig.builder()
                    .enterprise(true)
                    .project("your-gcp-project-id")
                    .location("us-central1")
                    .build();
            Client saClient = new Client(saConfig);

            GenerateContentResponse saResponse = saClient.models.generateContent(
                    modelName,
                    "请用 Java 演示并发包 java.util.concurrent 中 CompletableFuture 的高级用法，带上注释。结束时输出 END_OF_RESPONSE",
                    getBestPracticeConfig()
            );
            System.out.println("\n================ 模型回复 (Enterprise Service Account) ================\n");
            System.out.println(saResponse.text());
            System.out.println("\n======================================================================\n");

        } catch (Exception e) {
            System.err.println("Enterprise Service Account 调用发生错误: " + e.getMessage());
        }

        System.out.println("【2】使用 API Key 初始化基础 Gemini 客户端...");
        String apiKey = System.getenv("GEMINI_API_KEY");
        if (apiKey == null || apiKey.trim().isEmpty()) {
            System.out.println("未设置 GEMINI_API_KEY 环境变量，跳过 API Key 测试。");
            return;
        }

        try {
            // API Key 只能用于基础开发者平台 (Generative Language API)。
            // 只需要传入 apiKey，不可以传入 enterprise, project 和 location
            ClientConfig keyConfig = ClientConfig.builder()
                    .apiKey(apiKey)
                    .build();
            Client keyClient = new Client(keyConfig);

            GenerateContentResponse keyResponse = keyClient.models.generateContent(
                    modelName,
                    "这是一个使用 API Key 发起的请求。结束时输出 END_OF_RESPONSE",
                    getBestPracticeConfig()
            );
            System.out.println("\n================ 模型回复 (API Key) ================\n");
            System.out.println(keyResponse.text());
            System.out.println("\n====================================================\n");

        } catch (Exception e) {
            System.err.println("API Key 调用发生错误: " + e.getMessage());
        }
    }
}
