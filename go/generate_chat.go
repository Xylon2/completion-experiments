package main

import (
	"os"
	"text/template"
)

type FunctionCall struct {
	Name      string
	Arguments string
}

type ToolCall struct {
	Function FunctionCall
}

type Message struct {
	Role      string
	Content   string
	ToolCalls []ToolCall
}

type Chat struct {
	System   string
	Messages []Message
	Tools    []any
	Prompt   string
	Response string
}

func main() {
	tmpl, err := template.ParseFiles("resources/qwen3_template")
	if err != nil {
		panic(err)
	}

	chat := Chat{
		System: `You are a helpful assistant.

Today is Saturday, 26 April 2026. The current time is 14:32 UTC.

You may call one or more functions to assist with the user query:
<tools></tools>`,
		Messages: []Message{
			{Role: "user", Content: "What is the capital of France?"},
			{Role: "assistant", Content: "The capital of France is Paris."},
			{Role: "user", Content: "And what is its population?"},
		},
	}

	if err := tmpl.Execute(os.Stdout, chat); err != nil {
		panic(err)
	}
}
