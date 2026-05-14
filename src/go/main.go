package main

import (
	"context"
	"fmt"
	"log"
	"os"

	"google.golang.org/genai"
)

// ---------------------------------------------------------------------------
// 最佳实践：调用 Gemini 平台
// 区分 Enterprise 平台(需要 IAM) 与 Developer API(支持 API Key)
// ---------------------------------------------------------------------------

func getBestPracticeConfig() *genai.GenerateContentConfig {
	sysInst := genai.Text("你是一个资深的 Go 语言架构师。回答必须专业、严谨，代码需提供详细的中文注释。")
	temp := 0.2
	topP := 0.95
	var topK int64 = 40
	var maxTokens int64 = 2048

	return &genai.GenerateContentConfig{
		SystemInstruction: &genai.Content{Parts: []*genai.Part{{Text: &sysInst}}},
		Temperature:       &temp,
		TopP:              &topP,
		TopK:              &topK,
		MaxOutputTokens:   &maxTokens,
		StopSequences:     []string{"END_OF_RESPONSE", "###_STOP_###"},
		SafetySettings: []*genai.SafetySetting{
			{
				Category:  genai.HarmCategoryHarmCategoryHateSpeech,
				Threshold: genai.HarmBlockThresholdBlockOnlyHigh,
			},
			{
				Category:  genai.HarmCategoryHarmCategoryDangerousContent,
				Threshold: genai.HarmBlockThresholdBlockMediumAndAbove,
			},
		},
	}
}

func main() {
	ctx := context.Background()
	modelName := "gemini-3-flash-preview"

	// 1. 使用服务账号访问企业级端点 (Enterprise / Vertex AI)
	fmt.Println("【1】使用 GCP 服务账号初始化企业级 (Enterprise) Gemini 客户端...")
	
	// Enterprise 强制要求使用 IAM 凭证 (ADC) 以及 Project/Location 标识
	// 注意：此处不能提供 APIKey 字段
	saClient, err := genai.NewClient(ctx, &genai.ClientConfig{
		Enterprise: true,
		Project:    "your-gcp-project-id",
		Location:   "us-central1",
	})
	if err != nil {
		log.Fatalf("初始化 Service Account 客户端失败: %v", err)
	}

	saPrompt := "请用 Go 语言演示 sync.WaitGroup 的最佳实践，带上中文注释。并在最后输出 END_OF_RESPONSE"

	saResp, err := saClient.Models.GenerateContent(ctx, modelName, genai.Text(saPrompt), getBestPracticeConfig())
	if err == nil {
		fmt.Println("\n================ 模型回复 (Enterprise Service Account) ================")
		fmt.Println(saResp.Text)
		fmt.Println("======================================================================")
	} else {
		log.Printf("调用失败: %v\n", err)
	}

	// 2. 使用 API Key 访问 Developer API
	fmt.Println("\n【2】使用 API Key 初始化基础 Gemini 客户端...")
	apiKey := os.Getenv("GEMINI_API_KEY")
	if apiKey == "" {
		fmt.Println("未设置 GEMINI_API_KEY 环境变量，跳过 API Key 测试。")
		return
	}

	// Developer API 仅需 API Key，不可配置 Enterprise, Project 或 Location
	apiKeyClient, err := genai.NewClient(ctx, &genai.ClientConfig{
		APIKey: apiKey,
	})
	if err != nil {
		log.Fatalf("初始化 API Key 客户端失败: %v", err)
	}

	keyPrompt := "这是一个使用 API Key 发起的请求。请在最后输出 END_OF_RESPONSE"
	keyResp, err := apiKeyClient.Models.GenerateContent(ctx, modelName, genai.Text(keyPrompt), getBestPracticeConfig())
	if err == nil {
		fmt.Println("\n================ 模型回复 (API Key) ================")
		fmt.Println(keyResp.Text)
		fmt.Println("====================================================")
	} else {
		log.Printf("调用失败: %v\n", err)
	}
}
