import { GoogleGenAI, HarmCategory, HarmBlockThreshold } from "@google/genai";

// ---------------------------------------------------------------------------
// 最佳实践：调用 Gemini 平台
// 区分 Enterprise 平台(需要 IAM) 与 Developer API(支持 API Key)
// ---------------------------------------------------------------------------

function getBestPracticeConfig() {
    return {
        systemInstruction: "你是一个资深的 TypeScript 架构师。回答必须专业、严谨，代码需提供详细的中文注释。",
        temperature: 0.2,
        topP: 0.95,
        topK: 40,
        maxOutputTokens: 2048,
        stopSequences: ["END_OF_RESPONSE", "###_STOP_###"],
        safetySettings: [
            {
                category: HarmCategory.HARM_CATEGORY_HATE_SPEECH,
                threshold: HarmBlockThreshold.BLOCK_ONLY_HIGH,
            },
            {
                category: HarmCategory.HARM_CATEGORY_DANGEROUS_CONTENT,
                threshold: HarmBlockThreshold.BLOCK_MEDIUM_AND_ABOVE,
            }
        ]
    };
}

async function generateContentWithEnterpriseServiceAccount() {
    console.log("【1】使用 GCP 服务账号初始化企业级 (Enterprise) Gemini 客户端...");
    
    // Enterprise 平台严格要求使用 IAM 鉴权 (通过 ADC 读取服务账号凭证)
    // 并且必须指定 project 和 location，不能包含 apiKey
    const ai = new GoogleGenAI({
        enterprise: true,
        project: "your-gcp-project-id",
        location: "us-central1"
    });

    const modelName = "gemini-3-flash-preview";

    try {
        const response = await ai.models.generateContent({
            model: modelName,
            contents: "请用 TypeScript 演示如何使用 Promise.all 处理并发请求，带上详细注释。并在结束时输出 END_OF_RESPONSE",
            config: getBestPracticeConfig()
        });
        console.log("\n================ 模型回复 (Enterprise Service Account) ================\n");
        console.log(response.text);
        console.log("\n======================================================================\n");
    } catch (error) {
        console.error("调用 API 时发生错误:", error);
    }
}

async function generateContentWithDeveloperApiKey() {
    console.log("【2】使用 API Key 初始化基础 Gemini 客户端...");
    
    const apiKey = process.env.GEMINI_API_KEY;
    if (!apiKey) {
        console.log("未设置 GEMINI_API_KEY 环境变量，跳过 API Key 测试。");
        return;
    }

    // 对于 API Key，仅传入 apiKey。不能混用 enterprise/project/location
    const ai = new GoogleGenAI({
        apiKey: apiKey
    });

    const modelName = "gemini-3-flash-preview";

    try {
        const response = await ai.models.generateContent({
            model: modelName,
            contents: "这是一个使用 API Key 发起的请求。请在结束时输出 END_OF_RESPONSE",
            config: getBestPracticeConfig()
        });
        console.log("\n================ 模型回复 (API Key) ================\n");
        console.log(response.text);
        console.log("\n====================================================\n");
    } catch (error) {
        console.error("调用 API 时发生错误:", error);
    }
}

async function main() {
    await generateContentWithEnterpriseServiceAccount();
    await generateContentWithDeveloperApiKey();
}

main();
