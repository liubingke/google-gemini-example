import os
from google import genai
from google.genai import types

# ---------------------------------------------------------------------------
# 最佳实践：调用 Gemini 平台
# 区分 Enterprise 平台(需要 IAM) 与 Developer API(支持 API Key)
# ---------------------------------------------------------------------------

def get_best_practice_config() -> types.GenerateContentConfig:
    """
    返回一个包含详细参数配置的 GenerateContentConfig 对象。
    """
    return types.GenerateContentConfig(
        system_instruction="你是一个资深的 Python 架构师。你的回答必须专业、严谨，并且提供的代码必须带有详尽的中文注释。",
        temperature=0.2,
        top_p=0.95,
        top_k=40,
        max_output_tokens=2048,
        stop_sequences=["END_OF_RESPONSE", "###_STOP_###"],
        safety_settings=[
            types.SafetySetting(
                category=types.HarmCategory.HARM_CATEGORY_HATE_SPEECH,
                threshold=types.HarmBlockThreshold.BLOCK_ONLY_HIGH,
            ),
            types.SafetySetting(
                category=types.HarmCategory.HARM_CATEGORY_DANGEROUS_CONTENT,
                threshold=types.HarmBlockThreshold.BLOCK_MEDIUM_AND_ABOVE,
            ),
        ]
    )

def generate_content_with_enterprise_service_account():
    """
    1. 使用 GCP 服务账号 (IAM) 访问 Enterprise Agent Platform 端点
    """
    print("【1】使用 GCP 服务账号初始化企业级 (Enterprise) Gemini 客户端...")
    
    # 强制路由到企业级端点 (aiplatform.googleapis.com)
    # 鉴权：严格使用 IAM (Service Account/ADC)，不能与 api_key 混用
    client = genai.Client(
        enterprise=True,
        project="your-gcp-project-id",
        location="us-central1"
    )

    model_name = "gemini-3-flash-preview"
    prompt = "请用 Python 演示如何使用 asyncio 实现高并发的 HTTP 请求，带上详细注释。写完后在最后输出 END_OF_RESPONSE。"

    try:
        response = client.models.generate_content(
            model=model_name,
            contents=prompt,
            config=get_best_practice_config(),
        )
        print("\n================ 模型回复 (Enterprise Service Account) ================\n")
        print(response.text)
        print("\n======================================================================\n")
    except Exception as e:
        print(f"调用失败: {e}")

def generate_content_with_developer_api_key():
    """
    2. 使用 API Key 访问 Developer API 端点 (Generative Language API)
    """
    print("【2】使用 API Key 初始化基础 Gemini 客户端...")
    api_key = os.environ.get("GEMINI_API_KEY")
    if not api_key:
        print("未设置 GEMINI_API_KEY 环境变量，跳过 API Key 测试。")
        return

    # 注意：API Key 不能与 enterprise, project, location 同时使用。
    # 传入 API Key 会直接路由到 generativelanguage.googleapis.com 端点。
    client = genai.Client(api_key=api_key)

    model_name = "gemini-3-flash-preview"

    try:
        response = client.models.generate_content(
            model=model_name,
            contents="这个请求是由 API Key 发起的。请在最后输出 END_OF_RESPONSE",
            config=get_best_practice_config()
        )
        print("\n================ 模型回复 (API Key) ================\n")
        print(response.text)
        print("\n====================================================\n")
    except Exception as e:
        print(f"调用失败: {e}")

if __name__ == "__main__":
    generate_content_with_enterprise_service_account()
    generate_content_with_developer_api_key()
