package com.example.tradesmart

import com.google.gson.annotations.SerializedName

// ---------- Models ----------
data class Stock(val symbol: String = "", val price: String = "-", val change: String = "-")
data class VideoItem(val title: String = "", val url: String = "")
data class BrokerLive(val name: String = "", val url: String = "")
data class CommentItem(val user: String = "", val text: String = "", val time: Long = 0L)
data class EconEvent(val title: String = "", val date: String = "", val importance: String = "Low") // date = yyyy-MM-dd
data class ChatMessage(val text: String, val isUser: Boolean)

// The structured answer we ask Gemini to return as JSON (names must match the JSON keys)
data class StockAnalysis(val risk_level: String = "", val summary: String = "", val tip: String = "")

// One generic row for every RecyclerView list in the app
data class Row(val title: String, val subtitle: String = "", val url: String? = null)

// ---------- Alpha Vantage ----------
data class QuoteResponse(@SerializedName("Global Quote") val quote: Map<String, String>?)

// ---------- Gemini ----------
// generationConfig is only used when we want a structured (JSON) answer; null = normal chat
data class GeminiRequest(val contents: List<GContent>, val generationConfig: GenerationConfig? = null)
data class GenerationConfig(val responseMimeType: String, val responseSchema: Map<String, Any>? = null)
data class GContent(val parts: List<GPart>)
data class GPart(val text: String)
data class GeminiResponse(val candidates: List<GCandidate>?)
data class GCandidate(val content: GContent?)
